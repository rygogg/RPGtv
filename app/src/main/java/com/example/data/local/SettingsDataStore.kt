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
    FIT("fit", "Fit Screen"),
    FILL("fill", "Zoom / Fill"),
    RATIO_16_9("16_9", "16:9 Wide"),
    RATIO_4_3("4_3", "4:3 Classic");

    companion object {
        fun fromId(id: String): AspectRatioMode = entries.find { it.id == id } ?: FIT
    }
}

data class AppSettings(
    val accentPreset: AccentPreset = AccentPreset.CYAN,
    val epgDensity: EpgDensity = EpgDensity.STANDARD,
    val showChannelLogos: Boolean = true,
    val showChannelNumbers: Boolean = true,
    val showCatchupBadge: Boolean = true,
    val epgTimeOffsetHours: Int = 0,
    val hideScores: Boolean = false,
    val sportsModePopups: Boolean = true,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val extraBufferMinutes: Int = 30,
    val customUserAgent: String = "RPGtv/1.0 (Android; IPTV)",
    val downloaderCode: String = ""
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val ACCENT = stringPreferencesKey("accent_preset")
        val EPG_DENSITY = stringPreferencesKey("epg_density")
        val SHOW_LOGOS = booleanPreferencesKey("show_channel_logos")
        val SHOW_NUMBERS = booleanPreferencesKey("show_channel_numbers")
        val SHOW_CATCHUP = booleanPreferencesKey("show_catchup_badge")
        val EPG_OFFSET = intPreferencesKey("epg_time_offset_hours")
        val HIDE_SCORES = booleanPreferencesKey("hide_scores")
        val SPORTS_POPUPS = booleanPreferencesKey("sports_mode_popups")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio_mode")
        val EXTRA_BUFFER = intPreferencesKey("extra_buffer_minutes")
        val USER_AGENT = stringPreferencesKey("custom_user_agent")
        val DOWNLOADER_CODE = stringPreferencesKey("downloader_code")
    }

    val settingsFlow: Flow<AppSettings> = context.tiviDeckPrefs.data.map { prefs ->
        AppSettings(
            accentPreset = AccentPreset.fromId(prefs[Keys.ACCENT] ?: AccentPreset.CYAN.id),
            epgDensity = EpgDensity.fromId(prefs[Keys.EPG_DENSITY] ?: EpgDensity.STANDARD.id),
            showChannelLogos = prefs[Keys.SHOW_LOGOS] ?: true,
            showChannelNumbers = prefs[Keys.SHOW_NUMBERS] ?: true,
            showCatchupBadge = prefs[Keys.SHOW_CATCHUP] ?: true,
            epgTimeOffsetHours = prefs[Keys.EPG_OFFSET] ?: 0,
            hideScores = prefs[Keys.HIDE_SCORES] ?: false,
            sportsModePopups = prefs[Keys.SPORTS_POPUPS] ?: true,
            aspectRatioMode = AspectRatioMode.fromId(prefs[Keys.ASPECT_RATIO] ?: AspectRatioMode.FIT.id),
            extraBufferMinutes = prefs[Keys.EXTRA_BUFFER] ?: 30,
            customUserAgent = prefs[Keys.USER_AGENT] ?: "RPGtv/1.0 (Android; IPTV)",
            downloaderCode = prefs[Keys.DOWNLOADER_CODE].orEmpty()
        )
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.tiviDeckPrefs.edit { it[Keys.ACCENT] = preset.id }
    }

    suspend fun setEpgDensity(density: EpgDensity) {
        context.tiviDeckPrefs.edit { it[Keys.EPG_DENSITY] = density.id }
    }

    suspend fun setShowChannelLogos(show: Boolean) {
        context.tiviDeckPrefs.edit { it[Keys.SHOW_LOGOS] = show }
    }

    suspend fun setShowChannelNumbers(show: Boolean) {
        context.tiviDeckPrefs.edit { it[Keys.SHOW_NUMBERS] = show }
    }

    suspend fun setShowCatchupBadge(show: Boolean) {
        context.tiviDeckPrefs.edit { it[Keys.SHOW_CATCHUP] = show }
    }

    suspend fun setEpgTimeOffset(hours: Int) {
        context.tiviDeckPrefs.edit { it[Keys.EPG_OFFSET] = hours.coerceIn(-12, 12) }
    }

    suspend fun setHideScores(hide: Boolean) {
        context.tiviDeckPrefs.edit { it[Keys.HIDE_SCORES] = hide }
    }

    suspend fun setSportsModePopups(enabled: Boolean) {
        context.tiviDeckPrefs.edit { it[Keys.SPORTS_POPUPS] = enabled }
    }

    suspend fun setAspectRatio(mode: AspectRatioMode) {
        context.tiviDeckPrefs.edit { it[Keys.ASPECT_RATIO] = mode.id }
    }

    suspend fun setExtraBufferMinutes(minutes: Int) {
        context.tiviDeckPrefs.edit { it[Keys.EXTRA_BUFFER] = minutes.coerceIn(0, 120) }
    }

    suspend fun setCustomUserAgent(ua: String) {
        context.tiviDeckPrefs.edit { it[Keys.USER_AGENT] = ua.ifBlank { "RPGtv/1.0 (Android; IPTV)" } }
    }

    suspend fun setDownloaderCode(code: String) {
        context.tiviDeckPrefs.edit { it[Keys.DOWNLOADER_CODE] = code.filter(Char::isDigit).take(12) }
    }
}
