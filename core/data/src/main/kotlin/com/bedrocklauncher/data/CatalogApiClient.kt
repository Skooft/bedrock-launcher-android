package com.bedrocklauncher.data

import com.bedrocklauncher.model.CatalogManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

data class CatalogFetchResult(
    val manifest: CatalogManifest? = null,
    val etag: String? = null,
    val notModified: Boolean = false,
    val errorMessage: String? = null
)

class CatalogApiClient(
    private val httpClient: OkHttpClient = defaultHttpClient(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }
) {
    suspend fun fetchManifest(endpointUrl: String, cachedEtag: String? = null): CatalogFetchResult =
        withContext(Dispatchers.IO) {
            val trimmed = endpointUrl.trim()
            if (trimmed.isEmpty()) {
                return@withContext CatalogFetchResult(
                    errorMessage = "No backend catalogue URL configured. Showing local schema preview."
                )
            }
            if (!trimmed.startsWith("https://", ignoreCase = true)) {
                return@withContext CatalogFetchResult(
                    errorMessage = "Catalogue endpoint must use HTTPS for secure release verification."
                )
            }

            val requestBuilder = Request.Builder()
                .url(trimmed)
                .header("Accept", "application/json")
                .header("User-Agent", "BedrockLauncher-Android/1.0")
            if (!cachedEtag.isNullOrBlank()) {
                requestBuilder.header("If-None-Match", cachedEtag)
            }

            try {
                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    if (response.code == 304) {
                        return@withContext CatalogFetchResult(
                            notModified = true,
                            etag = response.header("ETag") ?: cachedEtag
                        )
                    }
                    if (!response.isSuccessful) {
                        return@withContext CatalogFetchResult(
                            errorMessage = "Catalogue server returned HTTP ${response.code}."
                        )
                    }
                    val body = response.body?.string()
                        ?: return@withContext CatalogFetchResult(errorMessage = "Catalogue response body was empty.")
                    val manifest = json.decodeFromString(CatalogManifest.serializer(), body)
                    CatalogFetchResult(
                        manifest = manifest,
                        etag = response.header("ETag")
                    )
                }
            } catch (ex: IOException) {
                CatalogFetchResult(errorMessage = "Network error reaching catalogue: ${ex.localizedMessage ?: "unknown"}")
            } catch (ex: Exception) {
                CatalogFetchResult(errorMessage = "Invalid catalogue manifest: ${ex.localizedMessage ?: "parse error"}")
            }
        }

    companion object {
        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
