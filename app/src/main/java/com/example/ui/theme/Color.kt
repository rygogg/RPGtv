package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Broadcast Obsidian Dark Palette
val BroadcastObsidian = Color(0xFF080C14)
val BroadcastNavy = Color(0xFF0E1522)
val BroadcastSurface = Color(0xFF151E2E)
val BroadcastSurfaceElevated = Color(0xFF1C273B)
val BroadcastSurfaceHighest = Color(0xFF24324B)
val BroadcastOutline = Color(0xFF2B3B56)
val BroadcastOutlineSubtle = Color(0xFF1E2A40)

// Primary & Semantic Accents
val BroadcastCyan = Color(0xFF38BDF8)
val BroadcastCyanDark = Color(0xFF0284C7)
val BroadcastCyanContainer = Color(0xFF0C354C)

val StadiumEmerald = Color(0xFF22C55E)
val StadiumEmeraldContainer = Color(0xFF0D3321)

val LiveCrimson = Color(0xFFEF4444)
val LiveCrimsonContainer = Color(0xFF3F1219)

val TrophyAmber = Color(0xFFF59E0B)
val TrophyAmberContainer = Color(0xFF3D2806)

val BroadcastViolet = Color(0xFFA78BFA)
val BroadcastVioletContainer = Color(0xFF2B1F54)

// Text Hierarchy
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)
val OnAccentDark = Color(0xFF04131E)

enum class AccentPreset(
    val id: String,
    val label: String,
    val primary: Color,
    val container: Color
) {
    CYAN("cyan", "Broadcast Cyan", BroadcastCyan, BroadcastCyanContainer),
    EMERALD("emerald", "Stadium Emerald", StadiumEmerald, StadiumEmeraldContainer),
    AMBER("amber", "Trophy Gold", TrophyAmber, TrophyAmberContainer),
    CRIMSON("crimson", "Live Crimson", LiveCrimson, LiveCrimsonContainer),
    VIOLET("violet", "Cinema Violet", BroadcastViolet, BroadcastVioletContainer);

    companion object {
        fun fromId(id: String): AccentPreset = entries.find { it.id == id } ?: CYAN
    }
}
