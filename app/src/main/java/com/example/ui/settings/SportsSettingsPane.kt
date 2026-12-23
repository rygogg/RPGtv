package com.example.ui.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.EventCardStyle
import com.example.data.local.FinalResultPosition
import com.example.data.local.GoalAlertPosition
import com.example.data.local.GroupCount
import com.example.data.local.HomeTeamOrder
import com.example.data.local.OverlayCorner
import com.example.data.local.SportsLayoutMode
import com.example.data.local.SportsStreamFailoverMode
import com.example.data.local.StreamVersionPreference
import com.example.data.local.TeamColoursMode
import com.example.data.sports.SportsCatalog
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable
import java.util.Locale

data class SportsCountryOption(
    val code: String,
    val name: String
)

private val supportedSportsCountries = listOf(
    SportsCountryOption("US", "United States"),
    SportsCountryOption("GB", "United Kingdom"),
    SportsCountryOption("CA", "Canada"),
    SportsCountryOption("ES", "Spain"),
    SportsCountryOption("DE", "Germany"),
    SportsCountryOption("FR", "France"),
    SportsCountryOption("IT", "Italy"),
    SportsCountryOption("MX", "Mexico"),
    SportsCountryOption("AU", "Australia")
)

data class ForYouRowDescriptor(
    val id: String,
    val title: String,
    val subtitle: String
)

val allForYouRows = listOf(
    ForYouRowDescriptor("live_now", "Live now", "Games currently in progress across your enabled sports"),
    ForYouRowDescriptor("following", "You follow", "Matches for teams, conferences and leagues you follow"),
    ForYouRowDescriptor("starting_soon", "Starting soon", "Upcoming kickoffs and tip-offs in the next few hours"),
    ForYouRowDescriptor("top_matchups", "On your channels", "Events automatically matched to channels in your playlists"),
    ForYouRowDescriptor("college", "College spotlight", "NCAA Football, Basketball, Soccer, Baseball, Softball & Volleyball"),
    ForYouRowDescriptor("last_results", "Last results", "Completed scores from today and yesterday")
)

private enum class SportsSubPage {
    MAIN,
    SPORTS_AND_LEAGUES,
    SINGLE_SPORT_LEAGUES
}

