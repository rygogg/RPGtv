package com.example.data.vod

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class ExternalCatalogDescriptor(
    val sourceName: String,
    val baseUrl: String,
    val type: String, // "movie" or "series"
    val id: String,
    val name: String
)

data class ExternalCatalogItem(
    val id: String,
    val type: String, // "movie" or "series"
    val title: String,
    val posterUrl: String,
    val backdropUrl: String,
    val description: String,
    val year: String,
    val rating: Double,
    val genres: List<String>,
    val sourceName: String
)

data class ExternalCatalogShelf(
    val descriptor: ExternalCatalogDescriptor,
    val items: List<ExternalCatalogItem>
)

/**
 * Fetches Stremio / Nuvio-compatible metadata catalog addons (manifest.json + /catalog/{type}/{id}.json)
 * such as Cinemeta (public TMDB/IMDb metadata posters & synopses). Playable streams are resolved
 * strictly against the user's own IPTV playlists.
 */
class StremioCatalogClient(private val httpClient: OkHttpClient) {

    companion object {
        const val CINEMETA_MANIFEST_URL = "https://v3-cinemeta.strem.io/manifest.json"
        const val CINEMETA_NAME = "Cinemeta Catalog"
    }

    suspend fun fetchManifestCatalogs(
        manifestUrl: String,
        fallbackName: String = "Catalog Addon"
    ): Result<Pair<String, List<ExternalCatalogDescriptor>>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = manifestUrl.trim()
            require(cleanUrl.startsWith("https://", ignoreCase = true) || cleanUrl.startsWith("http://", ignoreCase = true)) {
                "Manifest URL must start with http:// or https://"
            }
            val req = Request.Builder()
                .url(cleanUrl)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Catalog HTTP ${resp.code}")
                val raw = resp.body?.string() ?: error("Empty manifest response")
                val json = JSONObject(raw)
                val addonName = json.optString("name").ifBlank { fallbackName }
                val baseUrl = cleanUrl.removeSuffix("/manifest.json").trimEnd('/')
                val catalogsArray = json.optJSONArray("catalogs")
                val descriptors = mutableListOf<ExternalCatalogDescriptor>()
                if (catalogsArray != null) {
                    for (i in 0 until catalogsArray.length()) {
                        val obj = catalogsArray.optJSONObject(i) ?: continue
                        val type = obj.optString("type").lowercase()
                        val id = obj.optString("id")
                        val name = obj.optString("name").ifBlank { "$addonName ($type)" }
                        if ((type == "movie" || type == "series") && id.isNotBlank()) {
                            // Skip search-only catalogs that require a query parameter
                            val extra = obj.optJSONArray("extra")
                            var requiresSearch = false
                            if (extra != null) {
                                for (j in 0 until extra.length()) {
                                    val ex = extra.optJSONObject(j) ?: continue
                                    if (ex.optString("name") == "search" && ex.optBoolean("isRequired", false)) {
                                        requiresSearch = true
                                    }
                                }
                            }
                            if (!requiresSearch) {
                                descriptors.add(
                                    ExternalCatalogDescriptor(
                                        sourceName = addonName,
                                        baseUrl = baseUrl,
                                        type = type,
                                        id = id,
                                        name = name
                                    )
                                )
                            }
                        }
                    }
                }
                addonName to descriptors
            }
        }
    }

    suspend fun fetchCatalogItems(
        descriptor: ExternalCatalogDescriptor,
        limit: Int = 24
    ): Result<List<ExternalCatalogItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${descriptor.baseUrl}/catalog/${descriptor.type}/${descriptor.id}.json"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val raw = resp.body?.string() ?: return@use emptyList()
                val json = JSONObject(raw)
                val metas = json.optJSONArray("metas") ?: return@use emptyList()
                val out = ArrayList<ExternalCatalogItem>(minOf(metas.length(), limit))
                for (i in 0 until minOf(metas.length(), limit)) {
                    val m = metas.optJSONObject(i) ?: continue
                    val title = m.optString("name").trim()
                    if (title.isBlank()) continue
                    val genresArr = m.optJSONArray("genres")
                    val genres = mutableListOf<String>()
                    if (genresArr != null) {
                        for (g in 0 until minOf(genresArr.length(), 3)) {
                            val genre = genresArr.optString(g).trim()
                            if (genre.isNotBlank()) genres.add(genre)
                        }
                    }
                    val releaseInfo = m.optString("releaseInfo").ifBlank { m.optString("year") }
                    val year = StreamingServiceCatalog.extractYear(releaseInfo).ifBlank { releaseInfo.take(4) }
                    val rating = m.optString("imdbRating").toDoubleOrNull() ?: 0.0
                    out.add(
                        ExternalCatalogItem(
                            id = m.optString("id").ifBlank { "${descriptor.id}:$i" },
                            type = descriptor.type,
                            title = title,
                            posterUrl = m.optString("poster"),
                            backdropUrl = m.optString("background"),
                            description = m.optString("description"),
                            year = year,
                            rating = rating,
                            genres = genres,
                            sourceName = descriptor.sourceName
                        )
                    )
                }
                out
            }
        }
    }
}
