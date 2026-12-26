package com.bedrocklauncher.model

import kotlinx.serialization.Serializable

@Serializable
enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    VERIFYING,
    READY_TO_INSTALL,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Serializable
data class DownloadTask(
    val id: String,
    val versionId: String,
    val versionName: String,
    val downloadUrl: String,
    val expectedSha256: String,
    val targetFilePath: String,
    val totalBytes: Long,
    val downloadedBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val supportsResume: Boolean = true,
    val errorMessage: String? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

@Serializable
data class CompatibilityCheckResult(
    val isCompatible: Boolean,
    val isDowngrade: Boolean,
    val isUpgrade: Boolean,
    val sdkCompatible: Boolean,
    val abiCompatible: Boolean,
    val requiresUninstallFirst: Boolean,
    val worldRiskLevel: WorldRiskLevel,
    val warnings: List<String>,
    val blockingReasons: List<String>
)

@Serializable
enum class WorldRiskLevel {
    NONE,
    LOW,
    HIGH
}

@Serializable
data class WorldBackup(
    val id: String,
    val label: String,
    val sourceVersionName: String,
    val archivePath: String,
    val sizeBytes: Long,
    val createdAtEpochMs: Long
)

@Serializable
enum class LauncherAccent {
    EMERALD,
    DIAMOND,
    GOLD,
    NETHERITE
}

@Serializable
data class LauncherSettings(
    val catalogEndpointUrl: String = "",
    val wifiOnlyDownloads: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val autoVerifyIntegrity: Boolean = true,
    val keepDownloadedPackages: Boolean = true,
    val promptWorldBackupOnDowngrade: Boolean = true,
    val showBetaAndPreviewChannels: Boolean = true,
    val accent: LauncherAccent = LauncherAccent.EMERALD,
    val customRuntimePackage: String = "com.mojang.minecraftpe"
)

sealed interface RuntimeLaunchResult {
    data class Launched(val packageName: String, val versionName: String) : RuntimeLaunchResult
    data class RuntimeNotInstalled(val packageName: String) : RuntimeLaunchResult
    data class VersionMismatch(
        val requestedVersion: String,
        val installedVersion: String
    ) : RuntimeLaunchResult
    data class Failed(val reason: String) : RuntimeLaunchResult
}

sealed interface InstallResult {
    data class InstallerOpened(val versionName: String) : InstallResult
    data class PermissionRequired(val packageName: String) : InstallResult
    data class DowngradeBlockedByAndroid(
        val installedVersion: String,
        val targetVersion: String,
        val reason: String
    ) : InstallResult
    data class IntegrityFailed(val expected: String, val actual: String) : InstallResult
    data class Failed(val reason: String) : InstallResult
}