/**
 * Complete IPTV Deck-style Sports Settings pane with Scores, Events, For you, Player (Sports mode),
 * and Home sections, plus interactive sub-pages & sheets for Sports and leagues, Channel countries,
 * Group for Sports, and Arrange Sports.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportsSettingsPane(
    settings: AppSettings,
    groupCounts: List<GroupCount>,
    callbacks: SettingsCallbacks,
    onNavigateToAppearance: () -> Unit,
    onSubPageStateChanged: ((Boolean) -> Unit)? = null
) {
    var subPage by remember { mutableStateOf(SportsSubPage.MAIN) }
    var activeSportGroupId by remember { mutableStateOf<String?>(null) }
    var showCountriesSheet by remember { mutableStateOf(false) }
    var showGroupSheet by remember { mutableStateOf(false) }
    var showArrangeSheet by remember { mutableStateOf(false) }

    val deviceCountryCode = remember { Locale.getDefault().country.ifBlank { "US" }.uppercase(Locale.US) }
    val deviceCountryName = remember(deviceCountryCode) {
        supportedSportsCountries.find { it.code == deviceCountryCode }?.name
            ?: Locale("", deviceCountryCode).displayCountry.ifBlank { "United States" }
    }

    BackHandler(enabled = subPage != SportsSubPage.MAIN) {
        subPage = when (subPage) {
            SportsSubPage.SINGLE_SPORT_LEAGUES -> SportsSubPage.SPORTS_AND_LEAGUES
            else -> SportsSubPage.MAIN
        }
        onSubPageStateChanged?.invoke(subPage != SportsSubPage.MAIN)
    }

    when (subPage) {
        SportsSubPage.SPORTS_AND_LEAGUES -> {
            SportsAndLeaguesManagerPane(
                settings = settings,
                onUpdateString = callbacks.onUpdateString,
                onSelectSport = { sportId ->
                    activeSportGroupId = sportId
                    subPage = SportsSubPage.SINGLE_SPORT_LEAGUES
                },
                onBack = {
                    subPage = SportsSubPage.MAIN
                    onSubPageStateChanged?.invoke(false)
                }
            )
            return
        }

        SportsSubPage.SINGLE_SPORT_LEAGUES -> {
            val group = SportsCatalog.sportGroups.find { it.id == activeSportGroupId }
            if (group != null) {
                SingleSportLeaguesPane(
                    sportGroup = group,
                    settings = settings,
                    onUpdateString = callbacks.onUpdateString,
                    onBack = { subPage = SportsSubPage.SPORTS_AND_LEAGUES }
                )
                return
            } else {
                subPage = SportsSubPage.SPORTS_AND_LEAGUES
            }
        }

        SportsSubPage.MAIN -> Unit
    }

    val hiddenSports = settings.hiddenSportsSet
    val hiddenLeagues = settings.hiddenLeaguesSet
    val visibleSportsCount = SportsCatalog.sportGroups.count { it.id !in hiddenSports }
    val sportsSummaryLabel = if (hiddenSports.isEmpty() && hiddenLeagues.isEmpty()) {
        "All shown"
    } else {
        "$visibleSportsCount/${SportsCatalog.sportGroups.size} sports"
    }

    val countriesSubtitle = if (settings.channelCountriesCsv.isBlank() || settings.channelCountriesCsv == "AUTO") {
        "Automatic: $deviceCountryName"
    } else {
        settings.channelCountryCodes.joinToString(", ") { code ->
            supportedSportsCountries.find { it.code == code }?.name ?: code
        }
    }

    // 1. SCORES
    TiviSettingsGroupCard(title = "Scores") {
        TiviSettingsToggleRow(
            title = "Hide scores",
            subtitle = "Events show without scores and results until you choose Show score on one",
            checked = settings.hideScores,
            onCheckedChange = { callbacks.onUpdateBoolean("hide_scores", it) },
            modifier = Modifier.testTag("sports_setting_hide_scores")
        )
        TiviSettingsToggleRow(
            title = "Hide the event clock too",
            subtitle = "Events with a hidden score also show no minute, period or full time, only Live or the start time",
            checked = settings.hideEventClock,
            onCheckedChange = { callbacks.onUpdateBoolean("hide_event_clock", it) },
            modifier = Modifier.testTag("sports_setting_hide_clock")
        )
        IptvDeckSegmentedRow(
            title = "Team colours",
            subtitle = "Event cards and scores take the colours of both teams",
            options = TeamColoursMode.entries,
            selected = settings.teamColoursMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("team_colours_mode", it.id) }
        )
        IptvDeckSegmentedRow(
            title = "Home team",
            subtitle = "Auto puts the home team second in North American leagues and first everywhere else",
            options = HomeTeamOrder.entries,
            selected = settings.homeTeamOrder,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("home_team_order", it.id) }
        )
        IptvDeckSegmentedRow(
            title = "Event cards",
            subtitle = "Classic is the smaller card. Big cards show both teams in their colours with their crests.",
            options = EventCardStyle.entries,
            selected = settings.eventCardStyle,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("event_card_style", it.id) }
        )
        IptvDeckSegmentedRow(
            title = "Layout of For you and Events",
            subtitle = "List opens one competition under another. Rows show one row of cards per competition that you scroll sideways, with what is on now first in Events.",
            options = SportsLayoutMode.entries,
            selected = settings.sportsLayoutMode,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("sports_layout_mode", it.id) }
        )
    }

    // 2. EVENTS
    TiviSettingsGroupCard(title = "Events") {
        TiviSettingsActionRow(
            title = "Sports and leagues",
            subtitle = "Hidden sports and leagues stay out of Sports, except teams and competitions you follow",
            icon = Icons.Filled.SportsScore,
            trailingText = sportsSummaryLabel,
            onClick = {
                subPage = SportsSubPage.SPORTS_AND_LEAGUES
                onSubPageStateChanged?.invoke(true)
            },
            modifier = Modifier.testTag("sports_setting_sports_and_leagues")
        )
        TiviSettingsToggleRow(
            title = "My channels only",
            subtitle = "Events and Sports on Home show only what is on your channels: a channel Sports found for the event or one you picked",
            checked = settings.myChannelsOnly,
            onCheckedChange = { callbacks.onUpdateBoolean("my_channels_only", it) },
            modifier = Modifier.testTag("sports_setting_my_channels_only")
        )
        TiviSettingsActionRow(
            title = "Channel countries",
            subtitle = countriesSubtitle,
            icon = Icons.Filled.Public,
            onClick = { showCountriesSheet = true },
            modifier = Modifier.testTag("sports_setting_channel_countries")
        )
        TiviSettingsActionRow(
            title = "Group for Sports",
            subtitle = settings.sportsChannelGroup.ifBlank { "All channels" },
            icon = Icons.Filled.Tv,
            onClick = { showGroupSheet = true },
            modifier = Modifier.testTag("sports_setting_group_for_sports")
        )
        TiviSettingsChoiceRow(
            title = "Version that plays first",
            subtitle = "When a channel has several versions, Sports plays first the best picture, the most frames per second, or the lightest picture for a slow connection. Your country and a version you picked still come first.",
            options = StreamVersionPreference.entries,
            selected = settings.preferredStreamVersion,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("preferred_stream_version", it.id) }
        )
        TiviSettingsToggleRow(
            title = "Channels from hidden categories",
            subtitle = "Sports also finds events on channels in the categories you hid. They stay hidden everywhere else. Locked and adult categories never count.",
            checked = settings.includeHiddenCategoriesInSports,
            onCheckedChange = { callbacks.onUpdateBoolean("include_hidden_categories_sports", it) }
        )
        TiviSettingsToggleRow(
            title = "Ask which channel to play",
            subtitle = "When an event is on several of your channels, Watch shows them first and you pick one. With one channel it plays at once.",
            checked = settings.askWhichChannelToPlay,
            onCheckedChange = { callbacks.onUpdateBoolean("ask_which_channel_to_play", it) }
        )
        TiviSettingsToggleRow(
            title = "Start alerts",
            subtitle = "${settings.startAlertMinutes} min before something you follow starts",
            checked = settings.startAlertsEnabled,
            onCheckedChange = { callbacks.onUpdateBoolean("start_alerts_enabled", it) }
        )
        IptvDeckSegmentedRow(
            title = "Start alert time",
            subtitle = "How early to alert you before a followed match starts",
            options = listOf(5, 10, 15),
            selected = settings.startAlertMinutes,
            labelOf = { "$it min before" },
            onSelect = { callbacks.onUpdateInt("start_alert_minutes", it) }
        )
    }

    // 3. FOR YOU
    TiviSettingsGroupCard(title = "For you") {
        TiviSettingsActionRow(
            title = "Arrange Sports",
            subtitle = "Move and hide the rows of For you right on the Sports tab",
            icon = Icons.Filled.Reorder,
            trailingText = "${settings.forYouVisibleRowIds.size}/${allForYouRows.size} rows",
            onClick = { showArrangeSheet = true },
            modifier = Modifier.testTag("sports_setting_arrange_sports")
        )
    }

    // 4. PLAYER (SPORTS MODE)
    TiviSettingsGroupCard(title = "Player") {
        TiviSettingsToggleRow(
            title = "Sports mode",
            subtitle = "Live scores and events over any channel",
            checked = settings.sportsModeEnabled,
            onCheckedChange = {
                callbacks.onUpdateBoolean("sports_mode_enabled", it)
                callbacks.onUpdateBoolean("sports_mode_popups", it)
            },
            modifier = Modifier.testTag("sports_setting_sports_mode")
        )
        TiviSettingsToggleRow(
            title = "Other scores in the player",
            subtitle = "In sports mode, the player controls also show the scores of events on other channels, and of what you follow during films, series and recordings",
            checked = settings.otherScoresInPlayer,
            onCheckedChange = { callbacks.onUpdateBoolean("other_scores_in_player", it) }
        )
        TiviSettingsToggleRow(
            title = "Score ticker",
            subtitle = "In sports mode, a bar at the top of the picture goes through the live scores, one more every few seconds, while the controls are hidden",
            checked = settings.playerScoreTicker,
            onCheckedChange = { callbacks.onUpdateBoolean("player_score_ticker", it) }
        )
        TiviSettingsToggleRow(
            title = "Goal alerts",
            subtitle = "In sports mode, a card pops up when someone scores, also during films and series",
            checked = settings.goalAlertsEnabled,
            onCheckedChange = { callbacks.onUpdateBoolean("goal_alerts_enabled", it) }
        )
        TiviSettingsChoiceRow(
            title = "Score position",
            subtitle = "Where the score cards and goal popups sit on the picture in sports mode. Pick a corner the channel's own score, logo and clock leave free.",
            options = OverlayCorner.entries,
            selected = settings.scorePosition,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("score_position", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "Goal alert position",
            subtitle = "Where goal popups show on the picture in sports mode. With the scores keeps them in the corner of the score cards.",
            options = GoalAlertPosition.entries,
            selected = settings.goalAlertPosition,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("goal_alert_position", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "Final results",
            subtitle = "In sports mode, when something you follow ends while you watch, a card with its final result shows in this corner of the picture. Off: no card.",
            options = FinalResultPosition.entries,
            selected = settings.finalResultsPosition,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("final_results_position", it.id) }
        )
        TiviSettingsChoiceRow(
            title = "Alert time on screen",
            subtitle = "How long goal popups and final results stay on the picture",
            options = listOf(4, 6, 10, 15, 20, 30),
            selected = settings.alertDurationSeconds,
            labelOf = { "$it s" },
            onSelect = { callbacks.onUpdateInt("alert_duration_seconds", it) }
        )
        TiviSettingsChoiceRow(
            title = "Switch channel when the picture stops",
            subtitle = "When a channel you chose for an event does not start, its picture stops or it keeps stopping to load, the player moves on. Another version first tries the other versions of that channel before your other channels for the event.",
            options = SportsStreamFailoverMode.entries,
            selected = settings.autoSwitchOnStreamStop,
            labelOf = { it.label },
            onSelect = { callbacks.onUpdateString("auto_switch_on_stream_stop", it.id) }
        )
    }

    // 5. HOME
    TiviSettingsGroupCard(title = "Home") {
        TiviSettingsActionRow(
            title = "Sports on Home",
            subtitle = "The Sports row and the pinned event are in Appearance",
            icon = Icons.Filled.Home,
            trailingText = if (settings.showSportsOnHome) "Shown" else "Hidden",
            onClick = onNavigateToAppearance,
            modifier = Modifier.testTag("sports_setting_sports_on_home")
        )
    }

    // Bottom Sheet: Channel countries
    if (showCountriesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCountriesSheet = false },
            containerColor = BroadcastNavy
        ) {
            ChannelCountriesSheetContent(
                currentCsv = settings.channelCountriesCsv,
                deviceCountryCode = deviceCountryCode,
                deviceCountryName = deviceCountryName,
                onUpdateCsv = { callbacks.onUpdateString("channel_countries_csv", it) },
                onClose = { showCountriesSheet = false }
            )
        }
    }

    // Bottom Sheet: Group for Sports
    if (showGroupSheet) {
        ModalBottomSheet(
            onDismissRequest = { showGroupSheet = false },
            containerColor = BroadcastNavy
        ) {
            GroupForSportsSheetContent(
                selectedGroup = settings.sportsChannelGroup,
                groupCounts = groupCounts,
                onSelectGroup = {
                    callbacks.onUpdateString("sports_channel_group", it)
                    showGroupSheet = false
                }
            )
        }
    }

    // Bottom Sheet: Arrange Sports (For you rows)
    if (showArrangeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showArrangeSheet = false },
            containerColor = BroadcastNavy
        ) {
            ArrangeSportsSheetContent(
                currentCsv = settings.forYouRowsConfig,
                onUpdateCsv = { callbacks.onUpdateString("for_you_rows_config", it) },
                onClose = { showArrangeSheet = false }
            )
        }
    }
}

/**
 * Full-width IPTV Deck segmented pill bar for 2-3 primary options (Team colours, Home team,
 * Event cards, Layout of For you and Events, Start alert time).
 */
