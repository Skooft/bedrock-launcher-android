package com.bedrocklauncher.model

import kotlinx.serialization.Serializable

@Serializable
enum class ReleaseChannel {
    RELEASE,
    BETA,
    PREVIEW
}

@Serializable
data class CompatibilityInfo(
    val minSdk: Int,
    val supportedAbis: List<String>,
    val packageName: String = "com.mojang.minecraftpe",
    val worldFormatVersion: Int = 10,
    val notes: String = ""
)

@Serializable
data class MinecraftVersion(
    val id: String,
    val versionName: String,
    val versionCode: Long,
    val channel: ReleaseChannel = ReleaseChannel.RELEASE,
    val releaseDate: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val fileSizeBytes: Long,
    val sha256: String,
    val signatureDigest: String? = null,
    val compatibility: CompatibilityInfo,
    val isLatest: Boolean = false
)

@Serializable
data class InstalledVersion(
    val versionName: String,
    val versionCode: Long,
    val packageName: String,
    val sourceApkPath: String? = null,
    val isManagedArchive: Boolean = false,
    val installedSizeBytes: Long = 0L,
    val installedAtEpochMs: Long = 0L,
    val isSystemDetected: Boolean = false
)

@Serializable
data class CatalogManifest(
    val schemaVersion: Int = 1,
    val generatedAt: String,
    val publisher: String,
    val minimumLauncherVersion: String = "1.0.0",
    val versions: List<MinecraftVersion>,
    val news: List<NewsItem> = emptyList()
)

@Serializable
data class NewsItem(
    val id: String,
    val title: String,
    val summary: String,
    val category: String,
    val publishedDate: String,
    val artworkKey: String,
    val articleUrl: String? = null
)

@Serializable
data class UserProfile(
    val displayName: String = "Player",
    val accountLabel: String = "Local Profile",
    val editionLabel: String = "Bedrock Edition",
    val isSignedIn: Boolean = false
)
