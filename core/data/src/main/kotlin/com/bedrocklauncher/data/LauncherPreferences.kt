package com.bedrocklauncher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bedrocklauncher.model.LauncherAccent
import com.bedrocklauncher.model.LauncherSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "bedrock_launcher_prefs")

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val CATALOG_ENDPOINT = stringPreferencesKey("catalog_endpoint_url")
        val SELECTED_VERSION_ID = stringPreferencesKey("selected_version_id")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_downloads")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val AUTO_VERIFY_INTEGRITY = booleanPreferencesKey("auto_verify_integrity")
        val KEEP_PACKAGES = booleanPreferencesKey("keep_downloaded_packages")
        val PROMPT_BACKUP = booleanPreferencesKey("prompt_world_backup_on_downgrade")
        val SHOW_BETA_PREVIEW = booleanPreferencesKey("show_beta_and_preview_channels")
        val ACCENT = stringPreferencesKey("launcher_accent")
        val RUNTIME_PACKAGE = stringPreferencesKey("custom_runtime_package")
    }

    val settings: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        LauncherSettings(
            catalogEndpointUrl = prefs[Keys.CATALOG_ENDPOINT].orEmpty(),
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY] ?: false,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            autoVerifyIntegrity = prefs[Keys.AUTO_VERIFY_INTEGRITY] ?: true,
            keepDownloadedPackages = prefs[Keys.KEEP_PACKAGES] ?: true,
            promptWorldBackupOnDowngrade = prefs[Keys.PROMPT_BACKUP] ?: true,
            showBetaAndPreviewChannels = prefs[Keys.SHOW_BETA_PREVIEW] ?: true,
            accent = prefs[Keys.ACCENT]?.let { runCatching { LauncherAccent.valueOf(it) }.getOrNull() }
                ?: LauncherAccent.EMERALD,
            customRuntimePackage = prefs[Keys.RUNTIME_PACKAGE] ?: "com.mojang.minecraftpe"
        )
    }

    val selectedVersionId: Flow<String?> = context.launcherDataStore.data.map { it[Keys.SELECTED_VERSION_ID] }

    suspend fun updateSelectedVersionId(versionId: String) {
        context.launcherDataStore.edit { it[Keys.SELECTED_VERSION_ID] = versionId }
    }

    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        context.launcherDataStore.edit { prefs ->
            val current = LauncherSettings(
                catalogEndpointUrl = prefs[Keys.CATALOG_ENDPOINT].orEmpty(),
                wifiOnlyDownloads = prefs[Keys.WIFI_ONLY] ?: false,
                autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
                autoVerifyIntegrity = prefs[Keys.AUTO_VERIFY_INTEGRITY] ?: true,
                keepDownloadedPackages = prefs[Keys.KEEP_PACKAGES] ?: true,
                promptWorldBackupOnDowngrade = prefs[Keys.PROMPT_BACKUP] ?: true,
                showBetaAndPreviewChannels = prefs[Keys.SHOW_BETA_PREVIEW] ?: true,
                accent = prefs[Keys.ACCENT]?.let { runCatching { LauncherAccent.valueOf(it) }.getOrNull() }
                    ?: LauncherAccent.EMERALD,
                customRuntimePackage = prefs[Keys.RUNTIME_PACKAGE] ?: "com.mojang.minecraftpe"
            )
            val updated = transform(current)
            prefs[Keys.CATALOG_ENDPOINT] = updated.catalogEndpointUrl
            prefs[Keys.WIFI_ONLY] = updated.wifiOnlyDownloads
            prefs[Keys.AUTO_CHECK_UPDATES] = updated.autoCheckUpdates
            prefs[Keys.AUTO_VERIFY_INTEGRITY] = updated.autoVerifyIntegrity
            prefs[Keys.KEEP_PACKAGES] = updated.keepDownloadedPackages
            prefs[Keys.PROMPT_BACKUP] = updated.promptWorldBackupOnDowngrade
            prefs[Keys.SHOW_BETA_PREVIEW] = updated.showBetaAndPreviewChannels
            prefs[Keys.ACCENT] = updated.accent.name
            prefs[Keys.RUNTIME_PACKAGE] = updated.customRuntimePackage
        }
    }
}
