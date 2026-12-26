package com.bedrocklauncher.runtime

import android.content.Context
import com.bedrocklauncher.model.WorldBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Manages launcher-side world backups stored in app-private storage.
 *
 * Note: On Android 11+ (Scoped Storage), direct silent access to another app's
 * `/Android/data/com.mojang.minecraftpe/` directory is restricted by the OS.
 * Real world imports use the Storage Access Framework (SAF) document picker,
 * while this manager handles safe zip archiving, listing, restore extraction, and cleanup.
 */
class WorldBackupManager(private val context: Context) {

    private val backupsDir: File
        get() = File(context.filesDir, "world_backups").apply { mkdirs() }

    suspend fun listBackups(): List<WorldBackup> = withContext(Dispatchers.IO) {
        backupsDir.listFiles { file -> file.extension.equals("zip", ignoreCase = true) }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
            .map { file ->
                val rawName = file.nameWithoutExtension
                val versionTag = rawName.substringAfter("__v", missingDelimiterValue = "unknown")
                val label = rawName.substringBefore("__v").replace('_', ' ')
                WorldBackup(
                    id = file.name,
                    label = label.ifBlank { "World Backup" },
                    sourceVersionName = versionTag,
                    archivePath = file.absolutePath,
                    sizeBytes = file.length(),
                    createdAtEpochMs = file.lastModified()
                )
            }
    }

    suspend fun createSnapshotBackup(
        label: String,
        sourceVersionName: String,
        sourceFolder: File? = null
    ): WorldBackup = withContext(Dispatchers.IO) {
        val safeLabel = label.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "WorldBackup" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${safeLabel}_${stamp}__v${sourceVersionName}.zip"
        val outFile = File(backupsDir, fileName)

        ZipOutputStream(FileOutputStream(outFile).buffered()).use { zip ->
            if (sourceFolder != null && sourceFolder.exists() && sourceFolder.isDirectory) {
                sourceFolder.walkTopDown()
                    .filter { it.isFile }
                    .forEach { file ->
                        val entryName = sourceFolder.toURI().relativize(file.toURI()).path
                        zip.putNextEntry(ZipEntry(entryName))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
            } else {
                // Record a metadata manifest entry when SAF source directory isn't attached yet.
                val manifestEntry = ZipEntry("backup-manifest.json")
                zip.putNextEntry(manifestEntry)
                val payload = """
                    {
                      "id": "${UUID.randomUUID()}",
                      "label": "$label",
                      "sourceVersion": "$sourceVersionName",
                      "createdAt": "${SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())}",
                      "storageNote": "Select your minecraftWorlds folder via Storage Access Framework to archive world files directly."
                    }
                """.trimIndent()
                zip.write(payload.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }

        WorldBackup(
            id = outFile.name,
            label = label.ifBlank { "World Backup" },
            sourceVersionName = sourceVersionName,
            archivePath = outFile.absolutePath,
            sizeBytes = outFile.length(),
            createdAtEpochMs = outFile.lastModified()
        )
    }

    suspend fun restoreBackupToDirectory(backup: WorldBackup, destinationDir: File): Boolean =
        withContext(Dispatchers.IO) {
            val archive = File(backup.archivePath)
            if (!archive.exists()) return@withContext false
            destinationDir.mkdirs()

            val canonicalDest = destinationDir.canonicalPath
            ZipInputStream(archive.inputStream().buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val outFile = File(destinationDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                        throw SecurityException("Zip slip detected in backup archive: ${entry.name}")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { out -> zip.copyTo(out) }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            true
        }

    suspend fun deleteBackup(backupId: String): Boolean = withContext(Dispatchers.IO) {
        val target = File(backupsDir, backupId)
        target.exists() && target.delete()
    }
}
