package com.example.data.parser

import com.example.data.local.ChannelEntity
import com.example.data.local.VodEpisodeEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.data.vod.StreamingServiceCatalog
import java.io.BufferedReader
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ParsedM3uResult(
    val detectedEpgUrl: String,
    val channels: List<ChannelEntity>
)

data class ParsedM3uEpisode(
    val seriesKey: String,
    val seriesTitle: String,
    val categoryName: String,
    val posterUrl: String,
    val streamingServiceTag: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val episodeTitle: String,
    val streamUrl: String
)

data class StreamingM3uSummary(
    val detectedEpgUrl: String,
    val channelCount: Int,
    val movieCount: Int = 0,
    val seriesCount: Int = 0
)

object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val seasonEpisodeRegex = Regex("""(?i)\bS(\d{1,2})\s*[.\-_ ]?\s*E(\d{1,3})\b""")
    private val altSeasonEpisodeRegex = Regex("""(?i)\b(\d{1,2})x(\d{1,3})\b""")

    private enum class EntryKind { LIVE, MOVIE, SERIES }

    /**
     * Memory-safe streaming M3U parser that separates Live TV channels, VOD Movies, and
     * VOD Series episodes on the fly so M3U Plus playlists automatically populate Live TV,
     * Movies, and Series without causing OutOfMemoryError on Android TV devices.
     */
    suspend fun parseStreaming(
        reader: BufferedReader,
        playlistId: Long,
        playlistName: String,
        batchSize: Int = 500,
        onChannelBatch: suspend (List<ChannelEntity>) -> Unit,
        onMovieBatch: suspend (List<VodMovieEntity>) -> Unit = {},
        onSeriesCompleted: suspend (VodSeriesEntity, List<VodEpisodeEntity>) -> Unit = { _, _ -> }
    ): StreamingM3uSummary {
        var detectedEpgUrl = ""
        val channelBatch = ArrayList<ChannelEntity>(batchSize)
        val movieBatch = ArrayList<VodMovieEntity>(batchSize)
        val seriesEpisodesMap = LinkedHashMap<String, MutableList<ParsedM3uEpisode>>()

        var channelCount = 0
        var movieCount = 0

        var currentAttrs: Map<String, String> = emptyMap()
        var currentDisplayName = ""
        var currentGroupOverride = ""
        var index = 1

        while (true) {
            val rawLine = reader.readLine() ?: break
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> {
                    val attrs = parseAttributes(line)
                    detectedEpgUrl = attrs["url-tvg"]
                        ?: attrs["x-tvg-url"]
                        ?: attrs["tvg-url"]
                        ?: ""
                }
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    currentAttrs = parseAttributes(line)
                    val commaIndex = line.lastIndexOf(',')
                    currentDisplayName = if (commaIndex >= 0 && commaIndex < line.length - 1) {
                        line.substring(commaIndex + 1).trim()
                    } else {
                        currentAttrs["tvg-name"] ?: "Channel $index"
                    }
                    currentGroupOverride = ""
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    currentGroupOverride = line.substringAfter(":").trim()
                }
                !line.startsWith("#") && (
                    line.startsWith("http://", ignoreCase = true) ||
                        line.startsWith("https://", ignoreCase = true) ||
                        line.startsWith("rtmp://", ignoreCase = true) ||
                        line.startsWith("rtsp://", ignoreCase = true)
                    ) -> {
                    val name = currentDisplayName.ifBlank {
                        currentAttrs["tvg-name"]?.ifBlank { "Channel $index" } ?: "Channel $index"
                    }
                    val group = currentGroupOverride.ifBlank {
                        currentAttrs["group-title"]?.ifBlank { "General" } ?: "General"
                    }
                    val logo = currentAttrs["tvg-logo"] ?: ""
                    val kind = classifyM3uEntry(name = name, group = group, url = line)

                    when (kind) {
                        EntryKind.SERIES -> {
                            val parsed = parseSeriesEpisode(
                                rawName = name,
                                group = group,
                                logo = logo,
                                url = line
                            )
                            val bucket = seriesEpisodesMap.getOrPut(parsed.seriesKey) { ArrayList(4) }
                            bucket.add(parsed)
                        }
                        EntryKind.MOVIE -> {
                            val cleanTitle = StreamingServiceCatalog.cleanVodTitle(name)
                            movieBatch.add(
                                VodMovieEntity(
                                    playlistId = playlistId,
                                    playlistName = playlistName,
                                    externalId = "m3u_${line.hashCode()}",
                                    title = cleanTitle,
                                    categoryName = group,
                                    streamUrl = line,
                                    posterUrl = logo,
                                    year = StreamingServiceCatalog.extractYear(name),
                                    qualityTag = detectQualityTag("$group $name"),
                                    containerExtension = detectFileExtension(line),
                                    streamingServiceTag = StreamingServiceCatalog.detectServiceTag(group, name),
                                    addedAtMs = System.currentTimeMillis() - movieCount
                                )
                            )
                            movieCount++
                            if (movieBatch.size >= batchSize) {
                                onMovieBatch(ArrayList(movieBatch))
                                movieBatch.clear()
                            }
                        }
                        EntryKind.LIVE -> {
                            val chNo = currentAttrs["tvg-chno"]?.toIntOrNull()
                                ?: currentAttrs["channel-number"]?.toIntOrNull()
                                ?: index
                            val catchupDays = currentAttrs["catchup-days"]?.toIntOrNull()
                                ?: currentAttrs["tvg-rec"]?.toIntOrNull()
                                ?: currentAttrs["timeshift"]?.toIntOrNull()
                                ?: 0
                            val catchupType = currentAttrs["catchup"]?.lowercase(Locale.US)
                                ?: if (catchupDays > 0) "default" else ""
                            val catchupSource = currentAttrs["catchup-source"] ?: ""

                            channelBatch.add(
                                ChannelEntity(
                                    playlistId = playlistId,
                                    playlistName = playlistName,
                                    name = name,
                                    streamUrl = line,
                                    logoUrl = logo,
                                    groupTitle = group,
                                    tvgId = currentAttrs["tvg-id"] ?: "",
                                    tvgName = currentAttrs["tvg-name"] ?: name,
                                    channelNumber = chNo,
                                    catchupType = catchupType,
                                    catchupDays = catchupDays,
                                    catchupSource = catchupSource,
                                    qualityTag = detectQualityTag(name)
                                )
                            )
                            channelCount++
                            if (channelBatch.size >= batchSize) {
                                onChannelBatch(ArrayList(channelBatch))
                                channelBatch.clear()
                            }
                        }
                    }

                    index++
                    currentAttrs = emptyMap()
                    currentDisplayName = ""
                    currentGroupOverride = ""
                }
            }
        }

        if (channelBatch.isNotEmpty()) {
            onChannelBatch(ArrayList(channelBatch))
            channelBatch.clear()
        }
        if (movieBatch.isNotEmpty()) {
            onMovieBatch(ArrayList(movieBatch))
            movieBatch.clear()
        }

        var seriesCount = 0
        if (seriesEpisodesMap.isNotEmpty()) {
            for ((seriesKey, epList) in seriesEpisodesMap) {
                val first = epList.firstOrNull() ?: continue
                val seriesEntity = VodSeriesEntity(
                    playlistId = playlistId,
                    playlistName = playlistName,
                    externalId = "m3u_$seriesKey",
                    title = first.seriesTitle,
                    categoryName = first.categoryName,
                    posterUrl = epList.firstOrNull { it.posterUrl.isNotBlank() }?.posterUrl.orEmpty(),
                    year = StreamingServiceCatalog.extractYear(first.seriesTitle),
                    streamingServiceTag = first.streamingServiceTag,
                    addedAtMs = System.currentTimeMillis() - seriesCount,
                    episodeCount = epList.size
                )
                val episodeEntities = epList
                    .sortedWith(compareBy<ParsedM3uEpisode> { it.seasonNumber }.thenBy { it.episodeNumber })
                    .map { ep ->
                        VodEpisodeEntity(
                            seriesId = 0L,
                            playlistId = playlistId,
                            externalId = "m3u_ep_${ep.streamUrl.hashCode()}",
                            seasonNumber = ep.seasonNumber,
                            episodeNumber = ep.episodeNumber,
                            title = ep.episodeTitle,
                            streamUrl = ep.streamUrl,
                            stillUrl = ep.posterUrl,
                            containerExtension = detectFileExtension(ep.streamUrl)
                        )
                    }
                onSeriesCompleted(seriesEntity, episodeEntities)
                seriesCount++
            }
        }

        return StreamingM3uSummary(
            detectedEpgUrl = detectedEpgUrl,
            channelCount = channelCount,
            movieCount = movieCount,
            seriesCount = seriesCount
        )
    }

    suspend fun parseStringStreaming(
        content: String,
        playlistId: Long,
        playlistName: String,
        batchSize: Int = 500,
        onChannelBatch: suspend (List<ChannelEntity>) -> Unit,
        onMovieBatch: suspend (List<VodMovieEntity>) -> Unit = {},
        onSeriesCompleted: suspend (VodSeriesEntity, List<VodEpisodeEntity>) -> Unit = { _, _ -> }
    ): StreamingM3uSummary {
        return BufferedReader(StringReader(content)).use { reader ->
            parseStreaming(
                reader = reader,
                playlistId = playlistId,
                playlistName = playlistName,
                batchSize = batchSize,
                onChannelBatch = onChannelBatch,
                onMovieBatch = onMovieBatch,
                onSeriesCompleted = onSeriesCompleted
            )
        }
    }

    private fun classifyM3uEntry(name: String, group: String, url: String): EntryKind {
        val urlLower = url.lowercase(Locale.US)
        val groupLower = group.lowercase(Locale.US)
        val nameLower = name.lowercase(Locale.US)

        // 1. Explicit Xtream-style path markers inside M3U Plus files
        if (urlLower.contains("/series/")) return EntryKind.SERIES
        if (urlLower.contains("/movie/")) return EntryKind.MOVIE
        if (urlLower.contains("/live/")) return EntryKind.LIVE

        // 2. 24/7 channels are always Live TV even if named after movies/shows
        if (groupLower.contains("24/7") || nameLower.contains("24/7")) return EntryKind.LIVE

        // 3. Video file extension check (.mp4, .mkv, .avi, .mov, .m4v)
        val cleanUrlPath = urlLower.substringBefore("?")
        val isVodFileExt = cleanUrlPath.endsWith(".mp4") ||
            cleanUrlPath.endsWith(".mkv") ||
            cleanUrlPath.endsWith(".avi") ||
            cleanUrlPath.endsWith(".mov") ||
            cleanUrlPath.endsWith(".m4v")

        val hasSeasonEpisode = seasonEpisodeRegex.containsMatchIn(name) || altSeasonEpisodeRegex.containsMatchIn(name)

        if (hasSeasonEpisode && (isVodFileExt || groupLower.contains("series") || groupLower.contains("show") || groupLower.contains("vod"))) {
            return EntryKind.SERIES
        }
        if (isVodFileExt) {
            return if (hasSeasonEpisode || groupLower.contains("series") || groupLower.contains("tv show")) {
                EntryKind.SERIES
            } else {
                EntryKind.MOVIE
            }
        }

        return EntryKind.LIVE
    }

    private fun parseSeriesEpisode(
        rawName: String,
        group: String,
        logo: String,
        url: String
    ): ParsedM3uEpisode {
        val cleaned = StreamingServiceCatalog.cleanVodTitle(rawName)
        val match = seasonEpisodeRegex.find(cleaned) ?: altSeasonEpisodeRegex.find(cleaned)
        val seasonNum = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
        val episodeNum = match?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 1

        val showTitle = if (match != null) {
            cleaned.substring(0, match.range.first)
                .trim()
                .trimEnd('-', ':', '|', '.')
                .trim()
                .ifBlank { cleaned }
        } else {
            cleaned
        }

        val afterMatch = if (match != null && match.range.last + 1 < cleaned.length) {
            cleaned.substring(match.range.last + 1).trim().trimStart('-', ':', '|').trim()
        } else {
            ""
        }
        val epTitle = afterMatch.ifBlank { "S${seasonNum.toString().padStart(2, '0')}E${episodeNum.toString().padStart(2, '0')} • $showTitle" }
        val key = "${group.lowercase(Locale.US)}|${showTitle.lowercase(Locale.US)}"

        return ParsedM3uEpisode(
            seriesKey = key,
            seriesTitle = showTitle,
            categoryName = group,
            posterUrl = logo,
            streamingServiceTag = StreamingServiceCatalog.detectServiceTag(group, showTitle),
            seasonNumber = seasonNum,
            episodeNumber = episodeNum,
            episodeTitle = epTitle,
            streamUrl = url
        )
    }

    private fun detectFileExtension(url: String): String {
        val clean = url.substringBefore("?").substringAfterLast('/')
        val dot = clean.lastIndexOf('.')
        return if (dot in 1 until clean.length - 1) {
            clean.substring(dot + 1).lowercase(Locale.US).take(5)
        } else {
            "mp4"
        }
    }

    private fun parseAttributes(line: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        attrRegex.findAll(line).forEach { match ->
            map[match.groupValues[1].lowercase(Locale.US)] = match.groupValues[2]
        }
        return map
    }

    fun detectQualityTag(channelName: String): String {
        val upper = channelName.uppercase(Locale.US)
        return when {
            upper.contains("4K") || upper.contains("UHD") || upper.contains("2160") -> "4K"
            upper.contains("FHD") || upper.contains("1080") || upper.contains("60FPS") || upper.contains("RAW") -> "FHD"
            upper.contains("HD") || upper.contains("720") -> "HD"
            upper.contains("SD") -> "SD"
            else -> "HD"
        }
    }

    /**
     * Builds a real catch-up / timeshift playback URL when playing a past program on a catch-up
     * enabled channel (supports Flussonic, Shift, Append, Xtream archive, and template variables).
     */
    fun buildCatchupUrl(
        channel: ChannelEntity,
        programStartMs: Long,
        programEndMs: Long
    ): String {
        val startSec = programStartMs / 1000L
        val endSec = programEndMs / 1000L
        val durationSec = ((programEndMs - programStartMs) / 1000L).coerceAtLeast(60L)
        val durationMin = (durationSec / 60L).coerceAtLeast(1L)

        fun expandPlaceholders(template: String): String {
            val utcDate = Date(programStartMs)
            fun fmt(pattern: String): String = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(utcDate)

            return template
                .replace("\${start}", startSec.toString())
                .replace("{utc}", startSec.toString())
                .replace("\${end}", endSec.toString())
                .replace("{utcend}", endSec.toString())
                .replace("\${duration}", durationSec.toString())
                .replace("{duration}", durationSec.toString())
                .replace("\${timestamp}", startSec.toString())
                .replace("\${(b)yyyy}", fmt("yyyy"))
                .replace("\${(b)MM}", fmt("MM"))
                .replace("\${(b)dd}", fmt("dd"))
                .replace("\${(b)HH}", fmt("HH"))
                .replace("\${(b)mm}", fmt("mm"))
                .replace("\${(b)ss}", fmt("ss"))
        }

        if (channel.catchupSource.isNotBlank()) {
            val expanded = expandPlaceholders(channel.catchupSource)
            return when (channel.catchupType) {
                "append" -> "${channel.streamUrl}$expanded"
                else -> expanded
            }
        }

        return when (channel.catchupType) {
            "flussonic", "fs" -> {
                val base = channel.streamUrl.substringBefore("?")
                when {
                    base.endsWith(".m3u8") -> base.replace("index.m3u8", "timeshift_abs-$startSec.m3u8")
                        .let { if (it == base) "$base?utc=$startSec&lutc=${System.currentTimeMillis() / 1000L}" else it }
                    else -> "$base?utc=$startSec&lutc=${System.currentTimeMillis() / 1000L}"
                }
            }
            "shift" -> {
                val sep = if (channel.streamUrl.contains("?")) "&" else "?"
                "${channel.streamUrl}${sep}utc=$startSec&lutc=${System.currentTimeMillis() / 1000L}"
            }
            "xtream" -> {
                val fmtStart = SimpleDateFormat("yyyy-MM-dd:HH-mm", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.format(Date(programStartMs))
                val regex = Regex("""^(https?://[^/]+)(?:/live)?/([^/]+)/([^/]+)/([^/?]+)$""")
                val match = regex.find(channel.streamUrl)
                if (match != null) {
                    val (host, user, pass, streamFile) = match.destructured
                    "$host/timeshift/$user/$pass/$durationMin/$fmtStart/$streamFile"
                } else {
                    channel.streamUrl
                }
            }
            else -> channel.streamUrl
        }
    }
}
