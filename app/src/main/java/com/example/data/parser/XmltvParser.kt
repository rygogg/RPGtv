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

    /**
     * Memory-safe streaming XMLTV parser (supports raw .xml and .xml.gz):
     * - Reuses SimpleDateFormat instances instead of allocating per tag
     * - Filters programmes to [allowedLowerTvgIds] when non-empty (dramatically reduces DB bloat)
     * - Flushes batches of 400 straight to Room
     */
    suspend fun parseStreaming(
        rawStream: InputStream,
        windowStartMs: Long,
        windowEndMs: Long,
        allowedLowerTvgIds: Set<String> = emptySet(),
        maxPrograms: Int = 8000,
        batchSize: Int = 400,
        onBatch: suspend (List<EpgProgramEntity>) -> Unit
    ): Int {
        val buffered = BufferedInputStream(rawStream, 32 * 1024)
        buffered.mark(2)
        val b1 = buffered.read()
        val b2 = buffered.read()
        buffered.reset()

        val inputStream: InputStream = if (b1 == 0x1f && b2 == 0x8b) {
            GZIPInputStream(buffered, 32 * 1024)
        } else {
            buffered
        }

        val formatters = listOf(
            SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US),
            SimpleDateFormat("yyyyMMddHHmmssZ", Locale.US),
            SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        )

        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(inputStream, null)

        val channelNames = HashMap<String, String>()
        val batch = ArrayList<EpgProgramEntity>(batchSize)
        var totalInserted = 0

        var eventType = parser.eventType
        var inChannel = false
        var currentChannelId = ""
        var inProgramme = false
        var skipCurrentProgramme = false
        var progChannel = ""
        var progStart = 0L
        var progEnd = 0L
        var progTitle = ""
        var progDesc = ""
        var progCat = ""
        var progIcon = ""

        while (eventType != XmlPullParser.END_DOCUMENT && totalInserted < maxPrograms) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name.lowercase(Locale.US)) {
                        "channel" -> {
                            inChannel = true
                            currentChannelId = parser.getAttributeValue(null, "id").orEmpty()
                        }
                        "display-name" -> {
                            if (inChannel && currentChannelId.isNotEmpty() && channelNames.size < 15000) {
                                val text = safeNextText(parser)
                                if (text.isNotBlank() && !channelNames.containsKey(currentChannelId)) {
                                    channelNames[currentChannelId] = text
                                }
                            }
                        }
                        "programme" -> {
                            inProgramme = true
                            progChannel = parser.getAttributeValue(null, "channel").orEmpty()
                            val lowerId = progChannel.lowercase(Locale.US)
                            if (allowedLowerTvgIds.isNotEmpty() && !allowedLowerTvgIds.contains(lowerId)) {
                                skipCurrentProgramme = true
                            } else {
                                progStart = parseXmltvTime(parser.getAttributeValue(null, "start").orEmpty(), formatters)
                                progEnd = parseXmltvTime(parser.getAttributeValue(null, "stop").orEmpty(), formatters)
                                skipCurrentProgramme = progStart <= 0L || progEnd < windowStartMs || progStart > windowEndMs
                            }
                            progTitle = ""
                            progDesc = ""
                            progCat = ""
                            progIcon = ""
                        }
                        "title" -> if (inProgramme && !skipCurrentProgramme && progTitle.isEmpty()) {
                            progTitle = safeNextText(parser)
                        }
                        "desc" -> if (inProgramme && !skipCurrentProgramme && progDesc.isEmpty()) {
                            progDesc = safeNextText(parser).take(260)
                        }
                        "category" -> if (inProgramme && !skipCurrentProgramme && progCat.isEmpty()) {
                            progCat = safeNextText(parser).take(48)
                        }
                        "icon" -> if (inProgramme && !skipCurrentProgramme && progIcon.isEmpty()) {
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
                                !skipCurrentProgramme &&
                                progChannel.isNotBlank() &&
                                progTitle.isNotBlank()
                            ) {
                                val resolvedEnd = if (progEnd > progStart) progEnd else progStart + 3_600_000L
                                batch.add(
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
                                totalInserted++
                                if (batch.size >= batchSize) {
                                    onBatch(ArrayList(batch))
                                    batch.clear()
                                }
                            }
                            inProgramme = false
                            skipCurrentProgramme = false
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        if (batch.isNotEmpty()) {
            onBatch(ArrayList(batch))
            batch.clear()
        }

        return totalInserted
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return try {
            parser.nextText().trim()
        } catch (_: Exception) {
            ""
        }
    }

    private fun parseXmltvTime(raw: String, formatters: List<SimpleDateFormat>): Long {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return 0L
        for (sdf in formatters) {
            try {
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return 0L
    }
}
