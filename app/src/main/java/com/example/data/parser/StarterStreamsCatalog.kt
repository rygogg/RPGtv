package com.example.data.parser

import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity

/**
 * Provides 100% legal, public open-access HLS test & demonstration streams (Mux, Apple, Bitmovin,
 * Unified Streaming) so users can test Live TV, EPG Grid, Catch-up TV, Multiview, and Sports Hub
 * channel matching immediately, alongside adding their own M3U / Xtream Codes / Stalker playlists.
 */
object StarterStreamsCatalog {
    const val STARTER_PLAYLIST_NAME = "Open HLS Demo Pack"
    const val STARTER_SOURCE_URL = "builtin://open-hls-demo"

    private const val STREAM_MUX = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
    private const val STREAM_APPLE_4K = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"
    private const val STREAM_TEARS = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8"
    private const val STREAM_BITMOVIN = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8"
    private const val STREAM_APPLE_TS = "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_16x9/bipbop_16x9_variant.m3u8"

    fun buildStarterChannels(playlistId: Long): List<ChannelEntity> {
        val pName = STARTER_PLAYLIST_NAME
        return listOf(
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | ESPN FHD (Demo Feed)",
                streamUrl = STREAM_MUX,
                groupTitle = "Sports Networks",
                tvgId = "espn.us",
                tvgName = "ESPN",
                channelNumber = 101,
                isFavorite = true,
                catchupType = "shift",
                catchupDays = 3,
                qualityTag = "FHD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | ESPN2 HD (Demo Feed)",
                streamUrl = STREAM_APPLE_4K,
                groupTitle = "Sports Networks",
                tvgId = "espn2.us",
                tvgName = "ESPN2",
                channelNumber = 102,
                catchupType = "shift",
                catchupDays = 3,
                qualityTag = "HD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | FOX Sports 1 4K (Demo Feed)",
                streamUrl = STREAM_TEARS,
                groupTitle = "Sports Networks",
                tvgId = "fs1.us",
                tvgName = "FS1",
                channelNumber = 103,
                isFavorite = true,
                catchupType = "shift",
                catchupDays = 2,
                qualityTag = "4K"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | CBS Sports Network FHD (Demo Feed)",
                streamUrl = STREAM_BITMOVIN,
                groupTitle = "Sports Networks",
                tvgId = "cbssn.us",
                tvgName = "CBS",
                channelNumber = 104,
                catchupType = "shift",
                catchupDays = 2,
                qualityTag = "FHD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | NBC / USA Sports HD (Demo Feed)",
                streamUrl = STREAM_APPLE_TS,
                groupTitle = "Sports Networks",
                tvgId = "nbc.us",
                tvgName = "NBC",
                channelNumber = 105,
                catchupType = "shift",
                catchupDays = 2,
                qualityTag = "HD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | ABC Sports FHD (Demo Feed)",
                streamUrl = STREAM_MUX,
                groupTitle = "Sports Networks",
                tvgId = "abc.us",
                tvgName = "ABC",
                channelNumber = 106,
                catchupType = "shift",
                catchupDays = 3,
                qualityTag = "FHD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | TNT / TBS Sports 4K (Demo Feed)",
                streamUrl = STREAM_APPLE_4K,
                groupTitle = "Sports Networks",
                tvgId = "tnt.us",
                tvgName = "TNT",
                channelNumber = 107,
                qualityTag = "4K"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | NFL Network / RedZone FHD (Demo)",
                streamUrl = STREAM_TEARS,
                groupTitle = "Football & Basketball",
                tvgId = "nflnet.us",
                tvgName = "NFL Network",
                channelNumber = 108,
                isFavorite = true,
                catchupType = "shift",
                catchupDays = 7,
                qualityTag = "FHD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | NBA TV & WNBA Pass HD (Demo)",
                streamUrl = STREAM_BITMOVIN,
                groupTitle = "Football & Basketball",
                tvgId = "nbatv.us",
                tvgName = "NBA TV",
                channelNumber = 109,
                qualityTag = "HD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | Big Ten & SEC Network FHD (Demo)",
                streamUrl = STREAM_MUX,
                groupTitle = "College Sports",
                tvgId = "btn.us",
                tvgName = "BTN SEC Network",
                channelNumber = 110,
                catchupType = "shift",
                catchupDays = 3,
                qualityTag = "FHD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | ACC Network / ESPN+ HD (Demo)",
                streamUrl = STREAM_APPLE_TS,
                groupTitle = "College Sports",
                tvgId = "accn.us",
                tvgName = "ACC Network ESPN+",
                channelNumber = 111,
                qualityTag = "HD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "US | MLB Network FHD (Demo)",
                streamUrl = STREAM_TEARS,
                groupTitle = "Baseball & Soccer",
                tvgId = "mlbn.us",
                tvgName = "MLB Network",
                channelNumber = 112,
                qualityTag = "FHD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "INTL | Soccer Live (MLS / UCL / EPL) 4K",
                streamUrl = STREAM_APPLE_4K,
                groupTitle = "Baseball & Soccer",
                tvgId = "soccer.intl",
                tvgName = "Paramount+ Peacock Apple TV USA",
                channelNumber = 113,
                isFavorite = true,
                catchupType = "shift",
                catchupDays = 5,
                qualityTag = "4K"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "OPEN | Blender Cinema 4K (Tears of Steel)",
                streamUrl = STREAM_TEARS,
                groupTitle = "Open Cinema & Tech",
                tvgId = "open.cinema",
                tvgName = "Open Cinema",
                channelNumber = 201,
                catchupType = "shift",
                catchupDays = 3,
                qualityTag = "4K"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "OPEN | Mux Showcase FHD (Big Buck Bunny)",
                streamUrl = STREAM_MUX,
                groupTitle = "Open Cinema & Tech",
                tvgId = "open.mux",
                tvgName = "Mux Showcase",
                channelNumber = 202,
                qualityTag = "FHD"
            ),
            ChannelEntity(
                playlistId = playlistId,
                playlistName = pName,
                name = "OPEN | Sintel Animation HD",
                streamUrl = STREAM_BITMOVIN,
                groupTitle = "Open Cinema & Tech",
                tvgId = "open.sintel",
                tvgName = "Sintel HD",
                channelNumber = 203,
                qualityTag = "HD"
            )
        )
    }

    /**
     * Generates aligned demo EPG slots around the current time so users can test the EPG timeline,
     * past catch-up slots, current live progress bar, and upcoming program previews immediately.
     */
    fun buildStarterEpg(nowMs: Long = System.currentTimeMillis()): List<EpgProgramEntity> {
        val hourMs = 3_600_000L
        val baseHour = (nowMs / hourMs) * hourMs - (3 * hourMs)
        val scheduleTemplates = mapOf(
            "espn.us" to listOf(
                "SportsCenter Catch-Up",
                "Countdown to Kickoff",
                "Live Primetime Matchup",
                "SportsCenter Postgame",
                "NCAA Hardwood & Pitch Recap",
                "Overnight Highlights"
            ),
            "espn2.us" to listOf(
                "College Gameday Replay",
                "NCAA Women's Hoops Live",
                "NCAA Volleyball Showcase",
                "College Softball & Baseball Weekly",
                "Matchday Analysis",
                "ESPN2 Classic"
            ),
            "fs1.us" to listOf(
                "Matchday Warmup",
                "FS1 Live Broadcast",
                "Big Ten & Big 12 Studio",
                "MLS & International Soccer Night",
                "Postgame Desk",
                "Replay Hour"
            ),
            "cbssn.us" to listOf(
                "Inside College Athletics",
                "CBS Sports Live Coverage",
                "UEFA Champions League Magazine",
                "College Hoops Tonight",
                "Time to Shine",
                "Late Night Scoreboard"
            ),
            "nbc.us" to listOf(
                "Premier League Mornings",
                "NBC Sports Live Window",
                "Big Ten Saturday Countdown",
                "Soccer Sunday Review",
                "Olympic & World Cup Focus",
                "Encore Presentation"
            ),
            "abc.us" to listOf(
                "Pre-Game Show",
                "ABC Sports Primetime",
                "Postgame Pressers",
                "NBA & WNBA Insider",
                "Weekend Sports Desk",
                "Overnight Broadcast"
            ),
            "tnt.us" to listOf(
                "Tip-Off Studio",
                "TNT Live Doubleheader",
                "Inside the Broadcast",
                "NHL & Hoops Replay",
                "Late Edition",
                "Morning Encore"
            ),
            "nflnet.us" to listOf(
                "Good Morning Football Replay",
                "NFL Total Access",
                "NFL GameDay Live",
                "Film Breakdown",
                "NFL RedZone Recap",
                "Classic Matchup"
            ),
            "nbatv.us" to listOf(
                "NBA Action",
                "WNBA & NBA Live Court",
                "Hardwood Classics",
                "Gametime Live",
                "Courtside Stats",
                "League Pass Encore"
            ),
            "btn.us" to listOf(
                "Campus Classics",
                "Big Ten & SEC Live Event",
                "College Volleyball & Soccer Focus",
                "The Final Drive",
                "Conference Wrap-Up",
                "Encore Replay"
            ),
            "accn.us" to listOf(
                "ACC PM",
                "College Baseball & Softball Live",
                "ACC Soccer & Volleyball Tonight",
                "All-Access",
                "Match Replay",
                "Late Night Sports"
            ),
            "mlbn.us" to listOf(
                "High Heat",
                "MLB Tonight Live",
                "Quick Pitch",
                "College Baseball Spotlight",
                "Diamond Classics",
                "Overnight Replay"
            ),
            "soccer.intl" to listOf(
                "World Cup & USA National Team Focus",
                "MLS & European Matchday Live",
                "Champions League Goals Show",
                "Women's World Cup & USWNT Archive",
                "Tactical Breakdown",
                "Full Match Replay"
            ),
            "open.cinema" to listOf(
                "Sci-Fi Shorts",
                "Tears of Steel (4K Open Movie)",
                "Behind the VFX",
                "Blender Studio Showcase",
                "Open Cinema Encore",
                "Director Commentary"
            ),
            "open.mux" to listOf(
                "Adaptive HLS Bitrate Showcase",
                "Big Buck Bunny (Open Feature)",
                "Streaming Telemetry Demo",
                "Open Source Animation",
                "Mux Showcase Encore",
                "Night Loop"
            ),
            "open.sintel" to listOf(
                "Fantasy Shorts",
                "Sintel (Open Movie HD)",
                "Character Art Featurette",
                "Animation Reel",
                "Encore Screening",
                "Late Feature"
            )
        )

        val result = mutableListOf<EpgProgramEntity>()
        scheduleTemplates.forEach { (tvgId, titles) ->
            titles.forEachIndexed { idx, title ->
                val start = baseHour + idx * (2 * hourMs)
                val end = start + (2 * hourMs)
                result.add(
                    EpgProgramEntity(
                        tvgId = tvgId,
                        channelName = tvgId,
                        title = title,
                        description = "Live & catch-up enabled demo program window for $title. Add your own M3U/Xtream playlist & XMLTV EPG in Playlists.",
                        category = if (tvgId.startsWith("open.")) "Open Cinema" else "Sports",
                        startTimeMs = start,
                        endTimeMs = end
                    )
                )
            }
        }
        return result
    }
}
