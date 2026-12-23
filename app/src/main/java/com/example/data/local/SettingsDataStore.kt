package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tiviDeckPrefs: DataStore<Preferences> by preferencesDataStore(name = "tivideck_settings")

enum class EpgDensity(val id: String, val label: String, val rowHeightDp: Int) {
    COMPACT("compact", "Compact", 54),
    STANDARD("standard", "Standard", 68),
    COMFORTABLE("comfortable", "Comfortable", 82);

    companion object {
        fun fromId(id: String): EpgDensity = entries.find { it.id == id } ?: STANDARD
    }
}

enum class AspectRatioMode(val id: String, val label: String) {
    FIT("fit", "Normal (Fit)"),
    FILL("fill", "Zoom / Full"),
    RATIO_16_9("16_9", "16:9 Wide"),
    RATIO_4_3("4_3", "4:3 Classic");

    companion object {
        fun fromId(id: String): AspectRatioMode = entries.find { it.id == id } ?: FIT
    }
}

enum class BufferSizeMode(
    val id: String,
    val label: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val playbackBufferMs: Int
) {
    NONE("none", "None (Lowest Latency)", 2_000, 5_000, 1_000),
    SMALL("small", "Small", 5_000, 15_000, 1_500),
    NORMAL("normal", "Normal", 15_000, 35_000, 2_500),
    LARGE("large", "Large", 30_000, 60_000, 4_000),
    VERY_LARGE("very_large", "Very Large", 50_000, 120_000, 6_000);

    companion object {
        fun fromId(id: String): BufferSizeMode = entries.find { it.id == id } ?: NORMAL
    }
}

enum class DecoderMode(val id: String, val label: String) {
    HARDWARE("hw", "Hardware (Recommended)"),
    SOFTWARE("sw", "Software");

    companion object {
        fun fromId(id: String): DecoderMode = entries.find { it.id == id } ?: HARDWARE
    }
}

enum class AutoFrameRateMode(val id: String, val label: String) {
    OFF("off", "Off"),
    FILMS_AND_SERIES("films_series", "Films and Series"),
    FILMS_SERIES_LIVE("films_series_live", "Films, Series and Live TV");

    companion object {
        fun fromId(id: String): AutoFrameRateMode = entries.find { it.id == id } ?: OFF
    }
}

enum class AudioOutputMode(val id: String, val label: String) {
    AUTO("auto", "Auto"),
    STEREO("stereo", "Stereo"),
    SURROUND("surround", "Surround");

    companion object {
        fun fromId(id: String): AudioOutputMode = entries.find { it.id == id } ?: AUTO
    }
}

enum class SubtitlePreferenceMode(val id: String, val label: String) {
    AUTO("auto", "Auto"),
    FOREIGN_AUDIO("foreign_audio", "Foreign Audio"),
    FORCED_ONLY("forced_only", "Forced Only"),
    ON_DEMAND("on_demand", "On Demand"),
    OFF("off", "Off");

    companion object {
        fun fromId(id: String): SubtitlePreferenceMode = entries.find { it.id == id } ?: AUTO
    }
}

enum class SubtitleSizePreset(val id: String, val label: String, val fraction: Float) {
    SMALLEST("smallest", "Smallest", 0.036f),
    VERY_SMALL("very_small", "Very Small", 0.043f),
    SMALL("small", "Small", 0.048f),
    NORMAL("normal", "Normal", 0.0533f),
    LARGE("large", "Large", 0.062f),
    LARGER("larger", "Larger", 0.072f),
    HUGE("huge", "Huge", 0.085f);

    companion object {
        fun fromId(id: String): SubtitleSizePreset = entries.find { it.id == id } ?: NORMAL
    }
}

enum class TrailerAutoplayMode(val id: String, val label: String) {
    OFF("off", "Off"),
    MUTED("muted", "Muted"),
    WITH_SOUND("with_sound", "With Sound");

    companion object {
        fun fromId(id: String): TrailerAutoplayMode = entries.find { it.id == id } ?: OFF
    }
}

enum class TvGuideStartMode(val id: String, val label: String) {
    NOW("now", "Now"),
    EARLIER_PROGRAMS("earlier_programs", "Earlier Programs");

    companion object {
        fun fromId(id: String): TvGuideStartMode = entries.find { it.id == id } ?: NOW
    }
}

enum class UiFontScale(val id: String, val label: String, val multiplier: Float) {
    SMALL("small", "Small", 0.9f),
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Large", 1.12f),
    VERY_LARGE("very_large", "Very Large", 1.24f);

    companion object {
        fun fromId(id: String): UiFontScale = entries.find { it.id == id } ?: NORMAL
    }
}

enum class TvGuidePreviewMode(val id: String, val label: String) {
    OFF("off", "Off"),
    MINI("mini", "Mini Preview Card"),
    FULL("full", "Full Background");

    companion object {
        fun fromId(id: String): TvGuidePreviewMode = entries.find { it.id == id } ?: MINI
    }
}

enum class GroupSortOrder(val id: String, val label: String) {
    PLAYLIST("playlist", "By Playlist Order"),
    NAME_ASC("name_asc", "Name (A–Z)"),
    NAME_DESC("name_desc", "Name (Z–A)");

    companion object {
        fun fromId(id: String): GroupSortOrder = entries.find { it.id == id } ?: NAME_ASC
    }
}

enum class ChannelSortOrder(val id: String, val label: String) {
    NUMBER("number", "By Channel Number"),
    NAME_ASC("name_asc", "By Name (A–Z)"),
    RECENT("recent", "By Watch Time");

    companion object {
        fun fromId(id: String): ChannelSortOrder = entries.find { it.id == id } ?: NUMBER
    }
}

