package com.example.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AppSettings
import com.example.data.local.AspectRatioMode
import com.example.data.local.EpgDensity
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.local.ScheduledRecordingEntity
import com.example.data.updater.AppUpdateInfo
import com.example.data.updater.GitHubUpdateChecker
import com.example.data.updater.UpdateInstallState
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    recordings: List<ScheduledRecordingEntity>,
    followedSports: List<FollowedSportsItemEntity>,
    onSelectAccent: (AccentPreset) -> Unit,
    onSelectEpgDensity: (EpgDensity) -> Unit,
    onToggleShowLogos: (Boolean) -> Unit,
    onToggleShowNumbers: (Boolean) -> Unit,
    onToggleShowCatchup: (Boolean) -> Unit,
    onChangeEpgOffset: (Int) -> Unit,
    onToggleHideScores: () -> Unit,
    onToggleSportsPopups: (Boolean) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onChangeExtraBuffer: (Int) -> Unit,
    onDeleteRecording: (Long) -> Unit,
    onOpenPlaylists: () -> Unit,
    updateInfo: AppUpdateInfo?,
    updateInstallState: UpdateInstallState,
    isCheckingUpdates: Boolean,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onRetryInstallDownloadedApk: (String) -> Unit,
    onSaveDownloaderCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US) }
    var codeDraft by remember(settings.downloaderCode) { mutableStateOf(settings.downloaderCode) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("APPEARANCE, EPG & SPORTS SETTINGS", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Customize TV Guide density, accent color, playback defaults, spoiler shield, playlists, and recording rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onOpenPlaylists,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusRing(RoundedCornerShape(24.dp))
                        .testTag("settings_open_playlists_btn")
                ) {
                    Icon(Icons.Filled.PlaylistPlay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Manage Playlists & XMLTV EPG Sources")
                }
            }
        }

        // App Updates (GitHub Releases: rygogg/RPGtv — Direct In-App Update for Phone & Google TV)
        item {
            val isDownloading = updateInstallState is UpdateInstallState.Downloading
            val readyApkPath = when (updateInstallState) {
                is UpdateInstallState.NeedsUnknownAppsPermission -> updateInstallState.apkPath
                is UpdateInstallState.ReadyToInstall -> updateInstallState.apkPath
                else -> null
            }

            SettingsCard(title = "App Updates (GitHub: ${GitHubUpdateChecker.REPO_OWNER}/${GitHubUpdateChecker.REPO_NAME})") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Installed Version: v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = when {
                                updateInfo?.isUpdateAvailable == true -> "New update ready: ${updateInfo.tagName}"
                                updateInfo != null -> "Up to date (${updateInfo.tagName})"
                                else -> "Checks rygogg/RPGtv Releases automatically on launch"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateInfo?.isUpdateAvailable == true) StadiumEmerald else MaterialTheme.colorScheme.onSurfaceVariant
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
                                onRetryInstallDownloadedApk(readyApkPath)
                            } else {
                                onDownloadAndInstallUpdate()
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
                        onClick = onCheckForUpdates,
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
                        modifier = Modifier.weight(1f).testTag("settings_downloader_code_input")
                    )
                    OutlinedButton(
                        onClick = { onSaveDownloaderCode(codeDraft) },
                        modifier = Modifier
                            .tvFocusRing(RoundedCornerShape(24.dp))
                            .testTag("settings_save_code_btn")
                    ) {
                        Text("Save")
                    }
                }
            }
        }

        // Accent Theme Presets
        item {
            SettingsCard(title = "TiviMate Accent Theme") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = settings.accentPreset == preset
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) preset.container else BroadcastObsidian,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .tvRemoteFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = selected,
                                    onClick = { onSelectAccent(preset) }
                                )
                                .testTag("accent_preset_${preset.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(preset.primary)
                                )
                            }
                        }
                    }
                }
            }
        }

        // EPG Customization
        item {
            SettingsCard(title = "Electronic Program Guide (EPG)") {
                Text("Row Density", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EpgDensity.entries.forEach { d ->
                        FilterChip(
                            selected = settings.epgDensity == d,
                            onClick = { onSelectEpgDensity(d) },
                            label = { Text(d.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsToggleRow(
                    title = "Show Channel Logos",
                    subtitle = "Display station icons in EPG left rail",
                    checked = settings.showChannelLogos,
                    onCheckedChange = onToggleShowLogos
                )
                SettingsToggleRow(
                    title = "Show Channel Numbers",
                    subtitle = "Display numeric channel IDs for remote entry",
                    checked = settings.showChannelNumbers,
                    onCheckedChange = onToggleShowNumbers
                )
                SettingsToggleRow(
                    title = "Show Catch-Up Archive Badges",
                    subtitle = "Highlight channels with timeshift & past program replay",
                    checked = settings.showCatchupBadge,
                    onCheckedChange = onToggleShowCatchup
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("EPG Time Offset", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Shift guide timestamps (${if (settings.epgTimeOffsetHours >= 0) "+" else ""}${settings.epgTimeOffsetHours}h)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onChangeEpgOffset(settings.epgTimeOffsetHours - 1) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease offset")
                        }
                        Text("${settings.epgTimeOffsetHours}h", style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { onChangeEpgOffset(settings.epgTimeOffsetHours + 1) }) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase offset")
                        }
                    }
                }
            }
        }

        // Sports Hub & Player Settings
        item {
            SettingsCard(title = "Sports Hub & Playback") {
                SettingsToggleRow(
                    title = "Hide Scores (Spoiler Protection)",
                    subtitle = "Mask live & final scores until tapped to reveal",
                    checked = settings.hideScores,
                    onCheckedChange = { onToggleHideScores() }
                )
                SettingsToggleRow(
                    title = "Sports Mode Live Score Popups",
                    subtitle = "Show live score update cards over video playback",
                    checked = settings.sportsModePopups,
                    onCheckedChange = onToggleSportsPopups
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Extra-Time Recording Buffer", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Adds +${settings.extraBufferMinutes} min for overtime / extra innings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onChangeExtraBuffer(settings.extraBufferMinutes - 15) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease buffer")
                        }
                        Text("${settings.extraBufferMinutes}m", style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { onChangeExtraBuffer(settings.extraBufferMinutes + 15) }) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase buffer")
                        }
                    }
                }

                Text("Default Aspect Ratio", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AspectRatioMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.aspectRatioMode == mode,
                            onClick = { onSelectAspectRatio(mode) },
                            label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Scheduled Recordings & Team Rules
        item {
            Text(
                text = "SCHEDULED RECORDINGS & TEAM RULES (${recordings.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (recordings.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BroadcastSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No scheduled match recordings yet. Tap the red Record icon on any game or inside Match Centre to schedule a match or team rule.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(recordings, key = { it.id }) { rec ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BroadcastSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${rec.leagueName} • ${rec.channelName} • +${rec.extraBufferMinutes}m buffer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (rec.isTeamRule) "Recurring Team Rule" else dateFmt.format(Date(rec.startTimeMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = LiveCrimson
                            )
                        }
                        IconButton(onClick = { onDeleteRecording(rec.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete recording", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "FOLLOWED TEAMS & COMPETITIONS (${followedSports.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BroadcastSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (followedSports.isEmpty()) {
                        "Star any team or league in the Sports Hub to prioritize its live & upcoming games."
                    } else {
                        followedSports.joinToString("  •  ") { it.name }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BroadcastSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
