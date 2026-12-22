package com.example.data.parser

import android.util.JsonReader
import android.util.JsonToken
import com.example.data.local.ChannelEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.InputStreamReader
import java.net.URLEncoder

data class XtreamStreamingSummary(
    val channelCount: Int,
    val epgUrl: String
)

class XtreamClient(private val httpClient: OkHttpClient) {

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
        val rawServer = serverUrl.trim().trimEnd('/')
        val base = if (rawServer.startsWith("http://", ignoreCase = true) ||
            rawServer.startsWith("https://", ignoreCase = true)
        ) {
            rawServer
        } else {
            "http://$rawServer"
        }

        val u = URLEncoder.encode(username.trim(), "UTF-8")
        val p = URLEncoder.encode(password.trim(), "UTF-8")

        // 1. Stream-parse categories
        val categoryMap = HashMap<String, String>()
        val catUrl = "$base/player_api.php?username=$u&password=$p&action=get_live_categories"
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

        // 2. Stream-parse live streams in batches without loading full JSON into RAM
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
}