enum class RemoteButtonAction(val id: String, val label: String) {
    NEXT_CHANNEL("next_ch", "Next Channel / Episode"),
    PREV_CHANNEL("prev_ch", "Previous Channel / Episode"),
    SHOW_CONTROLS("show_osd", "Show Info Panel"),
    PLAY_PAUSE("play_pause", "Play / Pause"),
    SEEK_FORWARD("seek_fwd", "Seek Forward"),
    SEEK_BACKWARD("seek_back", "Seek Backward"),
    NONE("none", "Disabled");

    companion object {
        fun fromId(id: String, fallback: RemoteButtonAction): RemoteButtonAction =
            entries.find { it.id == id } ?: fallback
    }
}

enum class TeamColoursMode(val id: String, val label: String) {
    OFF("off", "Off"),
    SUBTLE("subtle", "Subtle"),
    FULL("full", "Full");

    companion object {
        fun fromId(id: String): TeamColoursMode = entries.find { it.id == id } ?: FULL
    }
}

enum class HomeTeamOrder(val id: String, val label: String) {
    AUTO("auto", "Auto"),
    FIRST("first", "First"),
    SECOND("second", "Second");

    companion object {
        fun fromId(id: String): HomeTeamOrder = entries.find { it.id == id } ?: AUTO
    }
}

enum class EventCardStyle(val id: String, val label: String) {
    CLASSIC("classic", "Classic"),
    BIG("big", "Big");

    companion object {
        fun fromId(id: String): EventCardStyle = entries.find { it.id == id } ?: CLASSIC
    }
}

enum class SportsLayoutMode(val id: String, val label: String) {
    LIST("list", "List"),
    ROWS("rows", "Rows");

    companion object {
        fun fromId(id: String): SportsLayoutMode = entries.find { it.id == id } ?: ROWS
    }
}

enum class StreamVersionPreference(val id: String, val label: String) {
    BEST_PICTURE("best_picture", "Best picture"),
    SMOOTHEST_MOTION("smoothest_motion", "Smoothest motion"),
    SLOW_CONNECTION("slow_connection", "Slow connection");

    companion object {
        fun fromId(id: String): StreamVersionPreference = entries.find { it.id == id } ?: BEST_PICTURE
    }
}

enum class OverlayCorner(val id: String, val label: String) {
    TOP_LEFT("top_left", "Top left"),
    TOP_RIGHT("top_right", "Top right"),
    BOTTOM_LEFT("bottom_left", "Bottom left"),
    BOTTOM_RIGHT("bottom_right", "Bottom right");

    companion object {
        fun fromId(id: String): OverlayCorner = entries.find { it.id == id } ?: TOP_LEFT
    }
}

enum class GoalAlertPosition(val id: String, val label: String) {
    WITH_SCORES("with_scores", "With the scores"),
    TOP_LEFT("top_left", "Top left"),
    TOP_RIGHT("top_right", "Top right"),
    BOTTOM_LEFT("bottom_left", "Bottom left"),
    BOTTOM_RIGHT("bottom_right", "Bottom right");

    companion object {
        fun fromId(id: String): GoalAlertPosition = entries.find { it.id == id } ?: WITH_SCORES
    }
}

enum class FinalResultPosition(val id: String, val label: String) {
    OFF("off", "Off"),
    TOP_LEFT("top_left", "Top left"),
    TOP_RIGHT("top_right", "Top right"),
    BOTTOM_LEFT("bottom_left", "Bottom left"),
    BOTTOM_RIGHT("bottom_right", "Bottom right");

    companion object {
        fun fromId(id: String): FinalResultPosition = entries.find { it.id == id } ?: TOP_RIGHT
    }
}

enum class SportsStreamFailoverMode(val id: String, val label: String) {
    OFF("off", "Off"),
    ANOTHER_VERSION_FIRST("another_version", "Another version first"),
    OTHER_CHANNELS("other_channels", "Other channels");

    companion object {
        fun fromId(id: String): SportsStreamFailoverMode = entries.find { it.id == id } ?: OFF
    }
}

