package com.bedrocklauncher.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bedrocklauncher.data.CatalogRepository
import com.bedrocklauncher.data.CatalogState
import com.bedrocklauncher.data.DownloadManagerEngine
import com.bedrocklauncher.data.LauncherPreferences
import com.bedrocklauncher.model.CompatibilityCheckResult
import com.bedrocklauncher.model.DownloadStatus
import com.bedrocklauncher.model.DownloadTask
import com.bedrocklauncher.model.InstallResult
import com.bedrocklauncher.model.InstalledVersion
import com.bedrocklauncher.model.LauncherAccent
import com.bedrocklauncher.model.LauncherSettings
import com.bedrocklauncher.model.MinecraftVersion
import com.bedrocklauncher.model.ReleaseChannel
import com.bedrocklauncher.model.RuntimeLaunchResult
import com.bedrocklauncher.model.UserProfile
import com.bedrocklauncher.model.WorldBackup
import com.bedrocklauncher.runtime.AndroidPackageManagerRuntime
import com.bedrocklauncher.runtime.BedrockRuntimeProvider
import com.bedrocklauncher.runtime.CompatibilityChecker
import com.bedrocklauncher.runtime.WorldBackupManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BannerTone { INFO, SUCCESS, WARNING, ERROR }

data class StatusNotice(
    val message: String,
    val tone: BannerTone = BannerTone.INFO,
    val actionLabel: String? = null,
    val actionType: NoticeAction? = null
)

enum class NoticeAction {
    OPEN_INSTALL_SETTINGS,
    OPEN_DOWNLOADS,
    OPEN_SETTINGS,
    REFRESH_RUNTIME
}

data class DowngradeSession(
    val targetVersion: MinecraftVersion,
    val compatibility: CompatibilityCheckResult,
    val currentStep: Int = 0, // 0: Review & Compatibility, 1: World Backup, 2: Download & Verify, 3: Android Install
    val backupCompleted: Boolean = false,
    val backupSkipped: Boolean = false,
    val backupError: String? = null,
    val isCreatingBackup: Boolean = false
)

