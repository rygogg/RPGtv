package com.example.data.parser

import com.example.data.local.EpgProgramEntity
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.GZIPInputStream

object XmltvParser {
    private val xmltvFormats = listOf(
        "yyyyMMddHHmmss Z",
        "yyyyMMddHHmmssZ",
        "yyyyMMddHHmmss"
    )

    fun parse(
        rawStream: InputStream,
        windowStartMs: Long,
        windowEndMs: Long,
        maxPrograms: Int = 15000
    ): List<EpgProgramEntity> {
        val buffered = BufferedInputStream(rawStream)
        buffered.mark(2)
        val b1 = buffered.read()
        val b2 = buffered.read()
        buffered.reset()

        val inputStream: InputStream = if (b1 == 0x1f && b2 == 0x8b) {
            GZIPInputStream(buffered)
        } else {
            buffered
        }

        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(inputStream, null)

        val channelNames = mutableMapOf<String, String>()
        val programs = mutableListOf<EpgProgramEntity>()

        var eventType = parser.eventType
        var inChannel = false
        var currentChannelId = ""
        var inProgramme = false
        var progChannel = ""
        var progStart = 0L
        var progEnd = 0L
        var progTitle = ""
        var progDesc = ""
        var progCat = ""
        var progIcon = ""

        while (eventType != XmlPullParser.END_DOCUMENT && programs.size < maxPrograms) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name.lowercase(Locale.US)) {
                        "channel" -> {
                            inChannel = true
                            currentChannelId = parser.getAttributeValue(null, "id").orEmpty()
                        }
                        "display-name" -> {
                            if (inChannel && currentChannelId.isNotEmpty()) {
                                val text = safeNextText(parser)
                                if (text.isNotBlank() && !channelNames.containsKey(currentChannelId)) {
                                    channelNames[currentChannelId] = text
                                }
                            }
                        }
                        "programme" -> {
                            inProgramme = true
                            progChannel = parser.getAttributeValue(null, "channel").orEmpty()
                            progStart = parseXmltvTime(parser.getAttributeValue(null, "start").orEmpty())
                            progEnd = parseXmltvTime(parser.getAttributeValue(null, "stop").orEmpty())
                            progTitle = ""
                            progDesc = ""
                            progCat = ""
                            progIcon = ""
                        }
                        "title" -> if (inProgramme && progTitle.isEmpty()) progTitle = safeNextText(parser)
                        "desc" -> if (inProgramme && progDesc.isEmpty()) progDesc = safeNextText(parser)
                        "category" -> if (inProgramme && progCat.isEmpty()) progCat = safeNextText(parser)
                        "icon" -> if (inProgramme && progIcon.isEmpty()) {
                            progIcon = parser.getAttributeValue(null, "src").orEmpty()
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name.lowercase(Locale.US)) {
                        "channel" -> {
                            inChannel = false
                            currentChannelId = ""
                        }
                        "programme" -> {
                            if (inProgramme &&
                                progChannel.isNotBlank() &&
                                progTitle.isNotBlank() &&
                                progStart > 0L &&
                                progEnd >= windowStartMs &&
                                progStart <= windowEndMs
                            ) {
                                val resolvedEnd = if (progEnd > progStart) progEnd else progStart + 3600_000L
                                programs.add(
                                    EpgProgramEntity(
                                        tvgId = progChannel,
                                        channelName = channelNames[progChannel].orEmpty(),
                                        title = progTitle,
                                        description = progDesc,
                                        category = progCat,
                                        startTimeMs = progStart,
                                        endTimeMs = resolvedEnd,
                                        iconUrl = progIcon
                                    )
                                )
                            }
                            inProgramme = false
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        return programs
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return try {
            parser.nextText().trim()
        } catch (_: Exception) {
            ""
        }
    }

    fun parseXmltvTime(raw: String): Long {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return 0L
        for (pattern in xmltvFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                if (!pattern.contains("Z")) {
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return 0L
    }
}
