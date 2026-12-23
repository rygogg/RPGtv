package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.EpgSourceEntity
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.local.GroupCount
import com.example.data.local.PlaylistEntity
import com.example.data.local.ScheduledRecordingEntity
import com.example.data.updater.AppUpdateInfo
import com.example.data.updater.UpdateInstallState
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable

/**
 * Authentic TiviMate-style Settings screen:
 * - On TV / tablets (>= 700dp): Dual-pane Master-Detail (Left = 9 Settings Categories, Right = Active Pane)
 *   where D-pad Up/Down previews each section instantly and D-pad Right jumps into settings options.
 * - On phones (< 700dp): Clean 9-section Category Menu with drill-down detail & Back navigation.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    playlists: List<PlaylistEntity>,
    epgSources: List<EpgSourceEntity>,
    groupCounts: List<GroupCount>,
    totalChannels: Int,
    totalMovies: Int,
    totalSeries: Int,
    epgProgramCount: Int,
    isPlaylistBusy: Boolean,
    recordings: List<ScheduledRecordingEntity>,
    followedSports: List<FollowedSportsItemEntity>,
    updateInfo: AppUpdateInfo?,
    updateInstallState: UpdateInstallState,
    isCheckingUpdates: Boolean,
    callbacks: SettingsCallbacks,
    initialSection: TiviSettingsSection? = null,
    onConsumedInitialSection: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedSectionName by rememberSaveable { mutableStateOf(initialSection?.name ?: TiviSettingsSection.GENERAL.name) }
    var compactInDetail by rememberSaveable { mutableStateOf(initialSection != null) }

    LaunchedEffect(initialSection) {
        if (initialSection != null) {
            selectedSectionName = initialSection.name
            compactInDetail = true
            onConsumedInitialSection()
        }
    }

    val activeSection = runCatching { TiviSettingsSection.valueOf(selectedSectionName) }
        .getOrDefault(TiviSettingsSection.GENERAL)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("settings_screen")
    ) {
        val useMasterDetail = maxWidth >= 700.dp

        if (useMasterDetail) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Category Rail (TiviMate signature!)
                LazyColumn(
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight()
                        .background(BroadcastNavy.copy(alpha = 0.72f))
                        .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        .focusGroup()
                        .testTag("settings_category_rail"),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                            Text(
                                text = "SETTINGS",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "TiviMate-style configuration",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(TiviSettingsSection.entries, key = { it.id }) { section ->
                        val isSelected = activeSection == section
                        SettingsCategoryTile(
                            section = section,
                            selected = isSelected,
                            showChevron = false,
                            onFocused = { selectedSectionName = section.name },
                            onClick = { selectedSectionName = section.name }
                        )
                    }
                }

                // Right Active Section Detail Pane
                SettingsSectionDetailPane(
                    section = activeSection,
                    showBackHeader = false,
                    onBack = {},
                    settings = settings,
                    playlists = playlists,
                    epgSources = epgSources,
                    groupCounts = groupCounts,
                    totalChannels = totalChannels,
                    totalMovies = totalMovies,
                    totalSeries = totalSeries,
                    epgProgramCount = epgProgramCount,
                    isPlaylistBusy = isPlaylistBusy,
                    recordings = recordings,
                    followedSports = followedSports,
                    updateInfo = updateInfo,
                    updateInstallState = updateInstallState,
                    isCheckingUpdates = isCheckingUpdates,
                    callbacks = callbacks,
                    onNavigateToSection = { target -> selectedSectionName = target.name },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            // Compact Phone Layout: Section List <-> Section Detail Drill-Down
            BackHandler(enabled = compactInDetail) {
                compactInDetail = false
            }

            if (!compactInDetail) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("settings_category_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Column(modifier = Modifier.padding(bottom = 8.dp)) {
                            Text(
                                text = "SETTINGS",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Choose a category to customize RPGtv",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(TiviSettingsSection.entries, key = { it.id }) { section ->
                        SettingsCategoryTile(
                            section = section,
                            selected = false,
                            showChevron = true,
                            onFocused = null,
                            onClick = {
                                selectedSectionName = section.name
                                compactInDetail = true
                            }
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            } else {
                SettingsSectionDetailPane(
                    section = activeSection,
                    showBackHeader = true,
                    onBack = { compactInDetail = false },
                    settings = settings,
                    playlists = playlists,
                    epgSources = epgSources,
                    groupCounts = groupCounts,
                    totalChannels = totalChannels,
                    totalMovies = totalMovies,
                    totalSeries = totalSeries,
                    epgProgramCount = epgProgramCount,
                    isPlaylistBusy = isPlaylistBusy,
                    recordings = recordings,
                    followedSports = followedSports,
                    updateInfo = updateInfo,
                    updateInstallState = updateInstallState,
                    isCheckingUpdates = isCheckingUpdates,
                    callbacks = callbacks,
                    onNavigateToSection = { target ->
                        selectedSectionName = target.name
                        compactInDetail = true
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun SettingsCategoryTile(
    section: TiviSettingsSection,
    selected: Boolean,
    showChevron: Boolean,
    onFocused: (() -> Unit)?,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface.copy(alpha = 0.7f),
        modifier = Modifier
            .fillMaxWidth()
            .tvRemoteFocusable(
                shape = shape,
                selected = selected,
                onFocused = onFocused,
                onClick = onClick
            )
            .testTag("settings_section_${section.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = section.icon,
                contentDescription = section.title,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = section.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionDetailPane(
    section: TiviSettingsSection,
    showBackHeader: Boolean,
    onBack: () -> Unit,
    settings: AppSettings,
    playlists: List<PlaylistEntity>,
    epgSources: List<EpgSourceEntity>,
    groupCounts: List<GroupCount>,
    totalChannels: Int,
    totalMovies: Int,
    totalSeries: Int,
    epgProgramCount: Int,
    isPlaylistBusy: Boolean,
    recordings: List<ScheduledRecordingEntity>,
    followedSports: List<FollowedSportsItemEntity>,
    updateInfo: AppUpdateInfo?,
    updateInstallState: UpdateInstallState,
    isCheckingUpdates: Boolean,
    callbacks: SettingsCallbacks,
    onNavigateToSection: (TiviSettingsSection) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxHeight()
            .background(BroadcastObsidian)
            .testTag("settings_detail_${section.id}"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showBackHeader) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("settings_detail_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Settings categories"
                            )
                        }
                    }
                    Icon(
                        imageVector = section.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = section.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (section) {
                    TiviSettingsSection.GENERAL -> GeneralSettingsPane(settings, callbacks)
                    TiviSettingsSection.PLAYLISTS -> PlaylistsSettingsPane(settings, playlists, isPlaylistBusy, callbacks)
                    TiviSettingsSection.EPG -> EpgSettingsPane(settings, playlists, epgSources, epgProgramCount, isPlaylistBusy, callbacks)
                    TiviSettingsSection.SPORTS -> SportsSettingsPane(
                        settings = settings,
                        groupCounts = groupCounts,
                        callbacks = callbacks,
                        onNavigateToAppearance = { onNavigateToSection(TiviSettingsSection.APPEARANCE) }
                    )
                    TiviSettingsSection.APPEARANCE -> AppearanceSettingsPane(settings, callbacks)
                    TiviSettingsSection.PLAYBACK -> PlaybackSettingsPane(settings, callbacks)
                    TiviSettingsSection.REMOTE_CONTROL -> RemoteControlSettingsPane(settings, callbacks)
                    TiviSettingsSection.PARENTAL_CONTROLS -> ParentalControlsSettingsPane(settings, callbacks)
                    TiviSettingsSection.OTHER -> OtherSettingsPane(settings, recordings, followedSports, callbacks)
                    TiviSettingsSection.ABOUT -> AboutSettingsPane(
                        settings = settings,
                        totalPlaylists = playlists.size,
                        totalChannels = totalChannels,
                        totalMovies = totalMovies,
                        totalSeries = totalSeries,
                        updateInfo = updateInfo,
                        updateInstallState = updateInstallState,
                        isCheckingUpdates = isCheckingUpdates,
                        callbacks = callbacks
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