data class LauncherUiState(
    val destination: LauncherDestination = LauncherDestination.HOME,
    val profile: UserProfile = UserProfile(),
    val settings: LauncherSettings = LauncherSettings(),
    val catalog: CatalogState = CatalogState(),
    val selectedVersionId: String? = null,
    val installedRuntime: InstalledVersion? = null,
    val downloadedVersionIds: Set<String> = emptySet(),
    val downloads: List<DownloadTask> = emptyList(),
    val backups: List<WorldBackup> = emptyList(),
    val storageUsageBytes: Long = 0L,
    val notice: StatusNotice? = null,
    val downgradeSession: DowngradeSession? = null,
    val deviceSdk: Int = Build.VERSION.SDK_INT,
    val deviceAbis: List<String> = Build.SUPPORTED_ABIS.toList()
) {
    val visibleVersions: List<MinecraftVersion>
        get() {
            val all = catalog.manifest?.versions.orEmpty()
            return if (settings.showBetaAndPreviewChannels) all
            else all.filter { it.channel == ReleaseChannel.RELEASE }
        }

    val selectedVersion: MinecraftVersion?
        get() = visibleVersions.firstOrNull { it.id == selectedVersionId }
            ?: visibleVersions.firstOrNull { it.isLatest }
            ?: visibleVersions.firstOrNull()

    val activeDownloadCount: Int
        get() = downloads.count {
            it.status == DownloadStatus.DOWNLOADING ||
                it.status == DownloadStatus.QUEUED ||
                it.status == DownloadStatus.VERIFYING
        }

    val latestDownload: DownloadTask?
        get() = downloads.firstOrNull {
            it.status == DownloadStatus.DOWNLOADING ||
                it.status == DownloadStatus.VERIFYING ||
                it.status == DownloadStatus.PAUSED
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = LauncherPreferences(application)
    private val catalogRepository = CatalogRepository(application)
    private val downloadEngine = DownloadManagerEngine(application)
    private val backupManager = WorldBackupManager(application)
    private val runtimeProvider: BedrockRuntimeProvider = AndroidPackageManagerRuntime(
        context = application,
        fileProviderAuthority = "${application.packageName}.fileprovider"
    )
    private val compatibilityChecker = CompatibilityChecker(
        deviceSdk = Build.VERSION.SDK_INT,
        deviceAbis = Build.SUPPORTED_ABIS.toList()
    )

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            catalogRepository.loadCachedOrReference()
            refreshRuntimeAndStorage()
            val initialSettings = preferences.settings.first()
            if (initialSettings.autoCheckUpdates && initialSettings.catalogEndpointUrl.isNotBlank()) {
                catalogRepository.syncFromBackend(initialSettings.catalogEndpointUrl)
            }
        }

        viewModelScope.launch {
            catalogRepository.state.collect { cat ->
                _uiState.update { it.copy(catalog = cat) }
            }
        }

        viewModelScope.launch {
            preferences.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                refreshInstalledRuntime(settings.customRuntimePackage)
            }
        }

        viewModelScope.launch {
            preferences.selectedVersionId.collect { id ->
                _uiState.update { it.copy(selectedVersionId = id) }
            }
        }

        viewModelScope.launch {
            downloadEngine.tasks.collect { tasks ->
                _uiState.update { state ->
                    state.copy(
                        downloads = tasks,
                        downloadedVersionIds = resolveDownloadedIds(state.visibleVersions),
                        storageUsageBytes = downloadEngine.getStorageUsageBytes()
                    )
                }
            }
        }
    }

    fun navigateTo(destination: LauncherDestination) {
        _uiState.update { it.copy(destination = destination) }
        if (destination == LauncherDestination.SETTINGS || destination == LauncherDestination.VERSIONS) {
            refreshRuntimeAndStorage()
        }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun handleNoticeAction(action: NoticeAction) {
        when (action) {
            NoticeAction.OPEN_INSTALL_SETTINGS -> runtimeProvider.openInstallPermissionSettings()
            NoticeAction.OPEN_DOWNLOADS -> navigateTo(LauncherDestination.DOWNLOADS)
            NoticeAction.OPEN_SETTINGS -> navigateTo(LauncherDestination.SETTINGS)
            NoticeAction.REFRESH_RUNTIME -> refreshRuntimeAndStorage()
        }
        dismissNotice()
    }

    fun selectVersion(version: MinecraftVersion) {
        viewModelScope.launch {
            preferences.updateSelectedVersionId(version.id)
        }
    }

    fun refreshRuntimeAndStorage() {
        viewModelScope.launch {
            val pkg = _uiState.value.settings.customRuntimePackage
            refreshInstalledRuntime(pkg)
            val backups = backupManager.listBackups()
            _uiState.update { state ->
                state.copy(
                    backups = backups,
                    storageUsageBytes = downloadEngine.getStorageUsageBytes(),
                    downloadedVersionIds = resolveDownloadedIds(state.visibleVersions)
                )
            }
        }
    }

    private fun refreshInstalledRuntime(packageName: String) {
        val detected = runtimeProvider.detectInstalledRuntime(packageName)
        _uiState.update { it.copy(installedRuntime = detected) }
    }

    private fun resolveDownloadedIds(versions: List<MinecraftVersion>): Set<String> {
        return versions.filter { downloadEngine.getDownloadedPackage(it.id) != null }
            .map { it.id }
            .toSet()
    }

    fun syncCatalogNow() {
        viewModelScope.launch {
            val endpoint = _uiState.value.settings.catalogEndpointUrl
            val result = catalogRepository.syncFromBackend(endpoint)
            val err = result.errorMessage
            val notice = if (err != null) {
                StatusNotice(err, BannerTone.WARNING, "Settings", NoticeAction.OPEN_SETTINGS)
            } else {
                StatusNotice("Catalogue updated: ${result.lastSyncedLabel}", BannerTone.SUCCESS)
            }
            _uiState.update { it.copy(notice = notice) }
        }
    }

    fun onPlayClicked() {
        val state = _uiState.value
        val selected = state.selectedVersion
        if (selected == null) {
            _uiState.update {
                it.copy(notice = StatusNotice("No version selected. Choose one in Versions.", BannerTone.WARNING))
            }
            return
        }

        val pkg = selected.compatibility.packageName.ifBlank { state.settings.customRuntimePackage }
        when (val result = runtimeProvider.launchRuntime(pkg, selected.versionName)) {
            is RuntimeLaunchResult.Launched -> {
                _uiState.update {
                    it.copy(notice = StatusNotice("Launched ${result.packageName} (${result.versionName}).", BannerTone.SUCCESS))
                }
            }
            is RuntimeLaunchResult.RuntimeNotInstalled -> {
                val downloaded = downloadEngine.getDownloadedPackage(selected.id)
                if (downloaded != null) {
                    installDownloadedPackage(selected)
                } else {
                    _uiState.update {
                        it.copy(
                            notice = StatusNotice(
                                "Minecraft Bedrock runtime (${result.packageName}) is not installed on this device. Install an authorized package first.",
                                BannerTone.WARNING,
                                "Downloads",
                                NoticeAction.OPEN_DOWNLOADS
                            )
                        )
                    }
                }
            }
            is RuntimeLaunchResult.VersionMismatch -> {
                _uiState.update {
                    it.copy(
                        notice = StatusNotice(
                            "Installed runtime is ${result.installedVersion}, but ${result.requestedVersion} is selected. Download/install ${result.requestedVersion} or switch the active version.",
                            BannerTone.WARNING
                        )
                    )
                }
            }
            is RuntimeLaunchResult.Failed -> {
                _uiState.update {
                    it.copy(notice = StatusNotice(result.reason, BannerTone.ERROR))
                }
            }
        }
    }

    fun requestDownloadOrDowngrade(version: MinecraftVersion) {
        val installed = _uiState.value.installedRuntime
        val compat = compatibilityChecker.evaluate(version, installed)

        if (compat.isDowngrade && _uiState.value.settings.promptWorldBackupOnDowngrade) {
            _uiState.update {
                it.copy(downgradeSession = DowngradeSession(targetVersion = version, compatibility = compat))
            }
            return
        }

        enqueueDownload(version)
    }

    fun startDowngradeWizard(version: MinecraftVersion) {
        val compat = compatibilityChecker.evaluate(version, _uiState.value.installedRuntime)
        _uiState.update {
            it.copy(downgradeSession = DowngradeSession(targetVersion = version, compatibility = compat))
        }
    }

    fun dismissDowngradeWizard() {
        _uiState.update { it.copy(downgradeSession = null) }
    }

    fun setDowngradeStep(step: Int) {
        _uiState.update { state ->
            state.copy(downgradeSession = state.downgradeSession?.copy(currentStep = step.coerceIn(0, 3)))
        }
    }

    fun skipBackupInDowngrade() {
        _uiState.update { state ->
            state.copy(downgradeSession = state.downgradeSession?.copy(backupSkipped = true, currentStep = 2))
        }
    }

    fun createWorldBackup(label: String, advanceWizard: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(downgradeSession = state.downgradeSession?.copy(isCreatingBackup = true, backupError = null))
            }
            try {
                val ver = _uiState.value.installedRuntime?.versionName
                    ?: _uiState.value.selectedVersion?.versionName
                    ?: "unknown"
                val backup = backupManager.createSnapshotBackup(label = label, sourceVersionName = ver)
                val updated = backupManager.listBackups()
                _uiState.update { state ->
                    state.copy(
                        backups = updated,
                        notice = StatusNotice("Saved world backup snapshot '${backup.label}'.", BannerTone.SUCCESS),
                        downgradeSession = state.downgradeSession?.copy(
                            isCreatingBackup = false,
                            backupCompleted = true,
                            currentStep = if (advanceWizard) 2 else state.downgradeSession.currentStep
                        )
                    )
                }
            } catch (ex: Exception) {
                _uiState.update { state ->
                    state.copy(
                        notice = StatusNotice("Backup failed: ${ex.localizedMessage}", BannerTone.ERROR),
                        downgradeSession = state.downgradeSession?.copy(
                            isCreatingBackup = false,
                            backupError = ex.localizedMessage ?: "Backup failed"
                        )
                    )
                }
            }
        }
    }

    fun deleteBackup(backupId: String) {
        viewModelScope.launch {
            backupManager.deleteBackup(backupId)
            val updated = backupManager.listBackups()
            _uiState.update { it.copy(backups = updated) }
        }
    }

    fun enqueueDownload(version: MinecraftVersion) {
        val settings = _uiState.value.settings
        val task = downloadEngine.enqueue(
            version = version,
            wifiOnly = settings.wifiOnlyDownloads,
            autoVerifyIntegrity = settings.autoVerifyIntegrity
        )
        _uiState.update {
            it.copy(
                notice = StatusNotice(
                    message = if (task.downloadUrl.isBlank()) {
                        "Download queued for ${version.versionName} — configure an HTTPS catalogue URL in Settings to fetch real packages."
                    } else {
                        "Started download for Minecraft ${version.versionName}."
                    },
                    tone = if (task.downloadUrl.isBlank()) BannerTone.WARNING else BannerTone.INFO,
                    actionLabel = "Downloads",
                    actionType = NoticeAction.OPEN_DOWNLOADS
                )
            )
        }
    }

    fun pauseDownload(taskId: String) = downloadEngine.pause(taskId)

    fun resumeDownload(taskId: String) {
        val s = _uiState.value.settings
        downloadEngine.resume(taskId, s.wifiOnlyDownloads, s.autoVerifyIntegrity)
    }

    fun retryDownload(taskId: String) {
        val s = _uiState.value.settings
        downloadEngine.retry(taskId, s.wifiOnlyDownloads, s.autoVerifyIntegrity)
    }

    fun cancelDownload(taskId: String) = downloadEngine.cancel(taskId)

    fun removeDownloadHistory(taskId: String) = downloadEngine.removeFromHistory(taskId)

    fun installDownloadedPackage(version: MinecraftVersion) {
        val apkFile = downloadEngine.getDownloadedPackage(version.id)
        if (apkFile == null) {
            _uiState.update {
                it.copy(notice = StatusNotice("Package for ${version.versionName} is not downloaded yet.", BannerTone.WARNING))
            }
            return
        }

        when (
            val result = runtimeProvider.requestPackageInstall(
                apkFile = apkFile,
                targetVersionName = version.versionName,
                targetVersionCode = version.versionCode,
                expectedSha256 = if (_uiState.value.settings.autoVerifyIntegrity) version.sha256 else null
            )
        ) {
            is InstallResult.InstallerOpened -> {
                _uiState.update {
                    it.copy(
                        notice = StatusNotice(
                            "Android installer opened for ${result.versionName}. Confirm installation to finish.",
                            BannerTone.INFO,
                            "Refresh",
                            NoticeAction.REFRESH_RUNTIME
                        )
                    )
                }
            }
            is InstallResult.PermissionRequired -> {
                _uiState.update {
                    it.copy(
                        notice = StatusNotice(
                            "Enable 'Install unknown apps' permission for Bedrock Launcher to install packages.",
                            BannerTone.WARNING,
                            "Open Settings",
                            NoticeAction.OPEN_INSTALL_SETTINGS
                        )
                    )
                }
            }
            is InstallResult.DowngradeBlockedByAndroid -> {
                _uiState.update {
                    it.copy(
                        notice = StatusNotice(
                            result.reason,
                            BannerTone.WARNING
                        )
                    )
                }
            }
            is InstallResult.IntegrityFailed -> {
                _uiState.update {
                    it.copy(
                        notice = StatusNotice(
                            "SHA-256 mismatch! Expected ${result.expected.take(12)}…, got ${result.actual.take(12)}….",
                            BannerTone.ERROR
                        )
                    )
                }
            }
            is InstallResult.Failed -> {
                _uiState.update { it.copy(notice = StatusNotice(result.reason, BannerTone.ERROR)) }
            }
        }
    }

    fun requestUninstallInstalledRuntime() {
        val pkg = _uiState.value.installedRuntime?.packageName ?: _uiState.value.settings.customRuntimePackage
        runtimeProvider.requestPackageUninstall(pkg)
    }

    fun removeDownloadedArchive(versionId: String) {
        downloadEngine.clearPackage(versionId)
        refreshRuntimeAndStorage()
    }

    fun clearAllDownloadedArchives() {
        val removed = downloadEngine.clearAllPackages()
        refreshRuntimeAndStorage()
        _uiState.update {
            it.copy(notice = StatusNotice("Removed $removed cached package file(s).", BannerTone.INFO))
        }
    }

    fun updateCatalogEndpoint(url: String) = updateSettings { it.copy(catalogEndpointUrl = url.trim()) }
    fun updateWifiOnly(enabled: Boolean) = updateSettings { it.copy(wifiOnlyDownloads = enabled) }
    fun updateAutoCheck(enabled: Boolean) = updateSettings { it.copy(autoCheckUpdates = enabled) }
    fun updateAutoVerify(enabled: Boolean) = updateSettings { it.copy(autoVerifyIntegrity = enabled) }
    fun updateKeepPackages(enabled: Boolean) = updateSettings { it.copy(keepDownloadedPackages = enabled) }
    fun updatePromptBackup(enabled: Boolean) = updateSettings { it.copy(promptWorldBackupOnDowngrade = enabled) }
    fun updateShowBetaPreview(enabled: Boolean) = updateSettings { it.copy(showBetaAndPreviewChannels = enabled) }
    fun updateAccent(accent: LauncherAccent) = updateSettings { it.copy(accent = accent) }
    fun updateRuntimePackage(pkg: String) = updateSettings { it.copy(customRuntimePackage = pkg.trim().ifBlank { "com.mojang.minecraftpe" }) }

    private fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch {
            preferences.updateSettings(transform)
        }
    }
}
