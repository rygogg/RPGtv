package com.example.data.parser

import android.util.JsonReader
import android.util.JsonToken
import com.example.data.local.ChannelEntity
import com.example.data.local.VodEpisodeEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.data.vod.StreamingServiceCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.InputStreamReader
import java.net.URLEncoder

data class XtreamStreamingSummary(
    val channelCount: Int,
    val epgUrl: String
)

data class XtreamMovieDetailUpdate(
    val plot: String,
    val backdropUrl: String,
    val year: String,
    val durationMinutes: Int,
    val rating: Double
)

data class XtreamSeriesDetailResult(
    val plot: String,
    val backdropUrl: String,
    val genre: String,
    val cast: String,
    val year: String,
    val rating: Double,
    val episodes: List<VodEpisodeEntity>
)

class XtreamClient(private val httpClient: OkHttpClient) {

    private fun normalizeBaseUrl(serverUrl: String): String {
        val rawServer = serverUrl.trim().trimEnd('/')
        return if (rawServer.startsWith("http://", ignoreCase = true) ||
            rawServer.startsWith("https://", ignoreCase = true)
        ) {
            rawServer
        } else {
            "http://$rawServer"
        }
    }

    private fun fetchCategoryMap(
        base: String,
        encodedUser: String,
        encodedPass: String,
        action: String,
        userAgent: String
    ): HashMap<String, String> {
        val categoryMap = HashMap<String, String>()
        val catUrl = "$base/player_api.php?username=$encodedUser&password=$encodedPass&action=$action"
        runCatching {
            val catReq = Request.Builder().url(catUrl).header("User-Agent", userAgent).build()
            httpClient.newCall(catReq).execute().use { resp ->
                val stream = resp.body?.byteStream()
                if (resp.isSuccessful && stream != null) {
                    JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                        reader.isLenient = true
                        if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                    var id = ""
                                    var catName = ""
                                    reader.beginObject()
                                    while (reader.hasNext()) {
                                        when (reader.nextName()) {
                                            "category_id" -> id = readLenientString(reader)
                                            "category_name" -> catName = readLenientString(reader)
                                            else -> reader.skipValue()
                                        }
                                    }
                                    reader.endObject()
                                    if (id.isNotBlank() && catName.isNotBlank()) {
                                        categoryMap[id] = catName
                                    }
                                } else {
                                    reader.skipValue()
                                }
                            }
                            reader.endArray()
                        }
                    }
                }
            }
        }
        return categoryMap
    }

    /**
     * Streams Xtream Codes live categories and live streams using Android's low-memory JsonReader
     * and flushes channels in batches of 500 directly to Room. Prevents OutOfMemoryError when
     * providers return 10,000-40,000+ live channels.
     */
    suspend fun fetchLiveStreamsStreaming(
        serverUrl: String,
        username: String,
        password: String,
        playlistId: Long,
        playlistName: String,
        userAgent: String,
        batchSize: Int = 500,
        onBatch: suspend (List<ChannelEntity>) -> Unit
    ): XtreamStreamingSummary = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(serverUrl)
        val u = URLEncoder.encode(username.trim(), "UTF-8")
        val p = URLEncoder.encode(password.trim(), "UTF-8")

        val categoryMap = fetchCategoryMap(base, u, p, "get_live_categories", userAgent)

        val streamsUrl = "$base/player_api.php?username=$u&password=$p&action=get_live_streams"
        val streamsReq = Request.Builder().url(streamsUrl).header("User-Agent", userAgent).build()
        val batch = ArrayList<ChannelEntity>(batchSize)
        var totalCount = 0

        httpClient.newCall(streamsReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Xtream server returned HTTP ${resp.code}")
            }
            val bodyStream = resp.body?.byteStream()
                ?: throw IllegalStateException("Empty response from Xtream Codes server.")

            JsonReader(InputStreamReader(bodyStream, Charsets.UTF_8)).use { reader ->
                reader.isLenient = true
                if (reader.peek() != JsonToken.BEGIN_ARRAY) {
                    throw IllegalStateException("Invalid Xtream credentials or server did not return a channel list.")
                }
                reader.beginArray()
                var index = 1
                while (reader.hasNext()) {
                    if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                        reader.skipValue()
                        continue
                    }
                    var streamId = ""
                    var name = ""
                    var catId = ""
                    var logo = ""
                    var epgId = ""
                    var num = index
                    var hasArchive = false
                    var archiveDays = 0

                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "stream_id" -> streamId = readLenientString(reader)
                            "name" -> name = readLenientString(reader)
                            "category_id" -> catId = readLenientString(reader)
                            "stream_icon" -> logo = readLenientString(reader)
                            "epg_channel_id" -> epgId = readLenientString(reader)
                            "num" -> num = readLenientInt(reader, index)
                            "tv_archive" -> hasArchive = readLenientInt(reader, 0) == 1
                            "tv_archive_duration" -> archiveDays = readLenientInt(reader, 0)
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()

                    if (streamId.isNotBlank()) {
                        val resolvedName = name.ifBlank { "Channel $index" }
                        val group = categoryMap[catId] ?: "Live TV"
                        val streamUrl = "$base/live/$u/$p/$streamId.m3u8"
                        batch.add(
                            ChannelEntity(
                                playlistId = playlistId,
                                playlistName = playlistName,
                                name = resolvedName,
                                streamUrl = streamUrl,
                                logoUrl = logo,
                                groupTitle = group,
                                tvgId = epgId,
                                tvgName = resolvedName,
                                channelNumber = num,
                                catchupType = if (hasArchive) "xtream" else "",
                                catchupDays = if (hasArchive) archiveDays.coerceAtLeast(3) else 0,
                                qualityTag = M3uParser.detectQualityTag(resolvedName)
                            )
                        )
                        totalCount++
                        index++

                        if (batch.size >= batchSize) {
                            onBatch(ArrayList(batch))
                            batch.clear()
                        }
                    }
                }
                reader.endArray()
            }
        }

        if (batch.isNotEmpty()) {
            onBatch(ArrayList(batch))
            batch.clear()
        }

        val epgUrl = "$base/xmltv.php?username=$u&password=$p"
        XtreamStreamingSummary(channelCount = totalCount, epgUrl = epgUrl)
    }

    /**
     * Streams Xtream Codes VOD Movies (get_vod_categories + get_vod_streams) in batches of 500
     * so 30,000+ movie libraries load smoothly without high RAM spikes.
     */
    suspend fun fetchVodMoviesStreaming(
        serverUrl: String,
        username: String,
        password: String,
        playlistId: Long,
        playlistName: String,
        userAgent: String,
        batchSize: Int = 500,
        onBatch: suspend (List<VodMovieEntity>) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(serverUrl)
        val u = URLEncoder.encode(username.trim(), "UTF-8")
        val p = URLEncoder.encode(password.trim(), "UTF-8")

        val categoryMap = fetchCategoryMap(base, u, p, "get_vod_categories", userAgent)
        val vodUrl = "$base/player_api.php?username=$u&password=$p&action=get_vod_streams"
        val req = Request.Builder().url(vodUrl).header("User-Agent", userAgent).build()
        val batch = ArrayList<VodMovieEntity>(batchSize)
        var totalCount = 0

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val bodyStream = resp.body?.byteStream() ?: return@use
                JsonReader(InputStreamReader(bodyStream, Charsets.UTF_8)).use { reader ->
                    reader.isLenient = true
                    if (reader.peek() != JsonToken.BEGIN_ARRAY) return@use
                    reader.beginArray()
                    while (reader.hasNext()) {
                        if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                            reader.skipValue()
                            continue
                        }
                        var streamId = ""
                        var name = ""
                        var catId = ""
                        var poster = ""
                        var rating = 0.0
                        var rating5 = 0.0
                        var addedSec = 0L
                        var ext = "mp4"
                        var yearField = ""

                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "stream_id" -> streamId = readLenientString(reader)
                                "name" -> name = readLenientString(reader)
                                "category_id" -> catId = readLenientString(reader)
                                "stream_icon" -> poster = readLenientString(reader)
                                "rating" -> rating = readLenientDouble(reader)
                                "rating_5based" -> rating5 = readLenientDouble(reader)
                                "added" -> addedSec = readLenientLong(reader)
                                "container_extension" -> ext = readLenientString(reader).ifBlank { "mp4" }
                                "year" -> yearField = readLenientString(reader)
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()

                        if (streamId.isNotBlank() && name.isNotBlank()) {
                            val cleanTitle = StreamingServiceCatalog.cleanVodTitle(name)
                            val catName = categoryMap[catId] ?: "Movies"
                            val finalRating = when {
                                rating > 0.0 -> rating.coerceIn(0.0, 10.0)
                                rating5 > 0.0 -> (rating5 * 2.0).coerceIn(0.0, 10.0)
                                else -> 0.0
                            }
                            val resolvedYear = yearField.takeIf { it.length == 4 }
                                ?: StreamingServiceCatalog.extractYear(name)
                            val cleanExt = ext.trim().trimStart('.').ifBlank { "mp4" }
                            val streamUrl = "$base/movie/$u/$p/$streamId.$cleanExt"

                            batch.add(
                                VodMovieEntity(
                                    playlistId = playlistId,
                                    playlistName = playlistName,
                                    externalId = streamId,
                                    title = cleanTitle,
                                    categoryName = catName,
                                    streamUrl = streamUrl,
                                    posterUrl = poster,
                                    year = resolvedYear,
                                    rating = finalRating,
                                    qualityTag = M3uParser.detectQualityTag("$catName $name"),
                                    containerExtension = cleanExt,
                                    streamingServiceTag = StreamingServiceCatalog.detectServiceTag(catName, name),
                                    addedAtMs = if (addedSec > 0L) addedSec * 1000L else System.currentTimeMillis()
                                )
                            )
                            totalCount++

                            if (batch.size >= batchSize) {
                                onBatch(ArrayList(batch))
                                batch.clear()
                            }
                        }
                    }
                    reader.endArray()
                }
            }
        }

        if (batch.isNotEmpty()) {
            onBatch(ArrayList(batch))
            batch.clear()
        }
        totalCount
    }

    /**
     * Streams Xtream Codes VOD Series (get_series_categories + get_series) in batches of 500.
     */
    suspend fun fetchVodSeriesStreaming(
        serverUrl: String,
        username: String,
        password: String,
        playlistId: Long,
        playlistName: String,
        userAgent: String,
        batchSize: Int = 500,
        onBatch: suspend (List<VodSeriesEntity>) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(serverUrl)
        val u = URLEncoder.encode(username.trim(), "UTF-8")
        val p = URLEncoder.encode(password.trim(), "UTF-8")

        val categoryMap = fetchCategoryMap(base, u, p, "get_series_categories", userAgent)
        val seriesUrl = "$base/player_api.php?username=$u&password=$p&action=get_series"
        val req = Request.Builder().url(seriesUrl).header("User-Agent", userAgent).build()
        val batch = ArrayList<VodSeriesEntity>(batchSize)
        var totalCount = 0

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val bodyStream = resp.body?.byteStream() ?: return@use
                JsonReader(InputStreamReader(bodyStream, Charsets.UTF_8)).use { reader ->
                    reader.isLenient = true
                    if (reader.peek() != JsonToken.BEGIN_ARRAY) return@use
                    reader.beginArray()
                    while (reader.hasNext()) {
                        if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                            reader.skipValue()
                            continue
                        }
                        var seriesId = ""
                        var name = ""
                        var catId = ""
                        var cover = ""
                        var backdrop = ""
                        var plot = ""
                        var cast = ""
                        var genre = ""
                        var releaseDate = ""
                        var rating = 0.0
                        var rating5 = 0.0
                        var lastModifiedSec = 0L

                        reader.beginObject()
                        while (reader.hasNext()) {
                            when (reader.nextName()) {
                                "series_id" -> seriesId = readLenientString(reader)
                                "name" -> name = readLenientString(reader)
                                "category_id" -> catId = readLenientString(reader)
                                "cover" -> cover = readLenientString(reader)
                                "backdrop_path" -> backdrop = readFirstBackdrop(reader)
                                "plot" -> plot = readLenientString(reader)
                                "cast" -> cast = readLenientString(reader)
                                "genre" -> genre = readLenientString(reader)
                                "releaseDate", "release_date" -> releaseDate = readLenientString(reader)
                                "rating" -> rating = readLenientDouble(reader)
                                "rating_5based" -> rating5 = readLenientDouble(reader)
                                "last_modified" -> lastModifiedSec = readLenientLong(reader)
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()

                        if (seriesId.isNotBlank() && name.isNotBlank()) {
                            val cleanTitle = StreamingServiceCatalog.cleanVodTitle(name)
                            val catName = categoryMap[catId] ?: "Series"
                            val finalRating = when {
                                rating > 0.0 -> rating.coerceIn(0.0, 10.0)
                                rating5 > 0.0 -> (rating5 * 2.0).coerceIn(0.0, 10.0)
                                else -> 0.0
                            }
                            val resolvedYear = StreamingServiceCatalog.extractYear(releaseDate)
                                .ifBlank { StreamingServiceCatalog.extractYear(name) }

                            batch.add(
                                VodSeriesEntity(
                                    playlistId = playlistId,
                                    playlistName = playlistName,
                                    externalId = seriesId,
                                    title = cleanTitle,
                                    categoryName = catName,
                                    posterUrl = cover,
                                    backdropUrl = backdrop,
                                    plot = plot,
                                    year = resolvedYear,
                                    rating = finalRating,
                                    genre = genre,
                                    cast = cast,
                                    streamingServiceTag = StreamingServiceCatalog.detectServiceTag(catName, name),
                                    addedAtMs = if (lastModifiedSec > 0L) lastModifiedSec * 1000L else System.currentTimeMillis()
                                )
                            )
                            totalCount++

                            if (batch.size >= batchSize) {
                                onBatch(ArrayList(batch))
                                batch.clear()
                            }
                        }
                    }
                    reader.endArray()
                }
            }
        }

        if (batch.isNotEmpty()) {
            onBatch(ArrayList(batch))
            batch.clear()
        }
        totalCount
    }

    /**
     * Fetches rich Movie metadata (plot, backdrop, duration, year) on-demand via get_vod_info.
     */
    suspend fun fetchVodMovieDetail(
        serverUrl: String,
        username: String,
        password: String,
        vodId: String,
        userAgent: String
    ): XtreamMovieDetailUpdate? = withContext(Dispatchers.IO) {
        if (vodId.isBlank()) return@withContext null
        runCatching {
            val base = normalizeBaseUrl(serverUrl)
            val u = URLEncoder.encode(username.trim(), "UTF-8")
            val p = URLEncoder.encode(password.trim(), "UTF-8")
            val url = "$base/player_api.php?username=$u&password=$p&action=get_vod_info&vod_id=$vodId"
            val req = Request.Builder().url(url).header("User-Agent", userAgent).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string() ?: return@use null
                val root = JSONObject(raw)
                val info = root.optJSONObject("info") ?: return@use null
                val plot = info.optString("plot").ifBlank { info.optString("description") }
                val backdropArr = info.optJSONArray("backdrop_path")
                val backdrop = when {
                    backdropArr != null && backdropArr.length() > 0 -> backdropArr.optString(0)
                    else -> info.optString("backdrop_path").takeIf { it.startsWith("http") }.orEmpty()
                }
                val releaseDate = info.optString("releasedate").ifBlank { info.optString("release_date") }
                val year = StreamingServiceCatalog.extractYear(releaseDate)
                val durationSecs = info.optInt("duration_secs", 0)
                val durationMin = if (durationSecs > 0) durationSecs / 60 else parseDurationMinutes(info.optString("duration"))
                val rating = info.optString("rating").toDoubleOrNull() ?: 0.0
                XtreamMovieDetailUpdate(
                    plot = plot,
                    backdropUrl = backdrop,
                    year = year,
                    durationMinutes = durationMin,
                    rating = rating.coerceIn(0.0, 10.0)
                )
            }
        }.getOrNull()
    }

    /**
     * Fetches all Seasons & Episodes for an Xtream Series on-demand via get_series_info.
     */
    suspend fun fetchSeriesDetailAndEpisodes(
        serverUrl: String,
        username: String,
        password: String,
        seriesRowId: Long,
        playlistId: Long,
        externalSeriesId: String,
        userAgent: String
    ): XtreamSeriesDetailResult? = withContext(Dispatchers.IO) {
        if (externalSeriesId.isBlank()) return@withContext null
        runCatching {
            val base = normalizeBaseUrl(serverUrl)
            val u = URLEncoder.encode(username.trim(), "UTF-8")
            val p = URLEncoder.encode(password.trim(), "UTF-8")
            val url = "$base/player_api.php?username=$u&password=$p&action=get_series_info&series_id=$externalSeriesId"
            val req = Request.Builder().url(url).header("User-Agent", userAgent).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string() ?: return@use null
                val root = JSONObject(raw)
                val info = root.optJSONObject("info")
                val plot = info?.optString("plot").orEmpty()
                val genre = info?.optString("genre").orEmpty()
                val cast = info?.optString("cast").orEmpty()
                val releaseDate = info?.optString("releaseDate").orEmpty()
                val year = StreamingServiceCatalog.extractYear(releaseDate)
                val rating = info?.optString("rating")?.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: 0.0
                val backdropArr = info?.optJSONArray("backdrop_path")
                val backdrop = when {
                    backdropArr != null && backdropArr.length() > 0 -> backdropArr.optString(0)
                    else -> info?.optString("backdrop_path")?.takeIf { it.startsWith("http") }.orEmpty()
                }

                val episodes = mutableListOf<VodEpisodeEntity>()
                val episodesObj = root.optJSONObject("episodes")
                if (episodesObj != null) {
                    val seasonKeys = episodesObj.keys()
                    while (seasonKeys.hasNext()) {
                        val seasonKey = seasonKeys.next()
                        val seasonNum = seasonKey.toIntOrNull() ?: 1
                        val epArray = episodesObj.optJSONArray(seasonKey) ?: continue
                        for (i in 0 until epArray.length()) {
                            val ep = epArray.optJSONObject(i) ?: continue
                            val epId = ep.optString("id")
                            if (epId.isBlank()) continue
                            val epNum = ep.optString("episode_num").toIntOrNull() ?: (i + 1)
                            val epTitle = ep.optString("title").ifBlank { "Episode $epNum" }
                            val ext = ep.optString("container_extension").trim().trimStart('.').ifBlank { "mp4" }
                            val epInfo = ep.optJSONObject("info")
                            val still = epInfo?.optString("movie_image").orEmpty()
                            val epPlot = epInfo?.optString("plot").orEmpty()
                            val durText = epInfo?.optString("duration").orEmpty()
                            val streamUrl = "$base/series/$u/$p/$epId.$ext"

                            episodes.add(
                                VodEpisodeEntity(
                                    seriesId = seriesRowId,
                                    playlistId = playlistId,
                                    externalId = epId,
                                    seasonNumber = seasonNum,
                                    episodeNumber = epNum,
                                    title = epTitle,
                                    streamUrl = streamUrl,
                                    stillUrl = still,
                                    plot = epPlot,
                                    durationText = durText,
                                    containerExtension = ext
                                )
                            )
                        }
                    }
                }
                episodes.sortWith(compareBy<VodEpisodeEntity> { it.seasonNumber }.thenBy { it.episodeNumber })

                XtreamSeriesDetailResult(
                    plot = plot,
                    backdropUrl = backdrop,
                    genre = genre,
                    cast = cast,
                    year = year,
                    rating = rating,
                    episodes = episodes
                )
            }
        }.getOrNull()
    }

    private fun parseDurationMinutes(raw: String): Int {
        val parts = raw.trim().split(":")
        return when (parts.size) {
            3 -> (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0)
            2 -> parts[0].toIntOrNull() ?: 0
            else -> raw.filter { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    private fun readFirstBackdrop(reader: JsonReader): String {
        return when (reader.peek()) {
            JsonToken.BEGIN_ARRAY -> {
                var first = ""
                reader.beginArray()
                while (reader.hasNext()) {
                    val value = readLenientString(reader)
                    if (first.isBlank() && value.startsWith("http", ignoreCase = true)) {
                        first = value
                    }
                }
                reader.endArray()
                first
            }
            else -> readLenientString(reader)
        }
    }

    private fun readLenientString(reader: JsonReader): String {
        return when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                ""
            }
            JsonToken.STRING -> reader.nextString()
            JsonToken.NUMBER -> reader.nextString()
            JsonToken.BOOLEAN -> reader.nextBoolean().toString()
            else -> {
                reader.skipValue()
                ""
            }
        }
    }

    private fun readLenientInt(reader: JsonReader, fallback: Int): Int {
        return when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                fallback
            }
            JsonToken.NUMBER -> runCatching { reader.nextInt() }.getOrElse { fallback }
            JsonToken.STRING -> reader.nextString().trim().toIntOrNull() ?: fallback
            else -> {
                reader.skipValue()
                fallback
            }
        }
    }

    private fun readLenientDouble(reader: JsonReader): Double {
        return when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                0.0
            }
            JsonToken.NUMBER -> runCatching { reader.nextDouble() }.getOrElse { 0.0 }
            JsonToken.STRING -> reader.nextString().trim().toDoubleOrNull() ?: 0.0
            else -> {
                reader.skipValue()
                0.0
            }
        }
    }

    private fun readLenientLong(reader: JsonReader): Long {
        return when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                0L
            }
            JsonToken.NUMBER -> runCatching { reader.nextLong() }.getOrElse { 0L }
            JsonToken.STRING -> reader.nextString().trim().toLongOrNull() ?: 0L
            else -> {
                reader.skipValue()
                0L
            }
        }
    }
}
