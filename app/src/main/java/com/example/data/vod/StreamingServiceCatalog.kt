package com.example.data.vod

import androidx.compose.ui.graphics.Color
import java.util.Locale

data class StreamingServiceBrand(
    val id: String,
    val displayName: String,
    val shortBadge: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val matchTokens: List<String>
) {
    val accentColor: Color get() = Color(accentHex)
    val secondaryColor: Color get() = Color(secondaryHex)
}

/**
 * Nuvio-style Streaming Services catalog definitions & smart provider category classifier.
 * Automatically maps IPTV provider VOD categories (e.g. "US | NETFLIX MOVIES", "EN - DISNEY+",
 * "HBO MAX SERIES", "AMZ PRIME 4K", "APPLE TV+") into unified Streaming Service hubs.
 */
object StreamingServiceCatalog {
    val services: List<StreamingServiceBrand> = listOf(
        StreamingServiceBrand(
            id = "Netflix",
            displayName = "Netflix",
            shortBadge = "N",
            accentHex = 0xFFE50914,
            secondaryHex = 0xFF42060A,
            matchTokens = listOf("netflix", "nf ", "nf|", "nf-", "[nf]", "netflx")
        ),
        StreamingServiceBrand(
            id = "Disney+",
            displayName = "Disney+",
            shortBadge = "D+",
            accentHex = 0xFF116DFF,
            secondaryHex = 0xFF0A1D4D,
            matchTokens = listOf("disney", "pixar", "marvel", "star wars", "d+", "dsnp")
        ),
        StreamingServiceBrand(
            id = "Max",
            displayName = "Max",
            shortBadge = "MAX",
            accentHex = 0xFF335CFF,
            secondaryHex = 0xFF121C4D,
            matchTokens = listOf("hbo", " max", "|max", "max ", "max-", "wb ", "warner")
        ),
        StreamingServiceBrand(
            id = "Prime Video",
            displayName = "Prime Video",
            shortBadge = "PRIME",
            accentHex = 0xFF00A8E1,
            secondaryHex = 0xFF072B3D,
            matchTokens = listOf("amazon", "prime video", "prime ", "amz", "amzn")
        ),
        StreamingServiceBrand(
            id = "Apple TV+",
            displayName = "Apple TV+",
            shortBadge = "TV+",
            accentHex = 0xFFE2E8F0,
            secondaryHex = 0xFF1E293B,
            matchTokens = listOf("apple", "atv+", "appletv")
        ),
        StreamingServiceBrand(
            id = "Hulu",
            displayName = "Hulu",
            shortBadge = "HULU",
            accentHex = 0xFF1CE783,
            secondaryHex = 0xFF063820,
            matchTokens = listOf("hulu", "fx ", "fxx")
        ),
        StreamingServiceBrand(
            id = "Paramount+",
            displayName = "Paramount+",
            shortBadge = "P+",
            accentHex = 0xFF0064FF,
            secondaryHex = 0xFF071E47,
            matchTokens = listOf("paramount", "showtime", "cbs all", "p+")
        ),
        StreamingServiceBrand(
            id = "Peacock",
            displayName = "Peacock",
            shortBadge = "PCK",
            accentHex = 0xFFFFB703,
            secondaryHex = 0xFF3D2A05,
            matchTokens = listOf("peacock", "nbc ", "universal")
        ),
        StreamingServiceBrand(
            id = "Crunchyroll",
            displayName = "Anime & Crunchyroll",
            shortBadge = "ANIME",
            accentHex = 0xFFF47521,
            secondaryHex = 0xFF3D1D06,
            matchTokens = listOf("crunchyroll", "anime", "funimation", "manga")
        ),
        StreamingServiceBrand(
            id = "4K UHD",
            displayName = "4K Ultra HD",
            shortBadge = "4K",
            accentHex = 0xFF00E5FF,
            secondaryHex = 0xFF04303B,
            matchTokens = listOf("4k", "uhd", "2160p", "hdr", "dolby vision")
        ),
        StreamingServiceBrand(
            id = "Kids & Family",
            displayName = "Kids & Family",
            shortBadge = "KIDS",
            accentHex = 0xFFFF6B9D,
            secondaryHex = 0xFF3D1023,
            matchTokens = listOf("kids", "family", "cartoon", "animation", "nick", "children")
        )
    )

    private val yearRegex = Regex("""(?:^|[\s(\[-])((?:19|20)\d{2})(?:[\s)\]-]|$)""")
    private val prefixStripRegex = Regex("""^(?:[A-Z]{2,4}\s*[\|:\-]\s*)+""")

    fun findBrandById(id: String): StreamingServiceBrand? =
        services.firstOrNull { it.id.equals(id, ignoreCase = true) }

    fun detectServiceTag(categoryName: String, title: String = ""): String {
        val catLower = " ${categoryName.lowercase(Locale.US)} "
        for (brand in services) {
            if (brand.matchTokens.any { token -> catLower.contains(token) }) {
                return brand.id
            }
        }
        if (title.isNotBlank()) {
            val titleLower = " ${title.lowercase(Locale.US)} "
            if (titleLower.contains("4k") || titleLower.contains("uhd") || titleLower.contains("2160p")) {
                return "4K UHD"
            }
        }
        return ""
    }

    fun extractYear(text: String): String {
        val match = yearRegex.findAll(text).lastOrNull()
        return match?.groupValues?.getOrNull(1).orEmpty()
    }

    fun cleanVodTitle(raw: String): String {
        return raw
            .replace(prefixStripRegex, "")
            .trim()
            .ifBlank { raw.trim() }
    }
}
