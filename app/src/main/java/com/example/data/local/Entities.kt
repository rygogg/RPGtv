package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // "M3U", "XTREAM", "STALKER"
    val sourceUrl: String,
    val epgUrl: String = "",
    val username: String = "",
    val password: String = "",
    val macAddress: String = "",
    val userAgent: String = "",
    val channelCount: Int = 0,
    val movieCount: Int = 0,
    val seriesCount: Int = 0,
    val lastUpdatedMs: Long = System.currentTimeMillis(),
    val isEnabled: Boolean = true
)

@Entity(
    tableName = "channels",
    indices = [
        Index("playlistId"),
        Index("groupTitle"),
        Index("tvgId"),
        Index("isFavorite")
    ]
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val playlistName: String = "",
    val name: String,
    val streamUrl: String,
    val logoUrl: String = "",
    val groupTitle: String = "Uncategorized",
    val tvgId: String = "",
    val tvgName: String = "",
    val channelNumber: Int = 0,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val catchupType: String = "", // "flussonic", "shift", "append", "xtream", "default", ""
    val catchupDays: Int = 0,
    val catchupSource: String = "",
    val qualityTag: String = "HD", // "4K", "FHD", "HD", "SD"
    val lastWatchedMs: Long = 0L
)

@Entity(
    tableName = "epg_programs",
    indices = [
        Index("tvgId"),
        Index("startTimeMs"),
        Index("endTimeMs")
    ]
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tvgId: String,
    val channelName: String = "",
    val title: String,
    val description: String = "",
    val category: String = "",
    val startTimeMs: Long,
    val endTimeMs: Long,
    val iconUrl: String = ""
)

@Entity(tableName = "followed_sports")
data class FollowedSportsItemEntity(
    @PrimaryKey val id: String, // e.g. "team:football/nfl:KC" or "league:basketball/wnba"
    val itemType: String, // "TEAM" or "LEAGUE"
    val leagueSlug: String,
    val name: String,
    val shortName: String,
    val logoUrl: String = "",
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "scheduled_recordings")
data class ScheduledRecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: String,
    val title: String,
    val leagueName: String,
    val channelName: String,
    val streamUrl: String,
    val startTimeMs: Long,
    val extraBufferMinutes: Int = 30,
    val isTeamRule: Boolean = false,
    val teamName: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vod_movies",
    indices = [
        Index("playlistId"),
        Index("categoryName"),
        Index("streamingServiceTag"),
        Index("isFavorite"),
        Index("lastWatchedMs"),
        Index("addedAtMs")
    ]
)
data class VodMovieEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val playlistName: String = "",
    val externalId: String = "",
    val title: String,
    val categoryName: String = "Movies",
    val streamUrl: String,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val plot: String = "",
    val year: String = "",
    val rating: Double = 0.0,
    val durationMinutes: Int = 0,
    val qualityTag: String = "HD",
    val containerExtension: String = "mp4",
    val streamingServiceTag: String = "",
    val addedAtMs: Long = 0L,
    val isFavorite: Boolean = false,
    val lastWatchedMs: Long = 0L,
    val resumePositionMs: Long = 0L,
    val durationMs: Long = 0L
)

@Entity(
    tableName = "vod_series",
    indices = [
        Index("playlistId"),
        Index("categoryName"),
        Index("streamingServiceTag"),
        Index("isFavorite"),
        Index("lastWatchedMs"),
        Index("addedAtMs")
    ]
)
data class VodSeriesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val playlistName: String = "",
    val externalId: String = "",
    val title: String,
    val categoryName: String = "Series",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val plot: String = "",
    val year: String = "",
    val rating: Double = 0.0,
    val genre: String = "",
    val cast: String = "",
    val streamingServiceTag: String = "",
    val addedAtMs: Long = 0L,
    val isFavorite: Boolean = false,
    val lastWatchedMs: Long = 0L,
    val episodeCount: Int = 0
)

@Entity(
    tableName = "vod_episodes",
    indices = [
        Index("seriesId"),
        Index("playlistId"),
        Index("seasonNumber")
    ]
)
data class VodEpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seriesId: Long,
    val playlistId: Long,
    val externalId: String = "",
    val seasonNumber: Int = 1,
    val episodeNumber: Int = 1,
    val title: String,
    val streamUrl: String,
    val stillUrl: String = "",
    val plot: String = "",
    val durationText: String = "",
    val containerExtension: String = "mp4",
    val lastWatchedMs: Long = 0L,
    val resumePositionMs: Long = 0L,
    val durationMs: Long = 0L
)

@Entity(tableName = "vod_catalog_sources")
data class VodCatalogSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val manifestUrl: String,
    val isEnabled: Boolean = true,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "epg_sources")
data class EpgSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val isEnabled: Boolean = true,
    val programCount: Int = 0,
    val lastSyncedMs: Long = 0L,
    val lastError: String = "",
    val addedAtMs: Long = System.currentTimeMillis()
)
