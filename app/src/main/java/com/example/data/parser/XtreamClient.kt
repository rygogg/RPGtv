package com.example.data.parser

import com.example.data.local.ChannelEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder

data class XtreamFetchResult(
    val channels: List<ChannelEntity>,
    val epgUrl: String
)

class XtreamClient(private val httpClient: OkHttpClient) {
    suspend fun fetchLiveStreams(
        serverUrl: String,
        username: String,
        password: String,
        playlistId: Long,
        playlistName: String,
        userAgent: String
    ): XtreamFetchResult = withContext(Dispatchers.IO) {
        val base = serverUrl.trim().trimEnd('/')
        val u = URLEncoder.encode(username.trim(), "UTF-8")
        val p = URLEncoder.encode(password.trim(), "UTF-8")

        // 1. Fetch categories
        val categoryMap = mutableMapOf<String, String>()
        val catUrl = "$base/player_api.php?username=$u&password=$p&action=get_live_categories"
        executeGet(catUrl, userAgent)?.let { body ->
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("category_id")
                val name = obj.optString("category_name")
                if (id.isNotBlank() && name.isNotBlank()) {
                    categoryMap[id] = name
                }
            }
        }

        // 2. Fetch live streams
        val streamsUrl = "$base/player_api.php?username=$u&password=$p&action=get_live_streams"
        val streamsBody = executeGet(streamsUrl, userAgent)
            ?: throw IllegalStateException("Could not connect to Xtream Codes server.")

        val arr = JSONArray(streamsBody)
        val channels = mutableListOf<ChannelEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val streamId = obj.optString("stream_id")
            if (streamId.isBlank()) continue
            val name = obj.optString("name", "Channel ${i + 1}")
            val catId = obj.optString("category_id")
            val group = categoryMap[catId] ?: "Live TV"
            val logo = obj.optString("stream_icon", "")
            val epgId = obj.optString("epg_channel_id", "")
            val num = obj.optInt("num", i + 1)
            val hasArchive = obj.optInt("tv_archive", 0) == 1
            val archiveDays = obj.optInt("tv_archive_duration", 0)

            val streamUrl = "$base/live/$u/$p/$streamId.m3u8"
            channels.add(
                ChannelEntity(
                    playlistId = playlistId,
                    playlistName = playlistName,
                    name = name,
                    streamUrl = streamUrl,
                    logoUrl = logo,
                    groupTitle = group,
                    tvgId = epgId,
                    tvgName = name,
                    channelNumber = num,
                    catchupType = if (hasArchive) "xtream" else "",
                    catchupDays = if (hasArchive) archiveDays.coerceAtLeast(3) else 0,
                    qualityTag = M3uParser.detectQualityTag(name)
                )
            )
        }

        val epgUrl = "$base/xmltv.php?username=$u&password=$p"
        XtreamFetchResult(channels = channels, epgUrl = epgUrl)
    }

    private fun executeGet(url: String, userAgent: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }
}
