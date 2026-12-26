package com.bedrocklauncher.runtime

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.bedrocklauncher.model.InstallResult
import com.bedrocklauncher.model.InstalledVersion
import com.bedrocklauncher.model.RuntimeLaunchResult
import java.io.File

/**
 * Modular contract separating the launcher UI from the underlying Android Bedrock runtime.
 * Implement this interface to plug in a legitimate Bedrock runtime host, secondary package,
 * or custom container bridge without coupling UI screens to Android PackageManager details.
 */
interface BedrockRuntimeProvider {
    fun detectInstalledRuntime(packageName: String): InstalledVersion?
    fun launchRuntime(packageName: String, expectedVersionName: String): RuntimeLaunchResult
    fun canRequestPackageInstalls(): Boolean
    fun openInstallPermissionSettings()
    fun requestPackageInstall(apkFile: File, targetVersionName: String, targetVersionCode: Long, expectedSha256: String? = null): InstallResult
    fun requestPackageUninstall(packageName: String)
}

class AndroidPackageManagerRuntime(
    private val context: Context,
    private val fileProviderAuthority: String
) : BedrockRuntimeProvider {

    private val packageManager: PackageManager = context.packageManager

    @Suppress("DEPRECATION")
    override fun detectInstalledRuntime(packageName: String): InstalledVersion? {
        return try {
            val info: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                packageManager.getPackageInfo(packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                info.versionCode.toLong()
            }
            val sourceDir = info.applicationInfo?.sourceDir
            val size = sourceDir?.let { File(it).takeIf(File::exists)?.length() } ?: 0L
            InstalledVersion(
                versionName = info.versionName ?: code.toString(),
                versionCode = code,
                packageName = packageName,
                sourceApkPath = sourceDir,
                isManagedArchive = false,
                installedSizeBytes = size,
                installedAtEpochMs = info.lastUpdateTime,
                isSystemDetected = true
            )
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    override fun launchRuntime(packageName: String, expectedVersionName: String): RuntimeLaunchResult {
        val installed = detectInstalledRuntime(packageName)
            ?: return RuntimeLaunchResult.RuntimeNotInstalled(packageName)

        if (expectedVersionName.isNotBlank() && installed.versionName != expectedVersionName) {
            return RuntimeLaunchResult.VersionMismatch(
                requestedVersion = expectedVersionName,
                installedVersion = installed.versionName
            )
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            ?: return RuntimeLaunchResult.Failed("Installed package '$packageName' has no launchable activity.")

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(launchIntent)
            RuntimeLaunchResult.Launched(packageName, installed.versionName)
        } catch (ex: Exception) {
            RuntimeLaunchResult.Failed(ex.localizedMessage ?: "Failed to start $packageName.")
        }
    }

    override fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    override fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    override fun requestPackageInstall(
        apkFile: File,
        targetVersionName: String,
        targetVersionCode: Long,
        expectedSha256: String?
    ): InstallResult {
        if (!apkFile.exists()) {
            return InstallResult.Failed("Package file does not exist: ${apkFile.name}")
        }

        if (!canRequestPackageInstalls()) {
            return InstallResult.PermissionRequired(context.packageName)
        }

        if (!expectedSha256.isNullOrBlank()) {
            val verification = IntegrityVerifier.verifyFile(apkFile, expectedSha256)
            if (!verification.isValid) {
                return InstallResult.IntegrityFailed(verification.expectedHash, verification.actualHash)
            }
        }

        // Check if Android will reject this as an in-place downgrade
        val archiveInfo = packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        val pkgName = archiveInfo?.packageName
        if (pkgName != null) {
            val existing = detectInstalledRuntime(pkgName)
            if (existing != null && targetVersionCode < existing.versionCode) {
                return InstallResult.DowngradeBlockedByAndroid(
                    installedVersion = existing.versionName,
                    targetVersion = targetVersionName,
                    reason = "Android forbids in-place downgrades of signed packages. Back up worlds, uninstall ${existing.versionName}, then install $targetVersionName."
                )
            }
        }

        return try {
            val contentUri = FileProvider.getUriForFile(context, fileProviderAuthority, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallResult.InstallerOpened(targetVersionName)
        } catch (ex: Exception) {
            InstallResult.Failed(ex.localizedMessage ?: "Unable to launch Android package installer.")
        }
    }

    override fun requestPackageUninstall(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
