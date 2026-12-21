package com.example.data

import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.FollowedSportsItemEntity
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
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class TiviDeckRepository(
    private val db: TiviDeckDatabase,
    val settings: SettingsDataStore,
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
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
    val visibleChannelsFlow: Flow<List<ChannelEntity>> = channelDao.observeVisibleChannels()
    val favoriteChannelsFlow: Flow<List<ChannelEntity>> = channelDao.observeFavorites()
    val recentChannelsFlow: Flow<List<ChannelEntity>> = channelDao.observeRecentlyWatched()
    val followedSportsFlow: Flow<List<FollowedSportsItemEntity>> = followedDao.observeAll()
    val recordingsFlow: Flow<List<ScheduledRecordingEntity>> = recordingDao.observeAll()

    fun observeEpgWindow(windowStartMs: Long, windowEndMs: Long): Flow<List<EpgProgramEntity>> =
        epgDao.observeProgramsInWindow(windowStartMs, windowEndMs)

    suspend fun getAllVisibleChannelsOnce(): List<ChannelEntity> = channelDao.getAllVisibleOnce()

    suspend fun getEpgWindowOnce(startMs: Long, endMs: Long): List<EpgProgramEntity> =
        epgDao.getProgramsInWindowOnce(startMs, endMs)

    /**
     * Seeds the open-access legal HLS demo playlist once on first launch if no playlists exist,
     * so TiviMate EPG, Multiview, Catch-Up, and Sports Hub channel matching are live immediately.
     */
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
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = urlOrContent.trim()
            val rawM3u = if (trimmed.startsWith("#EXTM3U", ignoreCase = true) || trimmed.contains("#EXTINF:")) {
                trimmed
            } else {
                val req = Request.Builder()
                    .url(trimmed)
                    .header("User-Agent", userAgent)
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code} while loading M3U URL")
                    resp.body?.string() ?: error("Empty M3U response")
                }
            }

            val cleanName = name.ifBlank { "My M3U Playlist" }
            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = cleanName,
                    type = "M3U",
                    sourceUrl = if (trimmed.startsWith("http", ignoreCase = true)) trimmed else "pasted://m3u",
                    epgUrl = epgUrlOverride.trim(),
                    userAgent = userAgent,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )

            val parsed = M3uParser.parse(rawM3u, playlistId, cleanName)
            if (parsed.channels.isEmpty()) {
                playlistDao.deleteById(playlistId)
                error("No playable stream entries found in playlist.")
            }

            val finalEpgUrl = epgUrlOverride.trim().ifBlank { parsed.detectedEpgUrl }
            channelDao.deleteByPlaylist(playlistId)
            channelDao.insertAll(parsed.channels)
            playlistDao.update(
                PlaylistEntity(
                    id = playlistId,
                    name = cleanName,
                    type = "M3U",
                    sourceUrl = if (trimmed.startsWith("http", ignoreCase = true)) trimmed else "pasted://m3u",
                    epgUrl = finalEpgUrl,
                    userAgent = userAgent,
                    channelCount = parsed.channels.size,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )

            if (finalEpgUrl.startsWith("http", ignoreCase = true)) {
                runCatching { syncEpgFromUrl(finalEpgUrl, userAgent) }
            }
            parsed.channels.size
        }
    }

    suspend fun addXtreamPlaylist(
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        userAgent: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = name.ifBlank { "Xtream Playlist" }
            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = cleanName,
                    type = "XTREAM",
                    sourceUrl = serverUrl.trim(),
                    username = username.trim(),
                    password = password.trim(),
                    userAgent = userAgent,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            val fetched = xtreamClient.fetchLiveStreams(
                serverUrl = serverUrl,
                username = username,
                password = password,
                playlistId = playlistId,
                playlistName = cleanName,
                userAgent = userAgent
            )
            if (fetched.channels.isEmpty()) {
                playlistDao.deleteById(playlistId)
                error("No live channels returned by Xtream server.")
            }
            channelDao.deleteByPlaylist(playlistId)
            channelDao.insertAll(fetched.channels)
            playlistDao.update(
                PlaylistEntity(
                    id = playlistId,
                    name = cleanName,
                    type = "XTREAM",
                    sourceUrl = serverUrl.trim(),
                    epgUrl = fetched.epgUrl,
                    username = username.trim(),
                    password = password.trim(),
                    userAgent = userAgent,
                    channelCount = fetched.channels.size,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            runCatching { syncEpgFromUrl(fetched.epgUrl, userAgent) }
            fetched.channels.size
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
            val windowStart = now - 24L * 3_600_000L
            val windowEnd = now + 48L * 3_600_000L
            val req = Request.Builder()
                .url(epgUrl.trim())
                .header("User-Agent", userAgent)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("EPG HTTP ${resp.code}")
                val stream = resp.body?.byteStream() ?: error("Empty EPG stream")
                val programs = XmltvParser.parse(stream, windowStart, windowEnd)
                epgDao.pruneOld(windowStart)
                if (programs.isNotEmpty()) {
                    epgDao.insertAll(programs)
                }
                programs.size
            }
        }
    }

    suspend fun refreshPlaylist(playlist: PlaylistEntity, userAgent: String): Result<Int> = withContext(Dispatchers.IO) {
        when {
            playlist.sourceUrl == StarterStreamsCatalog.STARTER_SOURCE_URL -> {
                val channels = StarterStreamsCatalog.buildStarterChannels(playlist.id)
                channelDao.deleteByPlaylist(playlist.id)
                channelDao.insertAll(channels)
                epgDao.insertAll(StarterStreamsCatalog.buildStarterEpg())
                playlistDao.update(playlist.copy(channelCount = channels.size, lastUpdatedMs = System.currentTimeMillis()))
                Result.success(channels.size)
            }
            playlist.type == "XTREAM" -> {
                runCatching {
                    val fetched = xtreamClient.fetchLiveStreams(
                        playlist.sourceUrl,
                        playlist.username,
                        playlist.password,
                        playlist.id,
                        playlist.name,
                        userAgent
                    )
                    channelDao.deleteByPlaylist(playlist.id)
                    channelDao.insertAll(fetched.channels)
                    playlistDao.update(
                        playlist.copy(
                            channelCount = fetched.channels.size,
                            epgUrl = fetched.epgUrl,
                            lastUpdatedMs = System.currentTimeMillis()
                        )
                    )
                    runCatching { syncEpgFromUrl(fetched.epgUrl, userAgent) }
                    fetched.channels.size
                }
            }
            playlist.type == "M3U" && playlist.sourceUrl.startsWith("http", ignoreCase = true) -> {
                runCatching {
                    val req = Request.Builder().url(playlist.sourceUrl).header("User-Agent", userAgent).build()
                    val body = httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        resp.body?.string() ?: error("Empty response")
                    }
                    val parsed = M3uParser.parse(body, playlist.id, playlist.name)
                    channelDao.deleteByPlaylist(playlist.id)
                    channelDao.insertAll(parsed.channels)
                    val epgUrl = playlist.epgUrl.ifBlank { parsed.detectedEpgUrl }
                    playlistDao.update(
                        playlist.copy(
                            channelCount = parsed.channels.size,
                            epgUrl = epgUrl,
                            lastUpdatedMs = System.currentTimeMillis()
                        )
                    )
                    if (epgUrl.startsWith("http", ignoreCase = true)) {
                        runCatching { syncEpgFromUrl(epgUrl, userAgent) }
                    }
                    parsed.channels.size
                }
            }
            else -> Result.success(playlist.channelCount)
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
