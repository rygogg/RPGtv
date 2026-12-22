package com.example.data

import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.local.GroupCount
import com.example.data.local.PlaylistEntity
import com.example.data.local.ScheduledRecordingEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.TiviDeckDatabase
import com.example.data.parser.M3uParser
import com.example.data.parser.StarterStreamsCatalog
import com.example.data.parser.XmltvParser
import com.example.data.parser.XtreamClient
import com.example.data.sports.EspnSportsService
import com.example.data.sports.LeagueDefinition
import com.example.data.sports.MatchCentreDetail
import com.example.data.sports.SportEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class PlaylistImportOutcome(
    val channelCount: Int,
    val epgUrl: String
)

class TiviDeckRepository(
    private val db: TiviDeckDatabase,
    val settings: SettingsDataStore,
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val playlistDao = db.playlistDao()
    private val channelDao = db.channelDao()
    private val epgDao = db.epgDao()
    private val followedDao = db.followedSportsDao()
    private val recordingDao = db.scheduledRecordingDao()

    private val xtreamClient = XtreamClient(httpClient)
    val sportsService = EspnSportsService(httpClient)

    val playlistsFlow: Flow<List<PlaylistEntity>> = playlistDao.observeAll()
    val totalChannelCountFlow: Flow<Int> = channelDao.observeTotalVisibleCount()
    val groupCountsFlow: Flow<List<GroupCount>> = channelDao.observeGroupCounts()
    val sportsChannelsFlow: Flow<List<ChannelEntity>> = combine(
        channelDao.observeSportsGroupChannelsLimited(400),
        channelDao.observeBroadcastSportsChannelsLimited(300),
        channelDao.observeCableSportsChannelsLimited(250)
    ) { groups, broadcast, cable ->
        val seen = HashSet<Long>(groups.size + broadcast.size + cable.size)
        val merged = ArrayList<ChannelEntity>(groups.size + broadcast.size + cable.size)
        for (ch in groups) if (seen.add(ch.id)) merged.add(ch)
        for (ch in broadcast) if (seen.add(ch.id)) merged.add(ch)
        for (ch in cable) if (seen.add(ch.id)) merged.add(ch)
        merged
    }.flowOn(Dispatchers.Default)
    val favoriteChannelsFlow: Flow<List<ChannelEntity>> = channelDao.observeFavorites()
    val recentChannelsFlow: Flow<List<ChannelEntity>> = channelDao.observeRecentlyWatched()
    val followedSportsFlow: Flow<List<FollowedSportsItemEntity>> = followedDao.observeAll()
    val recordingsFlow: Flow<List<ScheduledRecordingEntity>> = recordingDao.observeAll()

    fun observeChannelsAll(limit: Int = 500): Flow<List<ChannelEntity>> =
        channelDao.observeVisibleChannelsLimited(limit)

    fun observeChannelsByPlaylist(playlistId: Long, limit: Int = 500): Flow<List<ChannelEntity>> =
        channelDao.observeByPlaylistLimited(playlistId, limit)

    fun observeChannelsByGroup(groupTitle: String, limit: Int = 500): Flow<List<ChannelEntity>> =
        channelDao.observeByGroupLimited(groupTitle, limit)

    fun observeCatchupChannels(limit: Int = 500): Flow<List<ChannelEntity>> =
        channelDao.observeCatchupLimited(limit)

    fun observeSearchChannels(query: String, limit: Int = 300): Flow<List<ChannelEntity>> =
        channelDao.observeSearchLimited(query, limit)

    fun observeEpgWindow(windowStartMs: Long, windowEndMs: Long): Flow<List<EpgProgramEntity>> =
        epgDao.observeProgramsInWindow(windowStartMs, windowEndMs, limit = 3000)

    suspend fun getFirstVisibleChannelsOnce(limit: Int = 20): List<ChannelEntity> =
        withContext(Dispatchers.IO) { channelDao.getFirstVisibleOnce(limit) }

    suspend fun ensureStarterPlaylistIfEmpty() = withContext(Dispatchers.IO) {
        if (channelDao.countAll() == 0) {
            loadStarterOpenStreams()
        }
    }

    suspend fun loadStarterOpenStreams(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = StarterStreamsCatalog.STARTER_PLAYLIST_NAME,
                    type = "M3U",
                    sourceUrl = StarterStreamsCatalog.STARTER_SOURCE_URL,
                    epgUrl = "builtin://open-hls-epg",
                    channelCount = 16,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            val channels = StarterStreamsCatalog.buildStarterChannels(playlistId)
            channelDao.deleteByPlaylist(playlistId)
            channelDao.insertAll(channels)
            val epg = StarterStreamsCatalog.buildStarterEpg()
            epgDao.insertAll(epg)
            channels.size
        }
    }

    suspend fun addM3uPlaylist(
        name: String,
        urlOrContent: String,
        epgUrlOverride: String,
        userAgent: String
    ): Result<PlaylistImportOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = urlOrContent.trim()
            val cleanName = name.ifBlank { "My M3U Playlist" }
            val isRawContent = trimmed.startsWith("#EXTM3U", ignoreCase = true) || trimmed.contains("#EXTINF:")
            val normalizedUrl = if (isRawContent) {
                "pasted://m3u"
            } else if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                trimmed
            } else {
                "http://$trimmed"
            }

            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = cleanName,
                    type = "M3U",
                    sourceUrl = normalizedUrl,
                    epgUrl = epgUrlOverride.trim(),
                    userAgent = userAgent,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )

            channelDao.deleteByPlaylist(playlistId)

            val summary = try {
                if (isRawContent) {
                    M3uParser.parseStringStreaming(trimmed, playlistId, cleanName) { batch ->
                        channelDao.insertAll(batch)
                    }
                } else {
                    val req = Request.Builder()
                        .url(normalizedUrl)
                        .header("User-Agent", userAgent)
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("HTTP ${resp.code} while loading M3U URL")
                        val stream = resp.body?.byteStream() ?: error("Empty M3U response")
                        BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 32 * 1024).use { reader ->
                            M3uParser.parseStreaming(reader, playlistId, cleanName) { batch ->
                                channelDao.insertAll(batch)
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                channelDao.deleteByPlaylist(playlistId)
                playlistDao.deleteById(playlistId)
                throw t
            }

            if (summary.channelCount == 0) {
                playlistDao.deleteById(playlistId)
                error("No playable stream entries found in playlist.")
            }

            val finalEpgUrl = epgUrlOverride.trim().ifBlank { summary.detectedEpgUrl }
            playlistDao.update(
                PlaylistEntity(
                    id = playlistId,
                    name = cleanName,
                    type = "M3U",
                    sourceUrl = normalizedUrl,
                    epgUrl = finalEpgUrl,
                    userAgent = userAgent,
                    channelCount = summary.channelCount,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            PlaylistImportOutcome(summary.channelCount, finalEpgUrl)
        }
    }

    suspend fun addXtreamPlaylist(
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        userAgent: String
    ): Result<PlaylistImportOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = name.ifBlank { "Xtream Playlist" }
            val cleanServer = serverUrl.trim()
            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = cleanName,
                    type = "XTREAM",
                    sourceUrl = cleanServer,
                    username = username.trim(),
                    password = password.trim(),
                    userAgent = userAgent,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            channelDao.deleteByPlaylist(playlistId)

            val summary = try {
                xtreamClient.fetchLiveStreamsStreaming(
                    serverUrl = cleanServer,
                    username = username,
                    password = password,
                    playlistId = playlistId,
                    playlistName = cleanName,
                    userAgent = userAgent
                ) { batch ->
                    channelDao.insertAll(batch)
                }
            } catch (t: Throwable) {
                channelDao.deleteByPlaylist(playlistId)
                playlistDao.deleteById(playlistId)
                throw t
            }

            if (summary.channelCount == 0) {
                playlistDao.deleteById(playlistId)
                error("No live channels returned by Xtream server.")
            }

            playlistDao.update(
                PlaylistEntity(
                    id = playlistId,
                    name = cleanName,
                    type = "XTREAM",
                    sourceUrl = cleanServer,
                    epgUrl = summary.epgUrl,
                    username = username.trim(),
                    password = password.trim(),
                    userAgent = userAgent,
                    channelCount = summary.channelCount,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            PlaylistImportOutcome(summary.channelCount, summary.epgUrl)
        }
    }

    suspend fun addStalkerPortal(
        name: String,
        portalUrl: String,
        macAddress: String,
        epgUrl: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            playlistDao.insert(
                PlaylistEntity(
                    name = name.ifBlank { "Stalker Portal" },
                    type = "STALKER",
                    sourceUrl = portalUrl.trim(),
                    epgUrl = epgUrl.trim(),
                    macAddress = macAddress.trim().uppercase(),
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun syncEpgFromUrl(epgUrl: String, userAgent: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val windowStart = now - 6L * 3_600_000L
            val windowEnd = now + 24L * 3_600_000L
            val allowedTvgIds = channelDao.getDistinctLowerTvgIds().toHashSet()
            val req = Request.Builder()
                .url(epgUrl.trim())
                .header("User-Agent", userAgent)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("EPG HTTP ${resp.code}")
                val stream = resp.body?.byteStream() ?: error("Empty EPG stream")
                epgDao.pruneOld(windowStart)
                XmltvParser.parseStreaming(
                    rawStream = stream,
                    windowStartMs = windowStart,
                    windowEndMs = windowEnd,
                    allowedLowerTvgIds = allowedTvgIds
                ) { batch ->
                    epgDao.insertAll(batch)
                }
            }
        }
    }

    suspend fun refreshPlaylist(playlist: PlaylistEntity, userAgent: String): Result<PlaylistImportOutcome> =
        withContext(Dispatchers.IO) {
            when {
                playlist.sourceUrl == StarterStreamsCatalog.STARTER_SOURCE_URL -> {
                    val channels = StarterStreamsCatalog.buildStarterChannels(playlist.id)
                    channelDao.deleteByPlaylist(playlist.id)
                    channelDao.insertAll(channels)
                    epgDao.insertAll(StarterStreamsCatalog.buildStarterEpg())
                    playlistDao.update(
                        playlist.copy(
                            channelCount = channels.size,
                            lastUpdatedMs = System.currentTimeMillis()
                        )
                    )
                    Result.success(PlaylistImportOutcome(channels.size, ""))
                }
                playlist.type == "XTREAM" -> {
                    runCatching {
                        channelDao.deleteByPlaylist(playlist.id)
                        val summary = xtreamClient.fetchLiveStreamsStreaming(
                            serverUrl = playlist.sourceUrl,
                            username = playlist.username,
                            password = playlist.password,
                            playlistId = playlist.id,
                            playlistName = playlist.name,
                            userAgent = userAgent
                        ) { batch ->
                            channelDao.insertAll(batch)
                        }
                        playlistDao.update(
                            playlist.copy(
                                channelCount = summary.channelCount,
                                epgUrl = summary.epgUrl,
                                lastUpdatedMs = System.currentTimeMillis()
                            )
                        )
                        PlaylistImportOutcome(summary.channelCount, summary.epgUrl)
                    }
                }
                playlist.type == "M3U" && playlist.sourceUrl.startsWith("http", ignoreCase = true) -> {
                    runCatching {
                        val req = Request.Builder()
                            .url(playlist.sourceUrl)
                            .header("User-Agent", userAgent)
                            .build()
                        channelDao.deleteByPlaylist(playlist.id)
                        val summary = httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                            val stream = resp.body?.byteStream() ?: error("Empty response")
                            BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 32 * 1024).use { reader ->
                                M3uParser.parseStreaming(reader, playlist.id, playlist.name) { batch ->
                                    channelDao.insertAll(batch)
                                }
                            }
                        }
                        val epgUrl = playlist.epgUrl.ifBlank { summary.detectedEpgUrl }
                        playlistDao.update(
                            playlist.copy(
                                channelCount = summary.channelCount,
                                epgUrl = epgUrl,
                                lastUpdatedMs = System.currentTimeMillis()
                            )
                        )
                        PlaylistImportOutcome(summary.channelCount, epgUrl)
                    }
                }
                else -> Result.success(PlaylistImportOutcome(playlist.channelCount, playlist.epgUrl))
            }
        }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        channelDao.deleteByPlaylist(playlistId)
        playlistDao.deleteById(playlistId)
    }

    suspend fun toggleFavorite(channel: ChannelEntity) = withContext(Dispatchers.IO) {
        channelDao.setFavorite(channel.id, !channel.isFavorite)
    }

    suspend fun hideChannel(channelId: Long) = withContext(Dispatchers.IO) {
        channelDao.setHidden(channelId, true)
    }

    suspend fun markChannelWatched(channelId: Long) = withContext(Dispatchers.IO) {
        channelDao.markWatched(channelId, System.currentTimeMillis())
    }

    suspend fun toggleFollowItem(item: FollowedSportsItemEntity, currentlyFollowed: Boolean) =
        withContext(Dispatchers.IO) {
            if (currentlyFollowed) followedDao.deleteById(item.id) else followedDao.upsert(item)
        }

    suspend fun scheduleRecording(recording: ScheduledRecordingEntity) = withContext(Dispatchers.IO) {
        recordingDao.insert(recording)
    }

    suspend fun deleteRecording(id: Long) = withContext(Dispatchers.IO) {
        recordingDao.deleteById(id)
    }

    suspend fun fetchSportsForDate(
        leagues: List<LeagueDefinition>,
        dateKeyYyyyMmDd: String,
        forceRefresh: Boolean = false
    ): List<SportEvent> = sportsService.fetchLeaguesForDate(leagues, dateKeyYyyyMmDd, forceRefresh)

    suspend fun fetchMatchCentre(event: SportEvent): MatchCentreDetail =
        sportsService.fetchMatchCentre(event)
}
