package com.example.ui.playlists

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.EpgSourceEntity
import com.example.data.local.PlaylistEntity
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AddPlaylistTab(val label: String) {
    M3U("M3U URL / Text"),
    XTREAM("Xtream Codes"),
    STALKER("Stalker Portal"),
    EPG("XMLTV EPG")
}

@Composable
fun PlaylistManagerScreen(
    playlists: List<PlaylistEntity>,
    epgSources: List<EpgSourceEntity>,
    isBusy: Boolean,
    onAddM3u: (name: String, urlOrContent: String, epgUrl: String) -> Unit,
    onAddXtream: (name: String, serverUrl: String, username: String, password: String) -> Unit,
    onAddStalker: (name: String, portalUrl: String, macAddress: String, epgUrl: String) -> Unit,
    onAddEpgSource: (name: String, epgUrl: String) -> Unit,
    onSyncEpgSource: (EpgSourceEntity) -> Unit,
    onToggleEpgSource: (EpgSourceEntity, Boolean) -> Unit,
    onDeleteEpgSource: (EpgSourceEntity) -> Unit,
    onSyncPlaylistEpg: (PlaylistEntity) -> Unit,
    onUpdatePlaylistEpgUrl: (PlaylistEntity, String) -> Unit,
    onLoadOpenDemo: () -> Unit,
    onRefreshPlaylist: (PlaylistEntity) -> Unit,
    onDeletePlaylist: (PlaylistEntity) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(AddPlaylistTab.M3U) }
    var name by remember { mutableStateOf("") }
    var m3uInput by remember { mutableStateOf("") }
    var epgInput by remember { mutableStateOf("") }
    var xtreamServer by remember { mutableStateOf("") }
    var xtreamUser by remember { mutableStateOf("") }
    var xtreamPass by remember { mutableStateOf("") }
    var stalkerUrl by remember { mutableStateOf("") }
    var stalkerMac by remember { mutableStateOf("00:1A:79:") }
    var manualEpgName by remember { mutableStateOf("") }
    var manualEpgUrl by remember { mutableStateOf("") }
    var editingPlaylistEpgId by remember { mutableStateOf<Long?>(null) }
    var editPlaylistEpgDraft by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("playlist_manager_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .tvFocusRing(CircleShape)
                            .testTag("playlist_manager_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Settings"
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PLAYLISTS & EPG SOURCES",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Add your M3U, Xtream Codes, Stalker playlists, or XMLTV EPG providers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isBusy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = "Syncing...",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Add Source Card
        item {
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
                    Text(
                        text = "Add Playlist or EPG Feed",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AddPlaylistTab.entries.forEach { tab ->
                            val isSelected = activeTab == tab
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .tvRemoteFocusable(
                                        shape = RoundedCornerShape(10.dp),
                                        selected = isSelected,
                                        onClick = { activeTab = tab }
                                    )
                                    .testTag("playlist_tab_${tab.name.lowercase(Locale.US)}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    when (activeTab) {
                        AddPlaylistTab.M3U -> {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Playlist Name") },
                                placeholder = { Text("e.g., Home IPTV") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth().testTag("m3u_name_input")
                            )
                            OutlinedTextField(
                                value = m3uInput,
                                onValueChange = { m3uInput = it },
                                label = { Text("M3U / M3U8 URL or Paste Raw #EXTM3U") },
                                placeholder = { Text("https://provider.example/playlist.m3u8") },
                                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth().testTag("m3u_url_input")
                            )
                            OutlinedTextField(
                                value = epgInput,
                                onValueChange = { epgInput = it },
                                label = { Text("Optional XMLTV EPG URL (.xml or .xml.gz)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (m3uInput.isNotBlank()) {
                                            onAddM3u(name.ifBlank { "M3U Playlist" }, m3uInput, epgInput)
                                            name = ""
                                            m3uInput = ""
                                            epgInput = ""
                                        }
                                    },
                                    enabled = !isBusy && m3uInput.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .tvFocusRing(RoundedCornerShape(24.dp))
                                        .testTag("add_m3u_submit_btn")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import M3U")
                                }
                                OutlinedButton(
                                    onClick = onLoadOpenDemo,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .tvFocusRing(RoundedCornerShape(24.dp))
                                        .testTag("load_demo_streams_btn")
                                ) {
                                    Icon(Icons.Filled.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open HLS Demo")
                                }
                            }
                        }

                        AddPlaylistTab.XTREAM -> {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Playlist Name") },
                                placeholder = { Text("e.g., Xtream Live") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = xtreamServer,
                                onValueChange = { xtreamServer = it },
                                label = { Text("Server URL") },
                                placeholder = { Text("http://server.example:8080") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth().testTag("xtream_server_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = xtreamUser,
                                    onValueChange = { xtreamUser = it },
                                    label = { Text("Username") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    modifier = Modifier.weight(1f).testTag("xtream_user_input")
                                )
                                OutlinedTextField(
                                    value = xtreamPass,
                                    onValueChange = { xtreamPass = it },
                                    label = { Text("Password") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    modifier = Modifier.weight(1f).testTag("xtream_pass_input")
                                )
                            }
                            Button(
                                onClick = {
                                    if (xtreamServer.isNotBlank() && xtreamUser.isNotBlank()) {
                                        onAddXtream(
                                            name.ifBlank { "Xtream Codes" },
                                            xtreamServer,
                                            xtreamUser,
                                            xtreamPass
                                        )
                                        name = ""
                                        xtreamServer = ""
                                        xtreamUser = ""
                                        xtreamPass = ""
                                    }
                                },
                                enabled = !isBusy && xtreamServer.isNotBlank() && xtreamUser.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusRing(RoundedCornerShape(24.dp))
                                    .testTag("add_xtream_submit_btn")
                            ) {
                                Icon(Icons.Filled.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Connect Xtream Codes")
                            }
                        }

                        AddPlaylistTab.STALKER -> {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Portal Name") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = stalkerUrl,
                                onValueChange = { stalkerUrl = it },
                                label = { Text("Portal URL") },
                                placeholder = { Text("http://portal.example/c/") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = stalkerMac,
                                onValueChange = { stalkerMac = it },
                                label = { Text("MAC Address") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (stalkerUrl.isNotBlank() && stalkerMac.isNotBlank()) {
                                        onAddStalker(name.ifBlank { "Stalker Portal" }, stalkerUrl, stalkerMac, epgInput)
                                        name = ""
                                        stalkerUrl = ""
                                    }
                                },
                                enabled = !isBusy && stalkerUrl.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusRing(RoundedCornerShape(24.dp))
                                    .testTag("add_stalker_submit_btn")
                            ) {
                                Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Stalker Portal")
                            }
                        }

                        AddPlaylistTab.EPG -> {
                            OutlinedTextField(
                                value = manualEpgName,
                                onValueChange = { manualEpgName = it },
                                label = { Text("EPG Provider Name (optional)") },
                                placeholder = { Text("e.g., Main XMLTV Guide") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier.fillMaxWidth().testTag("manual_epg_name_input")
                            )
                            OutlinedTextField(
                                value = manualEpgUrl,
                                onValueChange = { manualEpgUrl = it },
                                label = { Text("XMLTV EPG URL (.xml or .xml.gz)") },
                                placeholder = { Text("https://epg.example/guide.xml.gz") },
                                leadingIcon = { Icon(Icons.Filled.RssFeed, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                modifier = Modifier.fillMaxWidth().testTag("manual_epg_url_input")
                            )
                            Button(
                                onClick = {
                                    onAddEpgSource(manualEpgName.trim(), manualEpgUrl.trim())
                                    manualEpgName = ""
                                    manualEpgUrl = ""
                                },
                                enabled = !isBusy && manualEpgUrl.trim().startsWith("http", ignoreCase = true),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusRing(RoundedCornerShape(24.dp))
                                    .testTag("sync_epg_submit_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add & Sync EPG Provider")
                            }
                        }
                    }
                }
            }
        }

        // Loaded Playlists List
        item {
            Text(
                text = "ACTIVE PLAYLISTS (${playlists.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (playlists.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No playlists added yet. Add an M3U / Xtream playlist above or load Open HLS Demo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(playlists, key = { it.id }) { pl ->
                // Non-focusable card container so Refresh & Delete buttons are cleanly D-pad reachable without focus traps!
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BroadcastSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlaylistPlay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = StadiumEmerald.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = pl.type,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StadiumEmerald,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${pl.channelCount} live • ${pl.movieCount} movies • ${pl.seriesCount} series • ${dateFmt.format(Date(pl.lastUpdatedMs))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = pl.sourceUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "EPG: ${pl.epgUrl.ifBlank { "Not configured" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pl.epgUrl.isNotBlank()) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onRefreshPlaylist(pl) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("refresh_playlist_${pl.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { onDeletePlaylist(pl) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("delete_playlist_${pl.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete playlist",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Visible EPG Providers Section (Custom XMLTV + Playlist-linked EPG Providers)
        item {
            Text(
                text = "EPG PROVIDERS (${epgSources.size + playlists.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (epgSources.isEmpty() && playlists.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No EPG providers yet. Switch to the XMLTV EPG tab above to add one.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(epgSources, key = { "epg_custom_${it.id}" }) { src ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BroadcastSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (src.lastError.isNotBlank()) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .testTag("pm_epg_custom_${src.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RssFeed,
                            contentDescription = null,
                            tint = if (src.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = src.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (src.isEnabled) StadiumEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (src.isEnabled) "CUSTOM XMLTV" else "DISABLED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (src.isEnabled) StadiumEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                            Text(
                                text = if (src.lastSyncedMs > 0L) {
                                    "${src.programCount} programs • Synced ${dateFmt.format(Date(src.lastSyncedMs))}"
                                } else {
                                    "Not synced yet"
                                },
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
                            onCheckedChange = { onToggleEpgSource(src, it) },
                            modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                        )
                        IconButton(
                            onClick = { onSyncEpgSource(src) },
                            enabled = !isBusy && src.url.startsWith("http", ignoreCase = true),
                            modifier = Modifier.tvFocusRing(CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh ${src.name}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { onDeleteEpgSource(src) },
                            enabled = !isBusy,
                            modifier = Modifier.tvFocusRing(CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete ${src.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            items(playlists, key = { "epg_pl_${it.id}" }) { pl ->
                val hasHttpEpg = pl.epgUrl.startsWith("http", ignoreCase = true)
                val isEditing = editingPlaylistEpgId == pl.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BroadcastSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                        .testTag("pm_epg_playlist_${pl.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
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
                                tint = if (hasHttpEpg) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${pl.name} EPG",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (hasHttpEpg) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "${pl.type} EPG",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasHttpEpg) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (hasHttpEpg) pl.epgUrl else "No XMLTV EPG URL configured — tap Edit to assign one",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onSyncPlaylistEpg(pl) },
                                enabled = !isBusy && hasHttpEpg,
                                modifier = Modifier.tvFocusRing(CircleShape)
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
                                        editingPlaylistEpgId = null
                                    } else {
                                        editingPlaylistEpgId = pl.id
                                        editPlaylistEpgDraft = pl.epgUrl
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier.tvFocusRing(CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isEditing) Icons.Filled.Close else Icons.Filled.Edit,
                                    contentDescription = if (isEditing) "Cancel editing EPG URL" else "Edit EPG URL for ${pl.name}",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (isEditing) {
                            OutlinedTextField(
                                value = editPlaylistEpgDraft,
                                onValueChange = { editPlaylistEpgDraft = it },
                                label = { Text("Playlist XMLTV EPG URL (.xml or .xml.gz)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onUpdatePlaylistEpgUrl(pl, editPlaylistEpgDraft.trim())
                                        editingPlaylistEpgId = null
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save & Sync")
                                }
                                OutlinedButton(
                                    onClick = { editingPlaylistEpgId = null },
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
        item { Spacer(Modifier.height(16.dp)) }
    }
}
