package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.AspectRatioMode
import com.example.data.local.AudioOutputMode
import com.example.data.local.AutoFrameRateMode
import com.example.data.local.BufferSizeMode
import com.example.data.local.ChannelSortOrder
import com.example.data.local.DecoderMode
import com.example.data.local.EpgDensity
import com.example.data.local.EpgSourceEntity
import com.example.data.local.GroupSortOrder
import com.example.data.local.PlaylistEntity
import com.example.data.local.SubtitlePreferenceMode
import com.example.data.local.SubtitleSizePreset
import com.example.data.local.TrailerAutoplayMode
import com.example.data.local.TvGuidePreviewMode
import com.example.data.local.TvGuideStartMode
import com.example.data.local.UiFontScale
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SettingsCallbacks(
    val onUpdateBoolean: (String, Boolean) -> Unit,
    val onUpdateInt: (String, Int) -> Unit,
    val onUpdateString: (String, String) -> Unit,
    val onOpenPlaylists: () -> Unit,
    val onRefreshPlaylist: (PlaylistEntity) -> Unit,
    val onDeletePlaylist: (PlaylistEntity) -> Unit,
    val onRefreshAllPlaylistsVod: () -> Unit,
    val onSyncAllEpg: () -> Unit,
    val onAddEpgSource: (String, String) -> Unit,
    val onSyncEpgSource: (EpgSourceEntity) -> Unit,
    val onUpdateEpgSource: (EpgSourceEntity, String, String) -> Unit,
    val onToggleEpgSource: (EpgSourceEntity, Boolean) -> Unit,
    val onDeleteEpgSource: (EpgSourceEntity) -> Unit,
    val onSyncPlaylistEpg: (PlaylistEntity) -> Unit,
    val onUpdatePlaylistEpgUrl: (PlaylistEntity, String) -> Unit,
    val onClearEpgCache: () -> Unit,
    val onClearWatchHistory: () -> Unit,
    val onClearAppCache: () -> Unit,
    val onBackupSettings: () -> Unit,
    val onRestoreSettings: () -> Unit,
    val onResetSettings: () -> Unit,
    val onDeleteRecording: (Long) -> Unit,
    val onCheckForUpdates: () -> Unit,
    val onDownloadAndInstallUpdate: () -> Unit,
    val onRetryInstallDownloadedApk: (String) -> Unit
)

