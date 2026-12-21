package com.example.data.parser

import com.example.data.local.ChannelEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class ParsedM3uResult(
    val detectedEpgUrl: String,
    val channels: List<ChannelEntity>
)

object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(
        content: String,
        playlistId: Long,
        playlistName: String
    ): ParsedM3uResult {
        val lines = content.lineSequence().map { it.trim() }.toList()
        var detectedEpgUrl = ""
        val channels = mutableListOf<ChannelEntity>()

        var currentAttrs: Map<String, String> = emptyMap()
        var currentDisplayName = ""
        var currentGroupOverride = ""
        var index = 1

        for (line in lines) {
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

                    channels.add(
                        ChannelEntity(
                            playlistId = playlistId,
                            playlistName = playlistName,
                            name = name,
                            streamUrl = line,
                            logoUrl = currentAttrs["tvg-logo"] ?: "",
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
                    index++
                    currentAttrs = emptyMap()
                    currentDisplayName = ""
                    currentGroupOverride = ""
                }
            }
        }

        return ParsedM3uResult(
            detectedEpgUrl = detectedEpgUrl,
            channels = channels
        )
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
                // Convert http://host/live/user/pass/id.ts -> http://host/timeshift/user/pass/{durationMin}/{yyyy-MM-dd:HH-mm}/{id}.ts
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