data class AppSettings(
    // General
    val autoStartOnBoot: Boolean = false,
    val turnOnLastChannelOnStart: Boolean = false,
    val confirmExitOnBack: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val customUserAgent: String = "RPGtv/1.0 (Android; IPTV)",
    val udpProxyAddress: String = "",
    // Playlists
    val updatePlaylistsOnStart: Boolean = false,
    val playlistUpdateIntervalHours: Int = 24,
    val syncVodEnabled: Boolean = true,
    // EPG
    val epgPastDays: Int = 3,
    val epgUpdateIntervalHours: Int = 12,
    val updateEpgOnStart: Boolean = true,
    val updateEpgOnPlaylistChange: Boolean = true,
    val epgTimeOffsetHours: Int = 0,
    // Appearance
    val accentPreset: AccentPreset = AccentPreset.CYAN,
    val sharperAppBackground: Boolean = true,
    val showSportsOnHome: Boolean = true,
    val pinLiveEventOnHome: Boolean = true,
    val epgDensity: EpgDensity = EpgDensity.STANDARD,
    val tvGuideStartMode: TvGuideStartMode = TvGuideStartMode.NOW,
    val tvGuidePreviewMode: TvGuidePreviewMode = TvGuidePreviewMode.MINI,
    val previewFollowsCursorInGuide: Boolean = true,
    val showChannelLogos: Boolean = true,
    val showChannelNumbers: Boolean = true,
    val showCatchupBadge: Boolean = true,
    val twoLineProgramTitles: Boolean = false,
    val stayOnTvGuideOnSwitch: Boolean = false,
    val osdTimeoutSeconds: Int = 6,
    val showPlayerClock: Boolean = true,
    val transparentOsd: Boolean = true,
    val uiFontScale: UiFontScale = UiFontScale.NORMAL,
    val groupSortOrder: GroupSortOrder = GroupSortOrder.NAME_ASC,
    val channelSortOrder: ChannelSortOrder = ChannelSortOrder.NUMBER,
    // Playback (including IPTV Deck live, audio, subtitles, AFR & trailer controls)
    val timeshiftEnabled: Boolean = false,
    val timeshiftLengthMinutes: Int = 30,
    val lowLatencyLive: Boolean = false,
    val bufferSizeMode: BufferSizeMode = BufferSizeMode.NORMAL,
    val videoDecoderMode: DecoderMode = DecoderMode.HARDWARE,
    val audioDecoderMode: DecoderMode = DecoderMode.HARDWARE,
    val audioOutputMode: AudioOutputMode = AudioOutputMode.AUTO,
    val audioPassthrough: Boolean = false,
    val autoFrameRateMode: AutoFrameRateMode = AutoFrameRateMode.OFF,
    val subtitlePreferenceMode: SubtitlePreferenceMode = SubtitlePreferenceMode.AUTO,
    val subtitleSize: SubtitleSizePreset = SubtitleSizePreset.NORMAL,
    val trailerAutoplayMode: TrailerAutoplayMode = TrailerAutoplayMode.OFF,
    val tunnelledPlayback: Boolean = false,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val autoReconnectOnError: Boolean = true,
    val vodSeekStepSeconds: Int = 15,
    val hideScores: Boolean = false,
    val sportsModePopups: Boolean = true,
    val extraBufferMinutes: Int = 30,
    // Sports (IPTV Deck Sports Hub & Player Sports Mode)
    val hideEventClock: Boolean = false,
    val teamColoursMode: TeamColoursMode = TeamColoursMode.FULL,
    val homeTeamOrder: HomeTeamOrder = HomeTeamOrder.AUTO,
    val eventCardStyle: EventCardStyle = EventCardStyle.CLASSIC,
    val sportsLayoutMode: SportsLayoutMode = SportsLayoutMode.ROWS,
    val hiddenSportsCsv: String = "",
    val hiddenLeaguesCsv: String = "",
    val myChannelsOnly: Boolean = false,
    val channelCountriesCsv: String = "AUTO",
    val sportsChannelGroup: String = "",
    val preferredStreamVersion: StreamVersionPreference = StreamVersionPreference.BEST_PICTURE,
    val includeHiddenCategoriesInSports: Boolean = false,
    val askWhichChannelToPlay: Boolean = false,
    val startAlertsEnabled: Boolean = true,
    val startAlertMinutes: Int = 15,
    val forYouRowsConfig: String = "live_now,following,starting_soon,top_matchups,college,last_results",
    val sportsModeEnabled: Boolean = false,
    val otherScoresInPlayer: Boolean = true,
    val playerScoreTicker: Boolean = false,
    val goalAlertsEnabled: Boolean = true,
    val scorePosition: OverlayCorner = OverlayCorner.TOP_LEFT,
    val goalAlertPosition: GoalAlertPosition = GoalAlertPosition.WITH_SCORES,
    val finalResultsPosition: FinalResultPosition = FinalResultPosition.TOP_RIGHT,
    val alertDurationSeconds: Int = 6,
    val autoSwitchOnStreamStop: SportsStreamFailoverMode = SportsStreamFailoverMode.OFF,
    // Remote Control
    val okInTvGuideOpensFullScreen: Boolean = true,
    val okInTvChannelsOpensFullScreen: Boolean = true,
    val remoteUpAction: RemoteButtonAction = RemoteButtonAction.NEXT_CHANNEL,
    val remoteDownAction: RemoteButtonAction = RemoteButtonAction.PREV_CHANNEL,
    val remoteLeftAction: RemoteButtonAction = RemoteButtonAction.SEEK_BACKWARD,
    val remoteRightAction: RemoteButtonAction = RemoteButtonAction.SEEK_FORWARD,
    val remoteOkAction: RemoteButtonAction = RemoteButtonAction.SHOW_CONTROLS,
    val tvBackToSidebar: Boolean = true,
    val chButtonsPageScroll: Boolean = false,
    // Parental Controls
    val parentalEnabled: Boolean = false,
    val parentalPin: String = "0000",
    val parentalLockSettings: Boolean = false,
    val parentalLockPlaylists: Boolean = false,
    val hideAdultContent: Boolean = true,
    // Other & About
    val saveWatchHistory: Boolean = true,
    val recentChannelsLimit: Int = 30,
    val downloaderCode: String = ""
) {
    val hiddenSportsSet: Set<String>
        get() = hiddenSportsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val hiddenLeaguesSet: Set<String>
        get() = hiddenLeaguesCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val forYouVisibleRowIds: List<String>
        get() = forYouRowsConfig.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    val channelCountryCodes: List<String>
        get() = if (channelCountriesCsv.isBlank() || channelCountriesCsv == "AUTO") {
            listOf(java.util.Locale.getDefault().country.ifBlank { "US" }.uppercase(java.util.Locale.US))
        } else {
            channelCountriesCsv.split(',').map { it.trim().uppercase(java.util.Locale.US) }.filter { it.isNotEmpty() }
        }
}

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val AUTO_START_BOOT = booleanPreferencesKey("auto_start_boot")
        val LAST_CHANNEL_START = booleanPreferencesKey("last_channel_start")
        val CONFIRM_EXIT_BACK = booleanPreferencesKey("confirm_exit_back")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val USER_AGENT = stringPreferencesKey("custom_user_agent")
        val UDP_PROXY = stringPreferencesKey("udp_proxy_address")

        val UPDATE_PLAYLISTS_START = booleanPreferencesKey("update_playlists_start")
        val PLAYLIST_INTERVAL_HOURS = intPreferencesKey("playlist_interval_hours")
        val SYNC_VOD_ENABLED = booleanPreferencesKey("sync_vod_enabled")

        val EPG_PAST_DAYS = intPreferencesKey("epg_past_days")
        val EPG_INTERVAL_HOURS = intPreferencesKey("epg_interval_hours")
        val UPDATE_EPG_START = booleanPreferencesKey("update_epg_start")
        val UPDATE_EPG_ON_CHANGE = booleanPreferencesKey("update_epg_on_change")
        val EPG_OFFSET = intPreferencesKey("epg_time_offset_hours")

        val ACCENT = stringPreferencesKey("accent_preset")
        val SHARPER_APP_BG = booleanPreferencesKey("sharper_app_background")
        val SHOW_SPORTS_ON_HOME = booleanPreferencesKey("show_sports_on_home")
        val PIN_LIVE_EVENT_HOME = booleanPreferencesKey("pin_live_event_home")
        val EPG_DENSITY = stringPreferencesKey("epg_density")
        val TV_GUIDE_START_MODE = stringPreferencesKey("tv_guide_start_mode")
        val PREVIEW_MODE = stringPreferencesKey("tv_guide_preview_mode")
        val PREVIEW_FOLLOWS_CURSOR = booleanPreferencesKey("preview_follows_cursor")
        val SHOW_LOGOS = booleanPreferencesKey("show_channel_logos")
        val SHOW_NUMBERS = booleanPreferencesKey("show_channel_numbers")
        val SHOW_CATCHUP = booleanPreferencesKey("show_catchup_badge")
        val TWO_LINE_TITLES = booleanPreferencesKey("two_line_program_titles")
        val STAY_ON_GUIDE = booleanPreferencesKey("stay_on_tv_guide")
        val OSD_TIMEOUT = intPreferencesKey("osd_timeout_seconds")
        val SHOW_PLAYER_CLOCK = booleanPreferencesKey("show_player_clock")
        val TRANSPARENT_OSD = booleanPreferencesKey("transparent_osd")
        val FONT_SCALE = stringPreferencesKey("ui_font_scale")
        val GROUP_SORT = stringPreferencesKey("group_sort_order")
        val CHANNEL_SORT = stringPreferencesKey("channel_sort_order")

        val TIMESHIFT_ENABLED = booleanPreferencesKey("timeshift_enabled")
        val TIMESHIFT_LENGTH_MIN = intPreferencesKey("timeshift_length_minutes")
        val LOW_LATENCY_LIVE = booleanPreferencesKey("low_latency_live")
        val BUFFER_SIZE = stringPreferencesKey("buffer_size_mode")
        val VIDEO_DECODER = stringPreferencesKey("video_decoder_mode")
        val AUDIO_DECODER = stringPreferencesKey("audio_decoder_mode")
        val AUDIO_OUTPUT_MODE = stringPreferencesKey("audio_output_mode")
        val AUDIO_PASSTHROUGH = booleanPreferencesKey("audio_passthrough")
        val AUTO_FRAME_RATE_MODE = stringPreferencesKey("auto_frame_rate_mode")
        val SUBTITLE_PREF_MODE = stringPreferencesKey("subtitle_preference_mode")
        val SUBTITLE_SIZE = stringPreferencesKey("subtitle_size_preset")
        val TRAILER_AUTOPLAY = stringPreferencesKey("trailer_autoplay_mode")
        val TUNNELLED_PLAYBACK = booleanPreferencesKey("tunnelled_playback")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio_mode")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect_error")
        val VOD_SEEK_STEP = intPreferencesKey("vod_seek_step_seconds")
        val HIDE_SCORES = booleanPreferencesKey("hide_scores")
        val SPORTS_POPUPS = booleanPreferencesKey("sports_mode_popups")
        val EXTRA_BUFFER = intPreferencesKey("extra_buffer_minutes")

        // IPTV Deck Sports Hub & Player Sports Mode keys
        val HIDE_EVENT_CLOCK = booleanPreferencesKey("hide_event_clock")
        val TEAM_COLOURS_MODE = stringPreferencesKey("team_colours_mode")
        val HOME_TEAM_ORDER = stringPreferencesKey("home_team_order")
        val EVENT_CARD_STYLE = stringPreferencesKey("event_card_style")
        val SPORTS_LAYOUT_MODE = stringPreferencesKey("sports_layout_mode")
        val HIDDEN_SPORTS_CSV = stringPreferencesKey("hidden_sports_csv")
        val HIDDEN_LEAGUES_CSV = stringPreferencesKey("hidden_leagues_csv")
        val MY_CHANNELS_ONLY = booleanPreferencesKey("my_channels_only")
        val CHANNEL_COUNTRIES_CSV = stringPreferencesKey("channel_countries_csv")
        val SPORTS_CHANNEL_GROUP = stringPreferencesKey("sports_channel_group")
        val PREFERRED_STREAM_VERSION = stringPreferencesKey("preferred_stream_version")
        val INCLUDE_HIDDEN_CATEGORIES_SPORTS = booleanPreferencesKey("include_hidden_categories_sports")
        val ASK_WHICH_CHANNEL_TO_PLAY = booleanPreferencesKey("ask_which_channel_to_play")
        val START_ALERTS_ENABLED = booleanPreferencesKey("start_alerts_enabled")
        val START_ALERT_MINUTES = intPreferencesKey("start_alert_minutes")
        val FOR_YOU_ROWS_CONFIG = stringPreferencesKey("for_you_rows_config")
        val SPORTS_MODE_ENABLED = booleanPreferencesKey("sports_mode_enabled")
        val OTHER_SCORES_IN_PLAYER = booleanPreferencesKey("other_scores_in_player")
        val PLAYER_SCORE_TICKER = booleanPreferencesKey("player_score_ticker")
        val GOAL_ALERTS_ENABLED = booleanPreferencesKey("goal_alerts_enabled")
        val SCORE_POSITION = stringPreferencesKey("score_position")
        val GOAL_ALERT_POSITION = stringPreferencesKey("goal_alert_position")
        val FINAL_RESULTS_POSITION = stringPreferencesKey("final_results_position")
        val ALERT_DURATION_SECONDS = intPreferencesKey("alert_duration_seconds")
        val AUTO_SWITCH_ON_STREAM_STOP = stringPreferencesKey("auto_switch_on_stream_stop")

        val OK_GUIDE_FULLSCREEN = booleanPreferencesKey("ok_guide_fullscreen")
        val OK_CHANNELS_FULLSCREEN = booleanPreferencesKey("ok_channels_fullscreen")
        val REMOTE_UP = stringPreferencesKey("remote_up_action")
        val REMOTE_DOWN = stringPreferencesKey("remote_down_action")
        val REMOTE_LEFT = stringPreferencesKey("remote_left_action")
        val REMOTE_RIGHT = stringPreferencesKey("remote_right_action")
        val REMOTE_OK = stringPreferencesKey("remote_ok_action")
        val TV_BACK_SIDEBAR = booleanPreferencesKey("tv_back_sidebar")
        val CH_BUTTONS_PAGE = booleanPreferencesKey("ch_buttons_page_scroll")

        val PARENTAL_ENABLED = booleanPreferencesKey("parental_enabled")
        val PARENTAL_PIN = stringPreferencesKey("parental_pin")
        val PARENTAL_LOCK_SETTINGS = booleanPreferencesKey("parental_lock_settings")
        val PARENTAL_LOCK_PLAYLISTS = booleanPreferencesKey("parental_lock_playlists")
        val HIDE_ADULT = booleanPreferencesKey("hide_adult_content")

        val SAVE_WATCH_HISTORY = booleanPreferencesKey("save_watch_history")
        val RECENT_LIMIT = intPreferencesKey("recent_channels_limit")
        val DOWNLOADER_CODE = stringPreferencesKey("downloader_code")
    }

    val settingsFlow: Flow<AppSettings> = context.tiviDeckPrefs.data.map { prefs ->
        AppSettings(
            autoStartOnBoot = prefs[Keys.AUTO_START_BOOT] ?: false,
            turnOnLastChannelOnStart = prefs[Keys.LAST_CHANNEL_START] ?: false,
            confirmExitOnBack = prefs[Keys.CONFIRM_EXIT_BACK] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            customUserAgent = prefs[Keys.USER_AGENT] ?: "RPGtv/1.0 (Android; IPTV)",
            udpProxyAddress = prefs[Keys.UDP_PROXY].orEmpty(),
            updatePlaylistsOnStart = prefs[Keys.UPDATE_PLAYLISTS_START] ?: false,
            playlistUpdateIntervalHours = prefs[Keys.PLAYLIST_INTERVAL_HOURS] ?: 24,
            syncVodEnabled = prefs[Keys.SYNC_VOD_ENABLED] ?: true,
            epgPastDays = prefs[Keys.EPG_PAST_DAYS] ?: 3,
            epgUpdateIntervalHours = prefs[Keys.EPG_INTERVAL_HOURS] ?: 12,
            updateEpgOnStart = prefs[Keys.UPDATE_EPG_START] ?: true,
            updateEpgOnPlaylistChange = prefs[Keys.UPDATE_EPG_ON_CHANGE] ?: true,
            epgTimeOffsetHours = prefs[Keys.EPG_OFFSET] ?: 0,
            accentPreset = AccentPreset.fromId(prefs[Keys.ACCENT] ?: AccentPreset.CYAN.id),
            sharperAppBackground = prefs[Keys.SHARPER_APP_BG] ?: true,
            showSportsOnHome = prefs[Keys.SHOW_SPORTS_ON_HOME] ?: true,
            pinLiveEventOnHome = prefs[Keys.PIN_LIVE_EVENT_HOME] ?: true,
            epgDensity = EpgDensity.fromId(prefs[Keys.EPG_DENSITY] ?: EpgDensity.STANDARD.id),
            tvGuideStartMode = TvGuideStartMode.fromId(prefs[Keys.TV_GUIDE_START_MODE] ?: TvGuideStartMode.NOW.id),
            tvGuidePreviewMode = TvGuidePreviewMode.fromId(prefs[Keys.PREVIEW_MODE] ?: TvGuidePreviewMode.MINI.id),
            previewFollowsCursorInGuide = prefs[Keys.PREVIEW_FOLLOWS_CURSOR] ?: true,
            showChannelLogos = prefs[Keys.SHOW_LOGOS] ?: true,
            showChannelNumbers = prefs[Keys.SHOW_NUMBERS] ?: true,
            showCatchupBadge = prefs[Keys.SHOW_CATCHUP] ?: true,
            twoLineProgramTitles = prefs[Keys.TWO_LINE_TITLES] ?: false,
            stayOnTvGuideOnSwitch = prefs[Keys.STAY_ON_GUIDE] ?: false,
            osdTimeoutSeconds = prefs[Keys.OSD_TIMEOUT] ?: 6,
            showPlayerClock = prefs[Keys.SHOW_PLAYER_CLOCK] ?: true,
            transparentOsd = prefs[Keys.TRANSPARENT_OSD] ?: true,
            uiFontScale = UiFontScale.fromId(prefs[Keys.FONT_SCALE] ?: UiFontScale.NORMAL.id),
            groupSortOrder = GroupSortOrder.fromId(prefs[Keys.GROUP_SORT] ?: GroupSortOrder.NAME_ASC.id),
            channelSortOrder = ChannelSortOrder.fromId(prefs[Keys.CHANNEL_SORT] ?: ChannelSortOrder.NUMBER.id),
            timeshiftEnabled = prefs[Keys.TIMESHIFT_ENABLED] ?: false,
            timeshiftLengthMinutes = prefs[Keys.TIMESHIFT_LENGTH_MIN] ?: 30,
            lowLatencyLive = prefs[Keys.LOW_LATENCY_LIVE] ?: false,
            bufferSizeMode = BufferSizeMode.fromId(prefs[Keys.BUFFER_SIZE] ?: BufferSizeMode.NORMAL.id),
            videoDecoderMode = DecoderMode.fromId(prefs[Keys.VIDEO_DECODER] ?: DecoderMode.HARDWARE.id),
            audioDecoderMode = DecoderMode.fromId(prefs[Keys.AUDIO_DECODER] ?: DecoderMode.HARDWARE.id),
            audioOutputMode = AudioOutputMode.fromId(prefs[Keys.AUDIO_OUTPUT_MODE] ?: AudioOutputMode.AUTO.id),
            audioPassthrough = prefs[Keys.AUDIO_PASSTHROUGH] ?: false,
            autoFrameRateMode = AutoFrameRateMode.fromId(prefs[Keys.AUTO_FRAME_RATE_MODE] ?: AutoFrameRateMode.OFF.id),
            subtitlePreferenceMode = SubtitlePreferenceMode.fromId(prefs[Keys.SUBTITLE_PREF_MODE] ?: SubtitlePreferenceMode.AUTO.id),
            subtitleSize = SubtitleSizePreset.fromId(prefs[Keys.SUBTITLE_SIZE] ?: SubtitleSizePreset.NORMAL.id),
            trailerAutoplayMode = TrailerAutoplayMode.fromId(prefs[Keys.TRAILER_AUTOPLAY] ?: TrailerAutoplayMode.OFF.id),
            tunnelledPlayback = prefs[Keys.TUNNELLED_PLAYBACK] ?: false,
            aspectRatioMode = AspectRatioMode.fromId(prefs[Keys.ASPECT_RATIO] ?: AspectRatioMode.FIT.id),
            autoReconnectOnError = prefs[Keys.AUTO_RECONNECT] ?: true,
            vodSeekStepSeconds = prefs[Keys.VOD_SEEK_STEP] ?: 15,
            hideScores = prefs[Keys.HIDE_SCORES] ?: false,
            sportsModePopups = prefs[Keys.SPORTS_POPUPS] ?: true,
            extraBufferMinutes = prefs[Keys.EXTRA_BUFFER] ?: 30,
            hideEventClock = prefs[Keys.HIDE_EVENT_CLOCK] ?: false,
            teamColoursMode = TeamColoursMode.fromId(prefs[Keys.TEAM_COLOURS_MODE] ?: TeamColoursMode.FULL.id),
            homeTeamOrder = HomeTeamOrder.fromId(prefs[Keys.HOME_TEAM_ORDER] ?: HomeTeamOrder.AUTO.id),
            eventCardStyle = EventCardStyle.fromId(prefs[Keys.EVENT_CARD_STYLE] ?: EventCardStyle.CLASSIC.id),
            sportsLayoutMode = SportsLayoutMode.fromId(prefs[Keys.SPORTS_LAYOUT_MODE] ?: SportsLayoutMode.ROWS.id),
            hiddenSportsCsv = prefs[Keys.HIDDEN_SPORTS_CSV].orEmpty(),
            hiddenLeaguesCsv = prefs[Keys.HIDDEN_LEAGUES_CSV].orEmpty(),
            myChannelsOnly = prefs[Keys.MY_CHANNELS_ONLY] ?: false,
            channelCountriesCsv = prefs[Keys.CHANNEL_COUNTRIES_CSV] ?: "AUTO",
            sportsChannelGroup = prefs[Keys.SPORTS_CHANNEL_GROUP].orEmpty(),
            preferredStreamVersion = StreamVersionPreference.fromId(prefs[Keys.PREFERRED_STREAM_VERSION] ?: StreamVersionPreference.BEST_PICTURE.id),
            includeHiddenCategoriesInSports = prefs[Keys.INCLUDE_HIDDEN_CATEGORIES_SPORTS] ?: false,
            askWhichChannelToPlay = prefs[Keys.ASK_WHICH_CHANNEL_TO_PLAY] ?: false,
            startAlertsEnabled = prefs[Keys.START_ALERTS_ENABLED] ?: true,
            startAlertMinutes = prefs[Keys.START_ALERT_MINUTES] ?: 15,
            forYouRowsConfig = prefs[Keys.FOR_YOU_ROWS_CONFIG] ?: "live_now,following,starting_soon,top_matchups,college,last_results",
            sportsModeEnabled = prefs[Keys.SPORTS_MODE_ENABLED] ?: false,
            otherScoresInPlayer = prefs[Keys.OTHER_SCORES_IN_PLAYER] ?: true,
            playerScoreTicker = prefs[Keys.PLAYER_SCORE_TICKER] ?: false,
            goalAlertsEnabled = prefs[Keys.GOAL_ALERTS_ENABLED] ?: true,
            scorePosition = OverlayCorner.fromId(prefs[Keys.SCORE_POSITION] ?: OverlayCorner.TOP_LEFT.id),
            goalAlertPosition = GoalAlertPosition.fromId(prefs[Keys.GOAL_ALERT_POSITION] ?: GoalAlertPosition.WITH_SCORES.id),
            finalResultsPosition = FinalResultPosition.fromId(prefs[Keys.FINAL_RESULTS_POSITION] ?: FinalResultPosition.TOP_RIGHT.id),
            alertDurationSeconds = prefs[Keys.ALERT_DURATION_SECONDS] ?: 6,
            autoSwitchOnStreamStop = SportsStreamFailoverMode.fromId(prefs[Keys.AUTO_SWITCH_ON_STREAM_STOP] ?: SportsStreamFailoverMode.OFF.id),
            okInTvGuideOpensFullScreen = prefs[Keys.OK_GUIDE_FULLSCREEN] ?: true,
            okInTvChannelsOpensFullScreen = prefs[Keys.OK_CHANNELS_FULLSCREEN] ?: true,
            remoteUpAction = RemoteButtonAction.fromId(prefs[Keys.REMOTE_UP].orEmpty(), RemoteButtonAction.NEXT_CHANNEL),
            remoteDownAction = RemoteButtonAction.fromId(prefs[Keys.REMOTE_DOWN].orEmpty(), RemoteButtonAction.PREV_CHANNEL),
            remoteLeftAction = RemoteButtonAction.fromId(prefs[Keys.REMOTE_LEFT].orEmpty(), RemoteButtonAction.SEEK_BACKWARD),
            remoteRightAction = RemoteButtonAction.fromId(prefs[Keys.REMOTE_RIGHT].orEmpty(), RemoteButtonAction.SEEK_FORWARD),
            remoteOkAction = RemoteButtonAction.fromId(prefs[Keys.REMOTE_OK].orEmpty(), RemoteButtonAction.SHOW_CONTROLS),
            tvBackToSidebar = prefs[Keys.TV_BACK_SIDEBAR] ?: true,
            chButtonsPageScroll = prefs[Keys.CH_BUTTONS_PAGE] ?: false,
            parentalEnabled = prefs[Keys.PARENTAL_ENABLED] ?: false,
            parentalPin = prefs[Keys.PARENTAL_PIN] ?: "0000",
            parentalLockSettings = prefs[Keys.PARENTAL_LOCK_SETTINGS] ?: false,
            parentalLockPlaylists = prefs[Keys.PARENTAL_LOCK_PLAYLISTS] ?: false,
            hideAdultContent = prefs[Keys.HIDE_ADULT] ?: true,
            saveWatchHistory = prefs[Keys.SAVE_WATCH_HISTORY] ?: true,
            recentChannelsLimit = prefs[Keys.RECENT_LIMIT] ?: 30,
            downloaderCode = prefs[Keys.DOWNLOADER_CODE].orEmpty()
        )
    }

    suspend fun updateBoolean(keyName: String, value: Boolean) {
        val key = when (keyName) {
            "auto_start_boot" -> Keys.AUTO_START_BOOT
            "last_channel_start" -> Keys.LAST_CHANNEL_START
            "confirm_exit_back" -> Keys.CONFIRM_EXIT_BACK
            "auto_check_updates" -> Keys.AUTO_CHECK_UPDATES
            "update_playlists_start" -> Keys.UPDATE_PLAYLISTS_START
            "sync_vod_enabled" -> Keys.SYNC_VOD_ENABLED
            "update_epg_start" -> Keys.UPDATE_EPG_START
            "update_epg_on_change" -> Keys.UPDATE_EPG_ON_CHANGE
            "sharper_app_background" -> Keys.SHARPER_APP_BG
            "show_sports_on_home" -> Keys.SHOW_SPORTS_ON_HOME
            "pin_live_event_home" -> Keys.PIN_LIVE_EVENT_HOME
            "preview_follows_cursor" -> Keys.PREVIEW_FOLLOWS_CURSOR
            "show_channel_logos" -> Keys.SHOW_LOGOS
            "show_channel_numbers" -> Keys.SHOW_NUMBERS
            "show_catchup_badge" -> Keys.SHOW_CATCHUP
            "two_line_program_titles" -> Keys.TWO_LINE_TITLES
            "stay_on_tv_guide" -> Keys.STAY_ON_GUIDE
            "show_player_clock" -> Keys.SHOW_PLAYER_CLOCK
            "transparent_osd" -> Keys.TRANSPARENT_OSD
            "timeshift_enabled" -> Keys.TIMESHIFT_ENABLED
            "low_latency_live" -> Keys.LOW_LATENCY_LIVE
            "audio_passthrough" -> Keys.AUDIO_PASSTHROUGH
            "tunnelled_playback" -> Keys.TUNNELLED_PLAYBACK
            "auto_reconnect_error" -> Keys.AUTO_RECONNECT
            "hide_scores" -> Keys.HIDE_SCORES
            "sports_mode_popups" -> Keys.SPORTS_POPUPS
            "hide_event_clock" -> Keys.HIDE_EVENT_CLOCK
            "my_channels_only" -> Keys.MY_CHANNELS_ONLY
            "include_hidden_categories_sports" -> Keys.INCLUDE_HIDDEN_CATEGORIES_SPORTS
            "ask_which_channel_to_play" -> Keys.ASK_WHICH_CHANNEL_TO_PLAY
            "start_alerts_enabled" -> Keys.START_ALERTS_ENABLED
            "sports_mode_enabled" -> Keys.SPORTS_MODE_ENABLED
            "other_scores_in_player" -> Keys.OTHER_SCORES_IN_PLAYER
            "player_score_ticker" -> Keys.PLAYER_SCORE_TICKER
            "goal_alerts_enabled" -> Keys.GOAL_ALERTS_ENABLED
            "ok_guide_fullscreen" -> Keys.OK_GUIDE_FULLSCREEN
            "ok_channels_fullscreen" -> Keys.OK_CHANNELS_FULLSCREEN
            "tv_back_sidebar" -> Keys.TV_BACK_SIDEBAR
            "ch_buttons_page_scroll" -> Keys.CH_BUTTONS_PAGE
            "parental_enabled" -> Keys.PARENTAL_ENABLED
            "parental_lock_settings" -> Keys.PARENTAL_LOCK_SETTINGS
            "parental_lock_playlists" -> Keys.PARENTAL_LOCK_PLAYLISTS
            "hide_adult_content" -> Keys.HIDE_ADULT
            "save_watch_history" -> Keys.SAVE_WATCH_HISTORY
            else -> return
        }
        context.tiviDeckPrefs.edit { it[key] = value }
    }

    suspend fun updateInt(keyName: String, value: Int) {
        val key = when (keyName) {
            "playlist_interval_hours" -> Keys.PLAYLIST_INTERVAL_HOURS
            "epg_past_days" -> Keys.EPG_PAST_DAYS
            "epg_interval_hours" -> Keys.EPG_INTERVAL_HOURS
            "epg_time_offset_hours" -> Keys.EPG_OFFSET
            "osd_timeout_seconds" -> Keys.OSD_TIMEOUT
            "timeshift_length_minutes" -> Keys.TIMESHIFT_LENGTH_MIN
            "vod_seek_step_seconds" -> Keys.VOD_SEEK_STEP
            "extra_buffer_minutes" -> Keys.EXTRA_BUFFER
            "start_alert_minutes" -> Keys.START_ALERT_MINUTES
            "alert_duration_seconds" -> Keys.ALERT_DURATION_SECONDS
            "recent_channels_limit" -> Keys.RECENT_LIMIT
            else -> return
        }
        context.tiviDeckPrefs.edit { it[key] = value }
    }

    suspend fun updateString(keyName: String, value: String) {
        val key = when (keyName) {
            "custom_user_agent" -> Keys.USER_AGENT
            "udp_proxy_address" -> Keys.UDP_PROXY
            "accent_preset" -> Keys.ACCENT
            "epg_density" -> Keys.EPG_DENSITY
            "tv_guide_start_mode" -> Keys.TV_GUIDE_START_MODE
            "tv_guide_preview_mode" -> Keys.PREVIEW_MODE
            "ui_font_scale" -> Keys.FONT_SCALE
            "group_sort_order" -> Keys.GROUP_SORT
            "channel_sort_order" -> Keys.CHANNEL_SORT
            "buffer_size_mode" -> Keys.BUFFER_SIZE
            "video_decoder_mode" -> Keys.VIDEO_DECODER
            "audio_decoder_mode" -> Keys.AUDIO_DECODER
            "audio_output_mode" -> Keys.AUDIO_OUTPUT_MODE
            "auto_frame_rate_mode" -> Keys.AUTO_FRAME_RATE_MODE
            "subtitle_preference_mode" -> Keys.SUBTITLE_PREF_MODE
            "subtitle_size_preset" -> Keys.SUBTITLE_SIZE
            "trailer_autoplay_mode" -> Keys.TRAILER_AUTOPLAY
            "aspect_ratio_mode" -> Keys.ASPECT_RATIO
            "team_colours_mode" -> Keys.TEAM_COLOURS_MODE
            "home_team_order" -> Keys.HOME_TEAM_ORDER
            "event_card_style" -> Keys.EVENT_CARD_STYLE
            "sports_layout_mode" -> Keys.SPORTS_LAYOUT_MODE
            "hidden_sports_csv" -> Keys.HIDDEN_SPORTS_CSV
            "hidden_leagues_csv" -> Keys.HIDDEN_LEAGUES_CSV
            "channel_countries_csv" -> Keys.CHANNEL_COUNTRIES_CSV
            "sports_channel_group" -> Keys.SPORTS_CHANNEL_GROUP
            "preferred_stream_version" -> Keys.PREFERRED_STREAM_VERSION
            "for_you_rows_config" -> Keys.FOR_YOU_ROWS_CONFIG
            "score_position" -> Keys.SCORE_POSITION
            "goal_alert_position" -> Keys.GOAL_ALERT_POSITION
            "final_results_position" -> Keys.FINAL_RESULTS_POSITION
            "auto_switch_on_stream_stop" -> Keys.AUTO_SWITCH_ON_STREAM_STOP
            "remote_up_action" -> Keys.REMOTE_UP
            "remote_down_action" -> Keys.REMOTE_DOWN
            "remote_left_action" -> Keys.REMOTE_LEFT
            "remote_right_action" -> Keys.REMOTE_RIGHT
            "remote_ok_action" -> Keys.REMOTE_OK
            "parental_pin" -> Keys.PARENTAL_PIN
            "downloader_code" -> Keys.DOWNLOADER_CODE
            else -> return
        }
        context.tiviDeckPrefs.edit { it[key] = value }
    }

    suspend fun resetToDefaults() {
        context.tiviDeckPrefs.edit { it.clear() }
    }

    // Convenience wrappers preserved for existing call sites
    suspend fun setAccentPreset(preset: AccentPreset) = updateString("accent_preset", preset.id)
    suspend fun setEpgDensity(density: EpgDensity) = updateString("epg_density", density.id)
    suspend fun setShowChannelLogos(show: Boolean) = updateBoolean("show_channel_logos", show)
    suspend fun setShowChannelNumbers(show: Boolean) = updateBoolean("show_channel_numbers", show)
    suspend fun setShowCatchupBadge(show: Boolean) = updateBoolean("show_catchup_badge", show)
    suspend fun setEpgTimeOffset(hours: Int) = updateInt("epg_time_offset_hours", hours.coerceIn(-12, 12))
    suspend fun setHideScores(hide: Boolean) = updateBoolean("hide_scores", hide)
    suspend fun setSportsModePopups(enabled: Boolean) = updateBoolean("sports_mode_popups", enabled)
    suspend fun setAspectRatio(mode: AspectRatioMode) = updateString("aspect_ratio_mode", mode.id)
    suspend fun setExtraBufferMinutes(minutes: Int) = updateInt("extra_buffer_minutes", minutes.coerceIn(0, 120))
    suspend fun setCustomUserAgent(ua: String) = updateString("custom_user_agent", ua.ifBlank { "RPGtv/1.0 (Android; IPTV)" })
    suspend fun setDownloaderCode(code: String) = updateString("downloader_code", code.filter(Char::isDigit).take(12))
}
