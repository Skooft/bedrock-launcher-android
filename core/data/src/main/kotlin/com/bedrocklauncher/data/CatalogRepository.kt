package com.bedrocklauncher.data

import android.content.Context
import com.bedrocklauncher.model.CatalogManifest
import com.bedrocklauncher.model.CompatibilityInfo
import com.bedrocklauncher.model.MinecraftVersion
import com.bedrocklauncher.model.NewsItem
import com.bedrocklauncher.model.ReleaseChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

data class CatalogState(
    val manifest: CatalogManifest? = null,
    val isLoading: Boolean = false,
    val isUsingCachedOrDemoCatalog: Boolean = true,
    val lastSyncedLabel: String = "Local catalog preview",
    val errorMessage: String? = null
)

class CatalogRepository(
    private val context: Context,
    private val apiClient: CatalogApiClient = CatalogApiClient(),
    private val json: Json = Json { ignoreUnknownKeys = true; prettyPrint = true }
) {
    private val cacheFile: File
        get() = File(context.filesDir, "catalog_cache.json")
    private val etagFile: File
        get() = File(context.filesDir, "catalog_etag.txt")

    private val _state = MutableStateFlow(CatalogState(manifest = createReferenceManifest()))
    val state: StateFlow<CatalogState> = _state.asStateFlow()

    suspend fun loadCachedOrReference() = withContext(Dispatchers.IO) {
        if (cacheFile.exists()) {
            runCatching {
                val cached = json.decodeFromString(CatalogManifest.serializer(), cacheFile.readText())
                _state.value = CatalogState(
                    manifest = cached,
                    isLoading = false,
                    isUsingCachedOrDemoCatalog = true,
                    lastSyncedLabel = "Loaded from cache (${cached.generatedAt})"
                )
                return@withContext
            }
        }
        _state.value = CatalogState(
            manifest = createReferenceManifest(),
            isLoading = false,
            isUsingCachedOrDemoCatalog = true,
            lastSyncedLabel = "Reference schema (configure HTTPS backend in Settings)"
        )
    }

    suspend fun syncFromBackend(endpointUrl: String): CatalogState {
        _state.value = _state.value.copy(isLoading = true, errorMessage = null)
        val cachedEtag = withContext(Dispatchers.IO) {
            if (etagFile.exists()) etagFile.readText().trim() else null
        }

        val result = apiClient.fetchManifest(endpointUrl, cachedEtag)
        return when {
            result.notModified -> {
                val updated = _state.value.copy(
                    isLoading = false,
                    isUsingCachedOrDemoCatalog = false,
                    lastSyncedLabel = "Up to date",
                    errorMessage = null
                )
                _state.value = updated
                updated
            }
            result.manifest != null -> {
                withContext(Dispatchers.IO) {
                    cacheFile.writeText(json.encodeToString(result.manifest))
                    result.etag?.let { etagFile.writeText(it) }
                }
                val updated = CatalogState(
                    manifest = result.manifest,
                    isLoading = false,
                    isUsingCachedOrDemoCatalog = false,
                    lastSyncedLabel = "Synced (${result.manifest.generatedAt})",
                    errorMessage = null
                )
                _state.value = updated
                updated
            }
            else -> {
                val updated = _state.value.copy(
                    isLoading = false,
                    errorMessage = result.errorMessage
                )
                _state.value = updated
                updated
            }
        }
    }

    /**
     * Reference manifest used before the owner connects a live HTTPS catalogue backend.
     * Note: downloadUrl values are intentionally placeholder-free / non-live until supplied by the backend.
     */
    private fun createReferenceManifest(): CatalogManifest = CatalogManifest(
        schemaVersion = 1,
        generatedAt = "2026-12-24",
        publisher = "Bedrock Launcher Catalogue (Backend Required)",
        minimumLauncherVersion = "1.0.0",
        versions = listOf(
            MinecraftVersion(
                id = "bedrock-1.21.50",
                versionName = "1.21.50",
                versionCode = 972105001L,
                channel = ReleaseChannel.RELEASE,
                releaseDate = "Dec 3, 2026",
                releaseNotes = "Latest stable Bedrock release. Includes performance tuning, rendering stability improvements, and updated world generation checks.",
                downloadUrl = "",
                fileSizeBytes = 642_000_000L,
                sha256 = "0000000000000000000000000000000000000000000000000000000000000000",
                compatibility = CompatibilityInfo(
                    minSdk = 26,
                    supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                    worldFormatVersion = 12,
                    notes = "Standard arm64/v7a release."
                ),
                isLatest = true
            ),
            MinecraftVersion(
                id = "bedrock-1.21.44",
                versionName = "1.21.44",
                versionCode = 972104401L,
                channel = ReleaseChannel.RELEASE,
                releaseDate = "Nov 12, 2026",
                releaseNotes = "Hotfix release resolving multiplayer realm disconnects, inventory touch responsiveness, and shader memory usage.",
                downloadUrl = "",
                fileSizeBytes = 631_500_000L,
                sha256 = "0000000000000000000000000000000000000000000000000000000000000000",
                compatibility = CompatibilityInfo(
                    minSdk = 26,
                    supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                    worldFormatVersion = 12,
                    notes = "Compatible with 1.21.4x servers."
                )
            ),
            MinecraftVersion(
                id = "bedrock-1.21.30",
                versionName = "1.21.30",
                versionCode = 972103001L,
                channel = ReleaseChannel.RELEASE,
                releaseDate = "Sep 17, 2026",
                releaseNotes = "Popular server compatibility milestone. Recommended for communities pinned to older Bedrock dedicated servers.",
                downloadUrl = "",
                fileSizeBytes = 618_200_000L,
                sha256 = "0000000000000000000000000000000000000000000000000000000000000000",
                compatibility = CompatibilityInfo(
                    minSdk = 26,
                    supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                    worldFormatVersion = 11,
                    notes = "Older world format (v11). Back up worlds saved in 1.21.40+ before downgrading."
                )
            ),
            MinecraftVersion(
                id = "bedrock-1.20.81",
                versionName = "1.20.81",
                versionCode = 972008101L,
                channel = ReleaseChannel.RELEASE,
                releaseDate = "Apr 23, 2026",
                releaseNotes = "Legacy 1.20 branch maintained for older add-ons, custom resource packs, and long-running survival worlds.",
                downloadUrl = "",
                fileSizeBytes = 584_900_000L,
                sha256 = "0000000000000000000000000000000000000000000000000000000000000000",
                compatibility = CompatibilityInfo(
                    minSdk = 26,
                    supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                    worldFormatVersion = 10,
                    notes = "Major branch downgrade from 1.21. Worlds saved in 1.21 will not open cleanly."
                )
            ),
            MinecraftVersion(
                id = "bedrock-1.21.60-preview",
                versionName = "1.21.60.21-preview",
                versionCode = 972106021L,
                channel = ReleaseChannel.PREVIEW,
                releaseDate = "Dec 18, 2026",
                releaseNotes = "Preview build containing early technical updates, experimental worldgen flags, and touch UI refinements.",
                downloadUrl = "",
                fileSizeBytes = 655_400_000L,
                sha256 = "0000000000000000000000000000000000000000000000000000000000000000",
                compatibility = CompatibilityInfo(
                    minSdk = 26,
                    supportedAbis = listOf("arm64-v8a"),
                    worldFormatVersion = 13,
                    notes = "arm64-v8a only. Experimental build — back up worlds first."
                )
            )
        ),
        news = listOf(
            NewsItem(
                id = "news-1",
                title = "Version Manager & Safe Downgrades",
                summary = "Switch between authorized Bedrock releases with automated compatibility checks, SHA-256 verification, and world backup prompts.",
                category = "LAUNCHER",
                publishedDate = "Dec 24, 2026",
                artworkKey = "hero"
            ),
            NewsItem(
                id = "news-2",
                title = "Bedrock 1.21.50 Stability Notes",
                summary = "Frame pacing improvements on landscape handhelds and updated cavern lighting performance across mid-range GPUs.",
                category = "PATCH NOTES",
                publishedDate = "Dec 3, 2026",
                artworkKey = "cave"
            ),
            NewsItem(
                id = "news-3",
                title = "Always Back Up Worlds Before Rollback",
                summary = "Downgrading across major world format revisions can cause missing blocks or chunk resets. Create a snapshot first.",
                category = "GUIDES",
                publishedDate = "Nov 18, 2026",
                artworkKey = "village"
            )
        )
    )
}
