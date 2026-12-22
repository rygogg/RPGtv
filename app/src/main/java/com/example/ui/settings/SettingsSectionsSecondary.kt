package com.example.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AppSettings
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.local.RemoteButtonAction
import com.example.data.local.ScheduledRecordingEntity
import com.example.data.updater.AppUpdateInfo
import com.example.data.updater.GitHubUpdateChecker
import com.example.data.updater.UpdateInstallState
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.tvFocusRing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RemoteControlSettingsPane(
    settings: AppSettings,
    callbacks: SettingsCallbacks
) {
    val playerActions = listOf(
        RemoteButtonAction.NEXT_CHANNEL,
        RemoteButtonAction.PREV_CHANNEL,
        RemoteButtonAction.SHOW_CONTROLS,
        RemoteButtonAction.PLAY_PAUSE,
        RemoteButtonAction.SEEK_FORWARD,
        RemoteButtonAction.SEEK_BACKWARD,
        RemoteButtonAction.NONE
    )

    TiviSettingsGroupCard(title = "Player Remote Key Mapping") {
        TiviSettingsChoiceRow(
            title = "D-Pad Up (in Player)",
            subtitle = "Action when pressing Up while watching full-screen",
            options = playerActions,
            selected = settings.remoteUpAction,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("remote_up_action", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "D-Pad Down (in Player)",
            subtitle = "Action when pressing Down while watching full-screen",
            options = playerActions,
            selected = settings.remoteDownAction,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("remote_down_action", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "D-Pad Left (in Player)",
            subtitle = "Action when pressing Left while player controls are hidden",
            options = playerActions,
            selected = settings.remoteLeftAction,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("remote_left_action", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "D-Pad Right (in Player)",
            subtitle = "Action when pressing Right while player controls are hidden",
            options = playerActions,
            selected = settings.remoteRightAction,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("remote_right_action", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "OK / Center Button (in Player)",
            subtitle = "Action when pressing Select / Center during playback",
            options = listOf(
                RemoteButtonAction.SHOW_CONTROLS,
                RemoteButtonAction.PLAY_PAUSE,
                RemoteButtonAction.NEXT_CHANNEL
            ),
            selected = settings.remoteOkAction,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("remote_ok_action", it.id) }
        )
    }

    TiviSettingsGroupCard(title = "TV Guide & Navigation Remote") {
        TiviSettingsToggleRow(
            title = "OK in TV Guide opens full screen",
            subtitle = "On, OK on a channel in TV Guide opens it full screen; off, the first OK plays it in the preview.",
            checked = settings.okInTvGuideOpensFullScreen,
            onCheckedChange = { callbacks.onUpdateBoolean("ok_guide_fullscreen", it) }
        )
        TiviSettingsToggleRow(
            title = "OK in TV Channels Opens Full-Screen",
            subtitle = "On, OK on a channel in TV Channels opens it full screen; off, the first OK plays it behind the list.",
            checked = settings.okInTvChannelsOpensFullScreen,
            onCheckedChange = { callbacks.onUpdateBoolean("ok_channels_fullscreen", it) }
        )
        TiviSettingsToggleRow(
            title = "Back returns focus to Sidebar",
            subtitle = "Pressing Back inside any section jumps straight to the left menu",
            checked = settings.tvBackToSidebar,
            onCheckedChange = { callbacks.onUpdateBoolean("tv_back_sidebar", it) }
        )
        TiviSettingsToggleRow(
            title = "Use CH+ / CH- for page scrolling",
            subtitle = "Jump full pages in TV Guide instead of single rows",
            checked = settings.chButtonsPageScroll,
            onCheckedChange = { callbacks.onUpdateBoolean("ch_buttons_page_scroll", it) }
        )
    }

    TiviSettingsGroupCard(title = "Onn 4K Pro / Google TV Quick Reference") {
        Text(
            text = "• D-Pad Left / Right / Up / Down: Smooth focus navigation\n" +
                "• Back button: Close overlay or return to left Sidebar\n" +
                "• CH+ / CH- in Player: Instant channel or episode zapping\n" +
                "• Play/Pause button: Pause or resume stream & VOD playback",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ParentalControlsSettingsPane(
    settings: AppSettings,
    callbacks: SettingsCallbacks
) {
    var unlocked by remember(settings.parentalEnabled) { mutableStateOf(!settings.parentalEnabled) }
    var pinAttempt by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var newPinDraft by remember(settings.parentalPin) { mutableStateOf(settings.parentalPin) }

    if (settings.parentalEnabled && !unlocked) {
        TiviSettingsGroupCard(title = "Enter Parental PIN") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Parental Controls are protected. Enter your 4-digit PIN to modify these settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = pinAttempt,
                onValueChange = {
                    pinAttempt = it.filter(Char::isDigit).take(4)
                    pinError = null
                },
                label = { Text("4-Digit PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (pinError != null) {
                Text(pinError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    if (pinAttempt == settings.parentalPin) {
                        unlocked = true
                        pinAttempt = ""
                        pinError = null
                    } else {
                        pinError = "Incorrect PIN (default is 0000)"
                    }
                },
                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
            ) {
                Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Unlock Parental Settings")
            }
        }
        return
    }

    TiviSettingsGroupCard(title = "Parental Protection") {
        TiviSettingsToggleRow(
            title = "Enable Parental Controls",
            subtitle = "Require a 4-digit PIN to access protected sections and content",
            checked = settings.parentalEnabled,
            onCheckedChange = { callbacks.onUpdateBoolean("parental_enabled", it) }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newPinDraft,
                onValueChange = { newPinDraft = it.filter(Char::isDigit).take(4) },
                label = { Text("4-Digit PIN Code") },
                placeholder = { Text("0000") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (newPinDraft.length == 4) {
                        callbacks.onUpdateString("parental_pin", newPinDraft)
                    }
                },
                enabled = newPinDraft.length == 4,
                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
            ) {
                Text("Set PIN")
            }
        }
    }

    TiviSettingsGroupCard(title = "Content & Menu Restrictions") {
        TiviSettingsToggleRow(
            title = "Hide Adult / 18+ Categories",
            subtitle = "Automatically filter out XXX, Adult, and 18+ groups from Live TV & VOD",
            checked = settings.hideAdultContent,
            onCheckedChange = { callbacks.onUpdateBoolean("hide_adult_content", it) }
        )
        TiviSettingsToggleRow(
            title = "Require PIN for Settings",
            subtitle = "Protect Parental Controls & sensitive settings changes behind PIN",
            checked = settings.parentalLockSettings,
            onCheckedChange = { callbacks.onUpdateBoolean("parental_lock_settings", it) }
        )
        TiviSettingsToggleRow(
            title = "Require PIN for Playlists",
            subtitle = "Prevent unauthorized adding or deleting of IPTV playlists",
            checked = settings.parentalLockPlaylists,
            onCheckedChange = { callbacks.onUpdateBoolean("parental_lock_playlists", it) }
        )
    }
}

@Composable
fun OtherSettingsPane(
    settings: AppSettings,
    recordings: List<ScheduledRecordingEntity>,
    followedSports: List<FollowedSportsItemEntity>,
    callbacks: SettingsCallbacks
) {
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US) }

    TiviSettingsGroupCard(title = "Watch History & Recents") {
        TiviSettingsToggleRow(
            title = "Save Watch History",
            subtitle = "Track recently watched Live TV channels, Movies, and Series episodes",
            checked = settings.saveWatchHistory,
            onCheckedChange = { callbacks.onUpdateBoolean("save_watch_history", it) }
        )
        TiviSettingsChoiceRow(
            title = "Recent Channels Limit",
            subtitle = "Maximum channels shown in the Recent filter",
            options = listOf(10, 20, 30, 50),
            selected = settings.recentChannelsLimit,
            labelOf = { "$it" },
            onSelect = { callbacks.onUpdateInt("recent_channels_limit", it) }
        )
        TiviSettingsActionRow(
            title = "Clear Watch History",
            subtitle = "Reset recently watched channels and VOD resume positions",
            icon = Icons.Filled.History,
            isDestructive = true,
            onClick = callbacks.onClearWatchHistory
        )
    }

    TiviSettingsGroupCard(title = "Recording & Sports Rules (${recordings.size})") {
        TiviSettingsStepperRow(
            title = "Extra-Time Recording Buffer",
            subtitle = "Add extra minutes automatically for overtime or extra innings",
            valueText = "+${settings.extraBufferMinutes}m",
            onDecrement = { callbacks.onUpdateInt("extra_buffer_minutes", (settings.extraBufferMinutes - 15).coerceIn(0, 120)) },
            onIncrement = { callbacks.onUpdateInt("extra_buffer_minutes", (settings.extraBufferMinutes + 15).coerceIn(0, 120)) }
        )
        if (recordings.isEmpty()) {
            Text(
                text = "No scheduled match recordings yet. Select Record on any game in Sports Hub to schedule one.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            recordings.forEach { rec ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BroadcastSurfaceElevated.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${rec.leagueName} • ${rec.channelName} • +${rec.extraBufferMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (rec.isTeamRule) "Recurring Team Rule" else dateFmt.format(Date(rec.startTimeMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = LiveCrimson
                            )
                        }
                        IconButton(
                            onClick = { callbacks.onDeleteRecording(rec.id) },
                            modifier = Modifier.tvFocusRing(CircleShape)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete recording", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        if (followedSports.isNotEmpty()) {
            Text(
                text = "Followed Teams & Leagues: ${followedSports.joinToString(" • ") { it.name }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    TiviSettingsGroupCard(title = "Storage, Cache & Reset") {
        TiviSettingsActionRow(
            title = "Clear App Cache",
            subtitle = "Delete cached posters, thumbnails, and downloaded temporary APKs",
            icon = Icons.Filled.CleaningServices,
            onClick = callbacks.onClearAppCache
        )
        TiviSettingsActionRow(
            title = "Reset All Settings to Defaults",
            subtitle = "Restore every preference to factory defaults (keeps your playlists)",
            icon = Icons.Filled.RestartAlt,
            isDestructive = true,
            onClick = callbacks.onResetSettings
        )
    }
}

@Composable
fun AboutSettingsPane(
    settings: AppSettings,
    totalPlaylists: Int,
    totalChannels: Int,
    totalMovies: Int,
    totalSeries: Int,
    updateInfo: AppUpdateInfo?,
    updateInstallState: UpdateInstallState,
    isCheckingUpdates: Boolean,
    callbacks: SettingsCallbacks
) {
    var codeDraft by remember(settings.downloaderCode) { mutableStateOf(settings.downloaderCode) }
    val isDownloading = updateInstallState is UpdateInstallState.Downloading
    val readyApkPath = when (updateInstallState) {
        is UpdateInstallState.NeedsUnknownAppsPermission -> updateInstallState.apkPath
        is UpdateInstallState.ReadyToInstall -> updateInstallState.apkPath
        else -> null
    }

    TiviSettingsGroupCard(title = "RPGtv App Information") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "RPGtv v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Device: ${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Library: $totalPlaylists playlist(s) • $totalChannels live channels • $totalMovies movies • $totalSeries series",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    TiviSettingsGroupCard(title = "In-App Updates (${GitHubUpdateChecker.REPO_OWNER}/${GitHubUpdateChecker.REPO_NAME})") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        updateInfo?.isUpdateAvailable == true -> "New update ready: ${updateInfo.tagName}"
                        updateInfo != null -> "Up to date (${updateInfo.tagName})"
                        else -> "Checks GitHub Releases automatically on launch"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (updateInfo?.isUpdateAvailable == true) StadiumEmerald else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Works directly on Android phones and Onn 4K Pro without Downloader",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isCheckingUpdates || isDownloading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }

        when (updateInstallState) {
            is UpdateInstallState.Downloading -> {
                if (updateInstallState.progress >= 0f) {
                    LinearProgressIndicator(
                        progress = { updateInstallState.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = BroadcastObsidian
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Downloading RPGtv.apk... %.1f / %.1f MB (%d%%)",
                            updateInstallState.downloadedBytes / (1024f * 1024f),
                            updateInstallState.totalBytes / (1024f * 1024f),
                            (updateInstallState.progress * 100).toInt()
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = BroadcastObsidian
                    )
                }
            }
            is UpdateInstallState.NeedsUnknownAppsPermission -> {
                Text(
                    text = "APK downloaded. Enable 'Install unknown apps' for RPGtv once, then select Install Now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            is UpdateInstallState.ReadyToInstall -> {
                Text(
                    text = "APK ready to install.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StadiumEmerald
                )
            }
            is UpdateInstallState.Error -> {
                Text(
                    text = "Update error: ${updateInstallState.message}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            UpdateInstallState.Idle -> Unit
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (readyApkPath != null) {
                        callbacks.onRetryInstallDownloadedApk(readyApkPath)
                    } else {
                        callbacks.onDownloadAndInstallUpdate()
                    }
                },
                enabled = !isDownloading,
                modifier = Modifier
                    .weight(1f)
                    .tvFocusRing(RoundedCornerShape(24.dp))
                    .testTag("settings_install_update_btn")
            ) {
                Icon(
                    imageVector = if (readyApkPath != null) Icons.Filled.InstallMobile else Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        isDownloading -> "Downloading..."
                        readyApkPath != null -> "Install Now"
                        updateInfo?.isUpdateAvailable == true -> "Install ${updateInfo.tagName}"
                        else -> "Download & Install"
                    }
                )
            }
            OutlinedButton(
                onClick = callbacks.onCheckForUpdates,
                enabled = !isCheckingUpdates && !isDownloading,
                modifier = Modifier
                    .tvFocusRing(RoundedCornerShape(24.dp))
                    .testTag("settings_check_updates_btn")
            ) {
                Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Check")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = codeDraft,
                onValueChange = { codeDraft = it.filter(Char::isDigit).take(12) },
                label = { Text("Optional Backup Downloader Code") },
                placeholder = { Text("e.g., 482910") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_downloader_code_input")
            )
            OutlinedButton(
                onClick = { callbacks.onUpdateString("downloader_code", codeDraft) },
                modifier = Modifier
                    .tvFocusRing(RoundedCornerShape(24.dp))
                    .testTag("settings_save_code_btn")
            ) {
                Text("Save")
            }
        }
    }
}
