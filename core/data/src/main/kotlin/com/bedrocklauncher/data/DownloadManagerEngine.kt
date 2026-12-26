package com.bedrocklauncher.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.bedrocklauncher.model.DownloadStatus
import com.bedrocklauncher.model.DownloadTask
import com.bedrocklauncher.model.MinecraftVersion
import com.bedrocklauncher.runtime.IntegrityVerifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DownloadManagerEngine(
    private val context: Context,
    private val httpClient: OkHttpClient = CatalogApiClient.defaultHttpClient(),
    private val json: Json = Json { ignoreUnknownKeys = true; prettyPrint = true }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    val packagesDir: File
        get() = File(context.filesDir, "packages").apply { mkdirs() }

    private val historyFile: File
        get() = File(context.filesDir, "download_history.json")

    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    init {
        loadHistory()
    }

    fun getDownloadedPackage(versionId: String): File? {
        val file = File(packagesDir, "$versionId.apk")
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun getStorageUsageBytes(): Long {
        return packagesDir.listFiles().orEmpty().sumOf { it.length() }
    }

    fun clearPackage(versionId: String): Boolean {
        val target = File(packagesDir, "$versionId.apk")
        val partial = File(packagesDir, "$versionId.apk.part")
        var deleted = false
        if (target.exists()) deleted = target.delete() || deleted
        if (partial.exists()) deleted = partial.delete() || deleted
        return deleted
    }

    fun clearAllPackages(): Int {
        var count = 0
        packagesDir.listFiles().orEmpty().forEach {
            if (it.isFile && it.delete()) count++
        }
        return count
    }

    fun enqueue(
        version: MinecraftVersion,
        wifiOnly: Boolean,
        autoVerifyIntegrity: Boolean
    ): DownloadTask {
        val existing = _tasks.value.firstOrNull {
            it.versionId == version.id && it.status in setOf(DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.VERIFYING)
        }
        if (existing != null) return existing

        val targetPath = File(packagesDir, "${version.id}.apk").absolutePath
        val now = System.currentTimeMillis()
        val task = DownloadTask(
            id = UUID.randomUUID().toString(),
            versionId = version.id,
            versionName = version.versionName,
            downloadUrl = version.downloadUrl,
            expectedSha256 = version.sha256,
            targetFilePath = targetPath,
            totalBytes = version.fileSizeBytes,
            status = DownloadStatus.QUEUED,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )

        _tasks.update { listOf(task) + it }
        persistHistory()
        startTask(task.id, wifiOnly, autoVerifyIntegrity)
        return task
    }

    fun pause(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        updateTask(taskId) {
            it.copy(status = DownloadStatus.PAUSED, speedBytesPerSec = 0L, updatedAtEpochMs = System.currentTimeMillis())
        }
    }

    fun resume(taskId: String, wifiOnly: Boolean, autoVerifyIntegrity: Boolean) {
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return
        if (task.status == DownloadStatus.DOWNLOADING) return
        startTask(taskId, wifiOnly, autoVerifyIntegrity)
    }

    fun retry(taskId: String, wifiOnly: Boolean, autoVerifyIntegrity: Boolean) {
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return
        updateTask(taskId) {
            it.copy(status = DownloadStatus.QUEUED, errorMessage = null, speedBytesPerSec = 0L, updatedAtEpochMs = System.currentTimeMillis())
        }
        startTask(taskId, wifiOnly, autoVerifyIntegrity)
    }

    fun cancel(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        val task = _tasks.value.firstOrNull { it.id == taskId }
        if (task != null) {
            File("${task.targetFilePath}.part").delete()
        }
        updateTask(taskId) {
            it.copy(status = DownloadStatus.CANCELLED, speedBytesPerSec = 0L, updatedAtEpochMs = System.currentTimeMillis())
        }
    }

    fun removeFromHistory(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        _tasks.update { it.filterNot { t -> t.id == taskId } }
        persistHistory()
    }

    private fun startTask(taskId: String, wifiOnly: Boolean, autoVerifyIntegrity: Boolean) {
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return

        if (task.downloadUrl.isBlank()) {
            updateTask(taskId) {
                it.copy(
                    status = DownloadStatus.FAILED,
                    errorMessage = "No authorized download URL is provided by the catalogue backend. Configure an HTTPS backend in Settings.",
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            }
            return
        }

        if (!task.downloadUrl.startsWith("https://", ignoreCase = true)) {
            updateTask(taskId) {
                it.copy(
                    status = DownloadStatus.FAILED,
                    errorMessage = "Refusing insecure download URL. Only HTTPS releases are permitted.",
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            }
            return
        }

        if (wifiOnly && !isOnUnmeteredNetwork()) {
            updateTask(taskId) {
                it.copy(
                    status = DownloadStatus.PAUSED,
                    errorMessage = "Waiting for Wi-Fi (Wi-Fi only downloads enabled in Settings).",
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            }
            return
        }

        val job = scope.launch {
            val partFile = File("${task.targetFilePath}.part")
            val finalFile = File(task.targetFilePath)
            try {
                var existingBytes = if (partFile.exists()) partFile.length() else 0L
                val requestBuilder = Request.Builder().url(task.downloadUrl)
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                updateTask(taskId) {
                    it.copy(status = DownloadStatus.DOWNLOADING, errorMessage = null, downloadedBytes = existingBytes)
                }

                DownloadForegroundService.startOrUpdate(context, task.versionName, task.progressPercent)

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IllegalStateException("Server returned HTTP ${response.code}")
                    }

                    val resumed = response.code == 206
                    val supportsResume = response.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true || resumed
                    if (!resumed && existingBytes > 0L) {
                        existingBytes = 0L
                        partFile.delete()
                    }

                    val body = response.body ?: throw IllegalStateException("Empty download stream")
                    val contentLen = body.contentLength()
                    val totalBytes = if (contentLen > 0L) existingBytes + contentLen else task.totalBytes

                    updateTask(taskId) {
                        it.copy(totalBytes = totalBytes, supportsResume = supportsResume)
                    }

                    RandomAccessFile(partFile, "rw").use { raf ->
                        if (resumed) raf.seek(existingBytes) else raf.setLength(0L)
                        val buffer = ByteArray(32 * 1024)
                        var downloaded = existingBytes
                        var lastUiTime = System.currentTimeMillis()
                        var bytesSinceLastUi = 0L

                        body.byteStream().use { input ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                raf.write(buffer, 0, read)
                                downloaded += read
                                bytesSinceLastUi += read

                                val now = System.currentTimeMillis()
                                val elapsed = now - lastUiTime
                                if (elapsed >= 300L) {
                                    val speed = (bytesSinceLastUi * 1000L) / elapsed
                                    val pct = if (totalBytes > 0L) ((downloaded * 100L) / totalBytes).toInt() else 0
                                    updateTask(taskId, persist = false) {
                                        it.copy(
                                            downloadedBytes = downloaded,
                                            speedBytesPerSec = speed,
                                            updatedAtEpochMs = now
                                        )
                                    }
                                    DownloadForegroundService.startOrUpdate(context, task.versionName, pct)
                                    lastUiTime = now
                                    bytesSinceLastUi = 0L
                                }
                            }
                        }
                    }
                }

                if (finalFile.exists()) finalFile.delete()
                partFile.renameTo(finalFile)

                if (autoVerifyIntegrity && task.expectedSha256.isNotBlank() && !task.expectedSha256.all { it == '0' }) {
                    updateTask(taskId) {
                        it.copy(status = DownloadStatus.VERIFYING, speedBytesPerSec = 0L)
                    }
                    val verify = IntegrityVerifier.verifyFile(finalFile, task.expectedSha256)
                    if (!verify.isValid) {
                        finalFile.delete()
                        updateTask(taskId) {
                            it.copy(
                                status = DownloadStatus.FAILED,
                                errorMessage = "SHA-256 verification failed. File removed for safety.",
                                updatedAtEpochMs = System.currentTimeMillis()
                            )
                        }
                        DownloadForegroundService.stop(context)
                        return@launch
                    }
                }

                updateTask(taskId) {
                    it.copy(
                        downloadedBytes = finalFile.length(),
                        totalBytes = finalFile.length(),
                        speedBytesPerSec = 0L,
                        status = DownloadStatus.READY_TO_INSTALL,
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                }
                DownloadForegroundService.stop(context)
            } catch (_: CancellationException) {
                DownloadForegroundService.stop(context)
            } catch (ex: Exception) {
                updateTask(taskId) {
                    it.copy(
                        status = DownloadStatus.FAILED,
                        speedBytesPerSec = 0L,
                        errorMessage = ex.localizedMessage ?: "Download failed.",
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                }
                DownloadForegroundService.stop(context)
            } finally {
                activeJobs.remove(taskId)
            }
        }
        activeJobs[taskId] = job
    }

    private fun isOnUnmeteredNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private fun updateTask(taskId: String, persist: Boolean = true, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { list -> list.map { if (it.id == taskId) transform(it) else it } }
        if (persist) persistHistory()
    }

    private fun loadHistory() {
        runCatching {
            if (historyFile.exists()) {
                val restored = json.decodeFromString<List<DownloadTask>>(historyFile.readText())
                    .map {
                        if (it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.VERIFYING) {
                            it.copy(status = DownloadStatus.PAUSED, speedBytesPerSec = 0L)
                        } else it
                    }
                _tasks.value = restored
            }
        }
    }

    private fun persistHistory() {
        runCatching {
            historyFile.writeText(json.encodeToString(_tasks.value))
        }
    }
}