@Composable
fun GeneralSettingsPane(
    settings: AppSettings,
    callbacks: SettingsCallbacks
) {
    var uaDraft by remember(settings.customUserAgent) { mutableStateOf(settings.customUserAgent) }
    var udpDraft by remember(settings.udpProxyAddress) { mutableStateOf(settings.udpProxyAddress) }

    TiviSettingsGroupCard(title = "Startup & Behavior") {
        TiviSettingsToggleRow(
            title = "Auto-start app on boot",
            subtitle = "Launch RPGtv automatically when your TV device powers on",
            checked = settings.autoStartOnBoot,
            onCheckedChange = { callbacks.onUpdateBoolean("auto_start_boot", it) }
        )
        TiviSettingsToggleRow(
            title = "Turn on last channel on app start",
            subtitle = "Resume your most recently watched live channel right after launch",
            checked = settings.turnOnLastChannelOnStart,
            onCheckedChange = { callbacks.onUpdateBoolean("last_channel_start", it) }
        )
        TiviSettingsToggleRow(
            title = "Confirm exit by second press Back",
            subtitle = "Prevents accidental exit when pressing Back on your remote",
            checked = settings.confirmExitOnBack,
            onCheckedChange = { callbacks.onUpdateBoolean("confirm_exit_back", it) }
        )
        TiviSettingsToggleRow(
            title = "Auto-check GitHub updates on start",
            subtitle = "Notify automatically when a newer RPGtv APK release is available",
            checked = settings.autoCheckUpdates,
            onCheckedChange = { callbacks.onUpdateBoolean("auto_check_updates", it) }
        )
    }

    TiviSettingsGroupCard(title = "Network & User-Agent") {
        val uaPresets = listOf(
            "RPGtv/1.0 (Android; IPTV)" to "RPGtv Default",
            "TiviMate/4.7.0 (Linux; Android)" to "TiviMate",
            "VLC/3.0.20 LibVLC/3.0.20" to "VLC",
            "ExoPlayerLib/2.19.1" to "ExoPlayer"
        )
        TiviSettingsChoiceRow(
            title = "User-Agent Preset",
            subtitle = "Some IPTV providers require a specific player User-Agent",
            options = uaPresets,
            selected = uaPresets.firstOrNull { it.first == settings.customUserAgent } ?: uaPresets.first(),
            labelOf = { it.second },
            onSelect = { (ua, _) ->
                uaDraft = ua
                callbacks.onUpdateString("custom_user_agent", ua)
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = uaDraft,
                onValueChange = { uaDraft = it },
                label = { Text("Custom User-Agent") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { callbacks.onUpdateString("custom_user_agent", uaDraft.ifBlank { "RPGtv/1.0 (Android; IPTV)" }) },
                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
            ) {
                Text("Save")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = udpDraft,
                onValueChange = { udpDraft = it },
                label = { Text("UDP Proxy Address (optional)") },
                placeholder = { Text("192.168.1.1:4022") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { callbacks.onUpdateString("udp_proxy_address", udpDraft.trim()) },
                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
            ) {
                Text("Save")
            }
        }
    }

    TiviSettingsGroupCard(title = "Backup & Restore Data") {
        TiviSettingsActionRow(
            title = "Backup Settings Data",
            subtitle = "Save a local JSON snapshot of all RPGtv preferences",
            icon = Icons.Filled.Backup,
            onClick = callbacks.onBackupSettings
        )
        TiviSettingsActionRow(
            title = "Restore Settings Data",
            subtitle = "Reload your previously saved RPGtv preferences backup",
            icon = Icons.Filled.Restore,
            onClick = callbacks.onRestoreSettings
        )
    }
}

@Composable
fun PlaylistsSettingsPane(
    settings: AppSettings,
    playlists: List<PlaylistEntity>,
    isPlaylistBusy: Boolean,
    callbacks: SettingsCallbacks
) {
    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }

    TiviSettingsGroupCard(title = "Playlist Actions") {
        TiviSettingsActionRow(
            title = "Add / Manage Playlists",
            subtitle = "Add M3U URL, Xtream Codes login, or Stalker Portal",
            icon = Icons.Filled.Add,
            trailingText = "${playlists.size} active",
            onClick = callbacks.onOpenPlaylists,
            modifier = Modifier.testTag("settings_open_playlists_btn")
        )
        TiviSettingsActionRow(
            title = if (isPlaylistBusy) "Syncing Playlists & VOD..." else "Update All Playlists & VOD",
            subtitle = "Re-sync Live TV channels, Movies, and Series across all providers",
            icon = Icons.Filled.Refresh,
            onClick = { if (!isPlaylistBusy) callbacks.onRefreshAllPlaylistsVod() },
            modifier = Modifier.testTag("settings_update_all_playlists_btn")
        )
    }

    TiviSettingsGroupCard(title = "Active Playlists (${playlists.size})") {
        if (playlists.isEmpty()) {
            Text(
                text = "No playlists added yet. Select Add / Manage Playlists above to connect your IPTV provider.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            playlists.forEach { pl ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BroadcastSurfaceElevated.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlaylistPlay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = StadiumEmerald.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = pl.type,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StadiumEmerald,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${pl.channelCount} live • ${pl.movieCount} movies • ${pl.seriesCount} series • ${dateFmt.format(Date(pl.lastUpdatedMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { callbacks.onRefreshPlaylist(pl) },
                            enabled = !isPlaylistBusy,
                            modifier = Modifier.tvFocusRing(CircleShape)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh ${pl.name}", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { callbacks.onDeletePlaylist(pl) },
                            enabled = !isPlaylistBusy,
                            modifier = Modifier.tvFocusRing(CircleShape)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete ${pl.name}", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    TiviSettingsGroupCard(title = "Playlist Sync Schedule") {
        TiviSettingsToggleRow(
            title = "Update playlists on app start",
            subtitle = "Refresh channel and VOD lineups automatically when opening RPGtv",
            checked = settings.updatePlaylistsOnStart,
            onCheckedChange = { callbacks.onUpdateBoolean("update_playlists_start", it) }
        )
        TiviSettingsToggleRow(
            title = "Include Movies & Series VOD on sync",
            subtitle = "Import VOD movies and series catalogs alongside Live TV",
            checked = settings.syncVodEnabled,
            onCheckedChange = { callbacks.onUpdateBoolean("sync_vod_enabled", it) }
        )
        TiviSettingsChoiceRow(
            title = "Auto-Update Interval",
            subtitle = "How often to refresh playlists in the background",
            options = listOf(0, 4, 8, 12, 24, 48),
            selected = settings.playlistUpdateIntervalHours,
            labelOf = { if (it == 0) "Off" else "${it}h" },
            onSelect = { callbacks.onUpdateInt("playlist_interval_hours", it) }
        )
    }
}

@Composable
fun EpgSettingsPane(
    settings: AppSettings,
    playlists: List<PlaylistEntity>,
    epgSources: List<EpgSourceEntity>,
    epgProgramCount: Int,
    isPlaylistBusy: Boolean,
    callbacks: SettingsCallbacks
) {
    var manualEpgName by remember { mutableStateOf("") }
    var manualEpgUrl by remember { mutableStateOf("") }
    var editingCustomId by remember { mutableStateOf<Long?>(null) }
    var editCustomName by remember { mutableStateOf("") }
    var editCustomUrl by remember { mutableStateOf("") }
    var editingPlaylistId by remember { mutableStateOf<Long?>(null) }
    var editPlaylistUrl by remember { mutableStateOf("") }

    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
    val activeHttpFeedCount = remember(epgSources, playlists) {
        epgSources.count { it.isEnabled && it.url.startsWith("http", ignoreCase = true) } +
            playlists.count { it.epgUrl.startsWith("http", ignoreCase = true) }
    }
    val totalProvidersCount = epgSources.size + playlists.size

    TiviSettingsGroupCard(title = "EPG Providers ($totalProvidersCount)") {
        TiviSettingsActionRow(
            title = if (isPlaylistBusy) "Updating EPG Providers..." else "Update All EPG Providers Now",
            subtitle = "$epgProgramCount cached programs • $activeHttpFeedCount active XMLTV feed(s)",
            icon = Icons.Filled.Refresh,
            onClick = { if (!isPlaylistBusy) callbacks.onSyncAllEpg() },
            modifier = Modifier.testTag("settings_update_epg_now_btn")
        )

        if (totalProvidersCount == 0) {
            Text(
                text = "No EPG providers configured yet. Add a custom XMLTV EPG provider below or connect an IPTV playlist.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Custom / Standalone XMLTV EPG Providers
        epgSources.forEach { src ->
            val isEditing = editingCustomId == src.id
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BroadcastSurfaceElevated.copy(alpha = if (src.isEnabled) 0.58f else 0.3f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (src.lastError.isNotBlank()) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                    .testTag("epg_provider_custom_${src.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RssFeed,
                            contentDescription = null,
                            tint = if (src.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = src.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (src.isEnabled) StadiumEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (src.isEnabled) "CUSTOM XMLTV" else "DISABLED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (src.isEnabled) StadiumEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = src.url,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val syncSummary = if (src.lastSyncedMs > 0L) {
                                "${src.programCount} programs • Synced ${dateFmt.format(Date(src.lastSyncedMs))}"
                            } else {
                                "Not synced yet"
                            }
                            Text(
                                text = syncSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                            )
                            if (src.lastError.isNotBlank()) {
                                Text(
                                    text = "Error: ${src.lastError}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Switch(
                            checked = src.isEnabled,
                            onCheckedChange = { callbacks.onToggleEpgSource(src, it) },
                            modifier = Modifier
                                .tvFocusRing(RoundedCornerShape(24.dp))
                                .testTag("epg_provider_toggle_${src.id}")
                        )
                        IconButton(
                            onClick = { callbacks.onSyncEpgSource(src) },
                            enabled = !isPlaylistBusy && src.url.startsWith("http", ignoreCase = true),
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("epg_provider_sync_${src.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh ${src.name}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isEditing) {
                                    editingCustomId = null
                                } else {
                                    editingCustomId = src.id
                                    editCustomName = src.name
                                    editCustomUrl = src.url
                                }
                            },
                            enabled = !isPlaylistBusy,
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("epg_provider_edit_${src.id}")
                        ) {
                            Icon(
                                imageVector = if (isEditing) Icons.Filled.Close else Icons.Filled.Edit,
                                contentDescription = if (isEditing) "Cancel editing ${src.name}" else "Edit ${src.name}",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { callbacks.onDeleteEpgSource(src) },
                            enabled = !isPlaylistBusy,
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("epg_provider_delete_${src.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete ${src.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    if (isEditing) {
                        OutlinedTextField(
                            value = editCustomName,
                            onValueChange = { editCustomName = it },
                            label = { Text("Provider Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editCustomUrl,
                            onValueChange = { editCustomUrl = it },
                            label = { Text("XMLTV EPG URL (.xml or .xml.gz)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (editCustomUrl.trim().startsWith("http", ignoreCase = true)) {
                                        callbacks.onUpdateEpgSource(src, editCustomName, editCustomUrl.trim())
                                        editingCustomId = null
                                    }
                                },
                                enabled = !isPlaylistBusy && editCustomUrl.trim().startsWith("http", ignoreCase = true),
                                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save & Sync")
                            }
                            OutlinedButton(
                                onClick = { editingCustomId = null },
                                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                            ) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }

        // Playlist-linked EPG Providers (always visible for every playlist!)
        playlists.forEach { pl ->
            val hasHttpEpg = pl.epgUrl.startsWith("http", ignoreCase = true)
            val isEditing = editingPlaylistId == pl.id
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BroadcastSurfaceElevated.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                    .testTag("epg_provider_playlist_${pl.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlaylistPlay,
                            contentDescription = null,
                            tint = if (hasHttpEpg) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${pl.name} EPG",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (hasHttpEpg) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${pl.type} EPG",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasHttpEpg) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (hasHttpEpg) pl.epgUrl else "No XMLTV EPG URL configured — tap Edit to assign one",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasHttpEpg) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { callbacks.onSyncPlaylistEpg(pl) },
                            enabled = !isPlaylistBusy && hasHttpEpg,
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("epg_provider_playlist_sync_${pl.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh EPG for ${pl.name}",
                                tint = if (hasHttpEpg) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isEditing) {
                                    editingPlaylistId = null
                                } else {
                                    editingPlaylistId = pl.id
                                    editPlaylistUrl = pl.epgUrl
                                }
                            },
                            enabled = !isPlaylistBusy,
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("epg_provider_playlist_edit_${pl.id}")
                        ) {
                            Icon(
                                imageVector = if (isEditing) Icons.Filled.Close else Icons.Filled.Edit,
                                contentDescription = if (isEditing) "Cancel editing EPG URL for ${pl.name}" else "Edit EPG URL for ${pl.name}",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (isEditing) {
                        OutlinedTextField(
                            value = editPlaylistUrl,
                            onValueChange = { editPlaylistUrl = it },
                            label = { Text("Playlist XMLTV EPG URL (.xml or .xml.gz)") },
                            placeholder = { Text("https://provider.example/xmltv.php?...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    callbacks.onUpdatePlaylistEpgUrl(pl, editPlaylistUrl.trim())
                                    editingPlaylistId = null
                                },
                                enabled = !isPlaylistBusy,
                                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save & Sync")
                            }
                            OutlinedButton(
                                onClick = { editingPlaylistId = null },
                                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                            ) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }
    }

    TiviSettingsGroupCard(title = "Add EPG Provider") {
        OutlinedTextField(
            value = manualEpgName,
            onValueChange = { manualEpgName = it },
            label = { Text("Provider Name (optional)") },
            placeholder = { Text("e.g., US Sports XMLTV") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_add_epg_name_input")
        )
        OutlinedTextField(
            value = manualEpgUrl,
            onValueChange = { manualEpgUrl = it },
            label = { Text("XMLTV EPG URL (.xml or .xml.gz)") },
            placeholder = { Text("https://epg.example/guide.xml.gz") },
            leadingIcon = { Icon(Icons.Filled.RssFeed, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_add_epg_url_input")
        )
        Button(
            onClick = {
                if (manualEpgUrl.trim().startsWith("http", ignoreCase = true)) {
                    callbacks.onAddEpgSource(manualEpgName.trim(), manualEpgUrl.trim())
                    manualEpgName = ""
                    manualEpgUrl = ""
                }
            },
            enabled = !isPlaylistBusy && manualEpgUrl.trim().startsWith("http", ignoreCase = true),
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusRing(RoundedCornerShape(24.dp))
                .testTag("settings_add_epg_submit_btn")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add & Sync EPG Provider")
        }
    }

    TiviSettingsGroupCard(title = "EPG Schedule & Retention") {
        TiviSettingsChoiceRow(
            title = "Past Days to Keep EPG",
            subtitle = "Keep past guide entries for catch-up / archive playback",
            options = listOf(1, 3, 5, 7),
            selected = settings.epgPastDays,
            labelOf = { "$it Day${if (it > 1) "s" else ""}" },
            onSelect = { callbacks.onUpdateInt("epg_past_days", it) }
        )
        TiviSettingsChoiceRow(
            title = "Update Interval",
            subtitle = "How often to refresh XMLTV guide data",
            options = listOf(4, 8, 12, 24),
            selected = settings.epgUpdateIntervalHours,
            labelOf = { "${it} Hours" },
            onSelect = { callbacks.onUpdateInt("epg_interval_hours", it) }
        )
        TiviSettingsToggleRow(
            title = "Update EPG on app start",
            subtitle = "Fetch latest TV guide schedule automatically on startup",
            checked = settings.updateEpgOnStart,
            onCheckedChange = { callbacks.onUpdateBoolean("update_epg_start", it) }
        )
        TiviSettingsToggleRow(
            title = "Update EPG on playlist change",
            subtitle = "Automatically sync XMLTV data after adding or refreshing a playlist",
            checked = settings.updateEpgOnPlaylistChange,
            onCheckedChange = { callbacks.onUpdateBoolean("update_epg_on_change", it) }
        )
        TiviSettingsStepperRow(
            title = "EPG Time Offset",
            subtitle = "Shift guide timestamps if your provider uses a different timezone",
            valueText = "${if (settings.epgTimeOffsetHours >= 0) "+" else ""}${settings.epgTimeOffsetHours}h",
            onDecrement = { callbacks.onUpdateInt("epg_time_offset_hours", (settings.epgTimeOffsetHours - 1).coerceIn(-12, 12)) },
            onIncrement = { callbacks.onUpdateInt("epg_time_offset_hours", (settings.epgTimeOffsetHours + 1).coerceIn(-12, 12)) }
        )
        TiviSettingsActionRow(
            title = "Clear EPG Cache",
            subtitle = "Remove all locally stored TV guide programs",
            icon = Icons.Filled.DeleteSweep,
            isDestructive = true,
            onClick = callbacks.onClearEpgCache
        )
    }
}

@Composable
fun AppearanceSettingsPane(
    settings: AppSettings,
    callbacks: SettingsCallbacks
) {
    TiviSettingsGroupCard(title = "Theme & Accent Color") {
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
                        .height(52.dp)
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(10.dp),
                            selected = selected,
                            onClick = { callbacks.onUpdateString("accent_preset", preset.id) }
                        )
                        .testTag("accent_preset_${preset.id}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(preset.primary)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = preset.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        TiviSettingsChoiceRow(
            title = "Font Size",
            subtitle = "Adjust text legibility for 10-foot TV viewing",
            options = UiFontScale.entries,
            selected = settings.uiFontScale,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("ui_font_scale", it.id) }
        )
        TiviSettingsToggleRow(
            title = "Sharper App Background",
            subtitle = "Sharper theme pictures on a big TV, though a slower device may stutter a little more.",
            checked = settings.sharperAppBackground,
            onCheckedChange = { callbacks.onUpdateBoolean("sharper_app_background", it) }
        )
    }

    TiviSettingsGroupCard(title = "TV Guide Layout") {
        TiviSettingsChoiceRow(
            title = "TV Guide starts at now",
            subtitle = "Earlier programs let Left in TV Guide go back through the last hours, to play them from catch-up.",
            options = TvGuideStartMode.entries,
            selected = settings.tvGuideStartMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("tv_guide_start_mode", it.id) }
        )
        TiviSettingsToggleRow(
            title = "Preview follows the cursor in TV Guide",
            subtitle = "On, the preview switches to the channel you highlight; off, it keeps the current channel.",
            checked = settings.previewFollowsCursorInGuide,
            onCheckedChange = { callbacks.onUpdateBoolean("preview_follows_cursor", it) }
        )
        TiviSettingsChoiceRow(
            title = "EPG Row Density",
            subtitle = "Choose how many channels fit on screen at once",
            options = EpgDensity.entries,
            selected = settings.epgDensity,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("epg_density", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "TV Guide Preview",
            subtitle = "Display channel preview banner while browsing the guide",
            options = TvGuidePreviewMode.entries,
            selected = settings.tvGuidePreviewMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("tv_guide_preview_mode", it.id) }
        )
        TiviSettingsToggleRow(
            title = "Show Channel Logos",
            subtitle = "Display station icons in the channel column",
            checked = settings.showChannelLogos,
            onCheckedChange = { callbacks.onUpdateBoolean("show_channel_logos", it) }
        )
        TiviSettingsToggleRow(
            title = "Show Channel Numbers",
            subtitle = "Display numeric channel IDs beside each channel",
            checked = settings.showChannelNumbers,
            onCheckedChange = { callbacks.onUpdateBoolean("show_channel_numbers", it) }
        )
        TiviSettingsToggleRow(
            title = "Show Catch-Up Badges",
            subtitle = "Highlight channels with timeshift & archive replay",
            checked = settings.showCatchupBadge,
            onCheckedChange = { callbacks.onUpdateBoolean("show_catchup_badge", it) }
        )
        TiviSettingsToggleRow(
            title = "Two-Line Program Titles",
            subtitle = "Wrap longer program titles onto two lines in TV Guide",
            checked = settings.twoLineProgramTitles,
            onCheckedChange = { callbacks.onUpdateBoolean("two_line_program_titles", it) }
        )
        TiviSettingsToggleRow(
            title = "Stay on TV Guide when switching channels",
            subtitle = "Require a second OK press to expand into full-screen video",
            checked = settings.stayOnTvGuideOnSwitch,
            onCheckedChange = { callbacks.onUpdateBoolean("stay_on_tv_guide", it) }
        )
    }

    TiviSettingsGroupCard(title = "Player Overlay & Sorting") {
        TiviSettingsChoiceRow(
            title = "Player Info Panel Timeout",
            subtitle = "Seconds before on-screen player controls auto-hide",
            options = listOf(3, 6, 10, 15),
            selected = settings.osdTimeoutSeconds,
            labelOf = { "${it}s" },
            onSelect = { callbacks.onUpdateInt("osd_timeout_seconds", it) }
        )
        TiviSettingsToggleRow(
            title = "Show Clock in Player",
            subtitle = "Display current time in the top-right player bar",
            checked = settings.showPlayerClock,
            onCheckedChange = { callbacks.onUpdateBoolean("show_player_clock", it) }
        )
        TiviSettingsToggleRow(
            title = "Transparent Player Panels",
            subtitle = "Use sleek translucent gradients instead of solid dark bars",
            checked = settings.transparentOsd,
            onCheckedChange = { callbacks.onUpdateBoolean("transparent_osd", it) }
        )
        TiviSettingsChoiceRow(
            title = "Groups Sorting",
            subtitle = "Default order for channel groups in TV Guide",
            options = GroupSortOrder.entries,
            selected = settings.groupSortOrder,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("group_sort_order", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "Channels Sorting",
            subtitle = "Default order for channels inside each category",
            options = ChannelSortOrder.entries,
            selected = settings.channelSortOrder,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("channel_sort_order", it.id) }
        )
    }

    TiviSettingsGroupCard(title = "Home Screen Sports") {
        TiviSettingsToggleRow(
            title = "Show Sports row on Home",
            subtitle = "Display live and upcoming games right on the Discover Home screen",
            checked = settings.showSportsOnHome,
            onCheckedChange = { callbacks.onUpdateBoolean("show_sports_on_home", it) }
        )
        TiviSettingsToggleRow(
            title = "Pin live event on Home",
            subtitle = "Pin a featured live match card at the top of Discover when games are live",
            checked = settings.pinLiveEventOnHome,
            onCheckedChange = { callbacks.onUpdateBoolean("pin_live_event_home", it) }
        )
    }
}

@Composable
fun PlaybackSettingsPane(
    settings: AppSettings,
    callbacks: SettingsCallbacks
) {
    TiviSettingsGroupCard(title = "Timeshift & Live Streaming") {
        TiviSettingsToggleRow(
            title = "Timeshift",
            subtitle = "Pause and rewind live channels; the channel being watched is saved to the device.",
            checked = settings.timeshiftEnabled,
            onCheckedChange = { callbacks.onUpdateBoolean("timeshift_enabled", it) }
        )
        AnimatedVisibility(
            visible = settings.timeshiftEnabled,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BroadcastObsidian.copy(alpha = 0.72f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    TiviSettingsChoiceRow(
                        title = "Timeshift Length",
                        subtitle = "Maximum live rewind window stored on this device",
                        options = listOf(15, 30, 60, 90, 120, 180),
                        selected = settings.timeshiftLengthMinutes,
                        labelOf = { "${it} min" },
                        onSelect = { callbacks.onUpdateInt("timeshift_length_minutes", it) }
                    )
                }
            }
        }
        TiviSettingsToggleRow(
            title = "Low latency live",
            subtitle = "Keeps live channels closer to the broadcast, good for sport, but a weak connection stutters more.",
            checked = settings.lowLatencyLive,
            onCheckedChange = { callbacks.onUpdateBoolean("low_latency_live", it) }
        )
    }

    TiviSettingsGroupCard(title = "ExoPlayer Engine & Buffering") {
        TiviSettingsChoiceRow(
            title = "Buffer Size",
            subtitle = "Larger buffers reduce stuttering on unstable IPTV streams",
            options = BufferSizeMode.entries,
            selected = settings.bufferSizeMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("buffer_size_mode", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "Auto frame rate",
            subtitle = "Smoother sport and films at 25 or 50 frames per second, but on some TVs the screen goes black for a moment when the channel is changed.",
            options = AutoFrameRateMode.entries,
            selected = settings.autoFrameRateMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("auto_frame_rate_mode", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "Video Decoder",
            subtitle = "Hardware decoding is fastest on Onn 4K Pro & phones",
            options = DecoderMode.entries,
            selected = settings.videoDecoderMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("video_decoder_mode", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "Audio Decoder",
            subtitle = "Switch to Software if certain channels lack audio",
            options = DecoderMode.entries,
            selected = settings.audioDecoderMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("audio_decoder_mode", it.id) }
        )
        TiviSettingsToggleRow(
            title = "Tunnelled Playback",
            subtitle = "Hardware audio/video synchronization for 4K HDR TVs",
            checked = settings.tunnelledPlayback,
            onCheckedChange = { callbacks.onUpdateBoolean("tunnelled_playback", it) }
        )
        TiviSettingsToggleRow(
            title = "Auto-Reconnect on Stream Error",
            subtitle = "Automatically retry live streams if the server drops connection",
            checked = settings.autoReconnectOnError,
            onCheckedChange = { callbacks.onUpdateBoolean("auto_reconnect_error", it) }
        )
    }

    TiviSettingsGroupCard(title = "Audio & Subtitles") {
        TiviSettingsChoiceRow(
            title = "Stereo or Surround",
            subtitle = "Stereo suits built-in speakers and headphones, surround a sound system.",
            options = AudioOutputMode.entries,
            selected = settings.audioOutputMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("audio_output_mode", it.id) }
        )
        TiviSettingsToggleRow(
            title = "Audio Passthrough",
            subtitle = "Pass Dolby/AC3/DTS bitstreams directly to your AV receiver or soundbar",
            checked = settings.audioPassthrough,
            onCheckedChange = { callbacks.onUpdateBoolean("audio_passthrough", it) }
        )
        TiviSettingsChoiceRow(
            title = "Subtitles",
            subtitle = "Auto turns on in the system's language when a film or channel has them, Foreign audio when the audio is in another language, Forced only just for foreign speech and signs in films and episodes. On demand only when they are picked.",
            options = SubtitlePreferenceMode.entries,
            selected = settings.subtitlePreferenceMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("subtitle_preference_mode", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "Subtitle Size",
            subtitle = "How big subtitles are on this screen.",
            options = SubtitleSizePreset.entries,
            selected = settings.subtitleSize,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("subtitle_size_preset", it.id) }
        )
    }

    TiviSettingsGroupCard(title = "Display, Trailers & Sports Overlay") {
        TiviSettingsChoiceRow(
            title = "Play Trailers Automatically",
            subtitle = "A movie or series page plays its trailer by itself, never on mobile data.",
            options = TrailerAutoplayMode.entries,
            selected = settings.trailerAutoplayMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("trailer_autoplay_mode", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "Default Display Mode / Aspect Ratio",
            subtitle = "Video scaling mode applied when opening any stream",
            options = AspectRatioMode.entries,
            selected = settings.aspectRatioMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("aspect_ratio_mode", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "VOD Seek Step",
            subtitle = "Seconds jumped when pressing Rewind / Fast Forward",
            options = listOf(10, 15, 30, 60),
            selected = settings.vodSeekStepSeconds,
            labelOf = { "${it}s" },
            onSelect = { callbacks.onUpdateInt("vod_seek_step_seconds", it) }
        )
        TiviSettingsToggleRow(
            title = "Sports Mode Live Score Popups",
            subtitle = "Display live score updates while watching Live TV",
            checked = settings.sportsModePopups,
            onCheckedChange = { callbacks.onUpdateBoolean("sports_mode_popups", it) }
        )
        TiviSettingsToggleRow(
            title = "Hide Scores (Spoiler Shield)",
            subtitle = "Mask live & final scores until explicitly revealed",
            checked = settings.hideScores,
            onCheckedChange = { callbacks.onUpdateBoolean("hide_scores", it) }
        )
    }
}