@Composable
fun <T> IptvDeckSegmentedRow(
    title: String,
    subtitle: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BroadcastSurfaceElevated.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BroadcastObsidian,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { opt ->
                    val isSelected = opt == selected
                    val pillShape = RoundedCornerShape(21.dp)
                    Surface(
                        shape = pillShape,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else BroadcastObsidian,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = pillShape,
                                selected = isSelected,
                                onClick = { onSelect(opt) }
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = labelOf(opt),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) BroadcastObsidian else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SportsAndLeaguesManagerPane(
    settings: AppSettings,
    onUpdateString: (String, String) -> Unit,
    onSelectSport: (String) -> Unit,
    onBack: () -> Unit
) {
    val hiddenSports = settings.hiddenSportsSet
    val hiddenLeagues = settings.hiddenLeaguesSet
    val firstVisibleSport = SportsCatalog.sportGroups.firstOrNull { it.id !in hiddenSports }
        ?: SportsCatalog.sportGroups.first()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.tvFocusRing(CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Sports settings")
            }
            Column {
                Text(
                    text = "Sports and leagues",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Hidden sports and leagues stay out of Sports, except teams and competitions you follow",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Hide all sports / Show all sports action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BroadcastSurfaceElevated,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .tvRemoteFocusable(
                        shape = RoundedCornerShape(12.dp),
                        onClick = {
                            val keepId = firstVisibleSport.id
                            val hideAllOthers = SportsCatalog.sportGroups
                                .map { it.id }
                                .filter { it != keepId }
                                .joinToString(",")
                            onUpdateString("hidden_sports_csv", hideAllOthers)
                        }
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hide all sports", style = MaterialTheme.typography.labelLarge)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BroadcastSurfaceElevated,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .tvRemoteFocusable(
                        shape = RoundedCornerShape(12.dp),
                        onClick = {
                            onUpdateString("hidden_sports_csv", "")
                            onUpdateString("hidden_leagues_csv", "")
                        }
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Show all sports", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Text(
            text = "At least one sport stays shown: ${firstVisibleSport.label}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // All 24 IPTV Deck sports rows
        SportsCatalog.sportGroups.forEach { group ->
            val isShown = group.id !in hiddenSports
            val leagueCount = group.leagueIds.size
            val visibleLeagueCount = group.leagueIds.count { it !in hiddenLeagues }
            val leagueSubtitle = when {
                leagueCount == 0 -> "All leagues"
                visibleLeagueCount == leagueCount -> "All leagues ($leagueCount)"
                else -> "$visibleLeagueCount of $leagueCount leagues"
            }
            val canToggleOff = SportsCatalog.sportGroups.count { it.id !in hiddenSports } > 1

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BroadcastSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(8.dp),
                                onClick = {
                                    if (leagueCount > 0) {
                                        onSelectSport(group.id)
                                    } else if (!isShown || canToggleOff) {
                                        val next = if (isShown) hiddenSports + group.id else hiddenSports - group.id
                                        onUpdateString("hidden_sports_csv", next.joinToString(","))
                                    }
                                }
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = leagueSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (leagueCount > 0) {
                        IconButton(
                            onClick = { onSelectSport(group.id) },
                            modifier = Modifier.tvFocusRing(CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Choose leagues for ${group.label}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isShown,
                        onCheckedChange = { checked ->
                            if (checked) {
                                onUpdateString("hidden_sports_csv", (hiddenSports - group.id).joinToString(","))
                            } else if (canToggleOff) {
                                onUpdateString("hidden_sports_csv", (hiddenSports + group.id).joinToString(","))
                            }
                        },
                        modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                    )
                }
            }
        }

        Text(
            text = "Tap a sport to choose its leagues. A league that is not listed can be hidden from its heading in Events.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SingleSportLeaguesPane(
    sportGroup: SportsCatalog.IptvDeckSportGroup,
    settings: AppSettings,
    onUpdateString: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val hiddenLeagues = settings.hiddenLeaguesSet
    val leagues = remember(sportGroup) {
        sportGroup.leagueIds.mapNotNull { SportsCatalog.findById(it) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.tvFocusRing(CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Sports and leagues")
            }
            Column {
                Text(
                    text = sportGroup.label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Choose which competitions appear in Sports",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        leagues.forEach { league ->
            val shown = league.id !in hiddenLeagues
            TiviSettingsToggleRow(
                title = league.name,
                subtitle = if (league.isCollege) "College competition (${league.shortName})" else league.shortName,
                checked = shown,
                onCheckedChange = { checked ->
                    val next = if (checked) hiddenLeagues - league.id else hiddenLeagues + league.id
                    onUpdateString("hidden_leagues_csv", next.joinToString(","))
                }
            )
        }
    }
}

@Composable
private fun ChannelCountriesSheetContent(
    currentCsv: String,
    deviceCountryCode: String,
    deviceCountryName: String,
    onUpdateCsv: (String) -> Unit,
    onClose: () -> Unit
) {
    val isAutomatic = currentCsv.isBlank() || currentCsv == "AUTO"
    val selectedCodes = if (isAutomatic) emptyList() else {
        currentCsv.split(',').map { it.trim().uppercase(Locale.US) }.filter { it.isNotEmpty() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Channel countries",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Channels from these countries come first in Sports, in this order. Other channels stay available below them.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Automatic option
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isAutomatic) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .tvRemoteFocusable(
                    shape = RoundedCornerShape(12.dp),
                    selected = isAutomatic,
                    onClick = {
                        onUpdateCsv("AUTO")
                        onClose()
                    }
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Automatic", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = deviceCountryName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isAutomatic) {
                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(supportedSportsCountries, key = { it.code }) { country ->
                val rank = selectedCodes.indexOf(country.code)
                val isSelected = rank >= 0
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(12.dp),
                            selected = isSelected,
                            onClick = {
                                val next = if (isSelected) {
                                    selectedCodes - country.code
                                } else {
                                    selectedCodes + country.code
                                }
                                onUpdateCsv(if (next.isEmpty()) "AUTO" else next.joinToString(","))
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(country.name, style = MaterialTheme.typography.titleSmall)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (country.code == deviceCountryCode) {
                                Text(
                                    text = "This device",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "${rank + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun GroupForSportsSheetContent(
    selectedGroup: String,
    groupCounts: List<GroupCount>,
    onSelectGroup: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Group for Sports",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Sports takes channels only from the group you choose here. Add a whole category to the group to fill it at once.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val allSelected = selectedGroup.isBlank()
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (allSelected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .tvRemoteFocusable(
                    shape = RoundedCornerShape(12.dp),
                    selected = allSelected,
                    onClick = { onSelectGroup("") }
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("All channels", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (allSelected) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (groupCounts.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(groupCounts, key = { it.groupTitle }) { grp ->
                    val isSelected = selectedGroup.equals(grp.groupTitle, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(12.dp),
                                selected = isSelected,
                                onClick = { onSelectGroup(grp.groupTitle) }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = grp.groupTitle,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${grp.channelCount} ch",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "If the group has no channel in the playlists you have open, Sports uses all channels.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun ArrangeSportsSheetContent(
    currentCsv: String,
    onUpdateCsv: (String) -> Unit,
    onClose: () -> Unit
) {
    val activeIds = currentCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    val orderedDescriptors = remember(activeIds) {
        val byId = allForYouRows.associateBy { it.id }
        val activeOrdered = activeIds.mapNotNull { byId[it] }
        val hiddenRest = allForYouRows.filter { it.id !in activeIds }
        activeOrdered + hiddenRest
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Arrange Sports",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Move and hide the rows of For you right on the Sports tab",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }

        orderedDescriptors.forEach { row ->
            val activeIdx = activeIds.indexOf(row.id)
            val isVisible = activeIdx >= 0
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BroadcastSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = row.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isVisible) {
                        IconButton(
                            onClick = {
                                if (activeIdx > 0) {
                                    val mutable = activeIds.toMutableList()
                                    val item = mutable.removeAt(activeIdx)
                                    mutable.add(activeIdx - 1, item)
                                    onUpdateCsv(mutable.joinToString(","))
                                }
                            },
                            enabled = activeIdx > 0,
                            modifier = Modifier.tvFocusRing(CircleShape)
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move ${row.title} up")
                        }
                        IconButton(
                            onClick = {
                                if (activeIdx < activeIds.lastIndex) {
                                    val mutable = activeIds.toMutableList()
                                    val item = mutable.removeAt(activeIdx)
                                    mutable.add(activeIdx + 1, item)
                                    onUpdateCsv(mutable.joinToString(","))
                                }
                            },
                            enabled = activeIdx < activeIds.lastIndex,
                            modifier = Modifier.tvFocusRing(CircleShape)
                        ) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move ${row.title} down")
                        }
                    }
                    Switch(
                        checked = isVisible,
                        onCheckedChange = { checked ->
                            val next = if (checked) {
                                activeIds + row.id
                            } else if (activeIds.size > 1) {
                                activeIds - row.id
                            } else {
                                activeIds
                            }
                            onUpdateCsv(next.joinToString(","))
                        },
                        modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}
