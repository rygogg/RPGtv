package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class GroupCount(
    val groupTitle: String,
    val channelCount: Int
)

data class VodCategoryCount(
    val categoryName: String,
    val itemCount: Int
)

data class ServiceCount(
    val streamingServiceTag: String,
    val itemCount: Int
)

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY lastUpdatedMs DESC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE isEnabled = 1")
    suspend fun getEnabledPlaylists(): List<PlaylistEntity>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playlist: PlaylistEntity): Long

    @Update
    suspend fun update(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET epgUrl = :epgUrl WHERE id = :id")
    suspend fun updateEpgUrl(id: Long, epgUrl: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ChannelDao {
    @Query("SELECT COUNT(*) FROM channels WHERE isHidden = 0")
    fun observeTotalVisibleCount(): Flow<Int>

    @Query(
        "SELECT groupTitle, COUNT(*) AS channelCount FROM channels WHERE isHidden = 0 GROUP BY groupTitle ORDER BY groupTitle ASC"
    )
    fun observeGroupCounts(): Flow<List<GroupCount>>

    @Query("SELECT * FROM channels WHERE isHidden = 0 ORDER BY channelNumber ASC, name ASC LIMIT :limit")
    fun observeVisibleChannelsLimited(limit: Int = 500): Flow<List<ChannelEntity>>

    @Query(
        "SELECT * FROM channels WHERE isHidden = 0 AND playlistId = :playlistId ORDER BY channelNumber ASC, name ASC LIMIT :limit"
    )
    fun observeByPlaylistLimited(playlistId: Long, limit: Int = 500): Flow<List<ChannelEntity>>

    @Query(
        "SELECT * FROM channels WHERE isHidden = 0 AND groupTitle = :groupTitle COLLATE NOCASE ORDER BY channelNumber ASC, name ASC LIMIT :limit"
    )
    fun observeByGroupLimited(groupTitle: String, limit: Int = 500): Flow<List<ChannelEntity>>

    @Query(
        "SELECT * FROM channels WHERE isHidden = 0 AND (catchupDays > 0 OR catchupType != '') ORDER BY channelNumber ASC, name ASC LIMIT :limit"
    )
    fun observeCatchupLimited(limit: Int = 500): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE isHidden = 0 AND (
            groupTitle LIKE '%sport%' OR groupTitle LIKE '%soccer%' OR
            groupTitle LIKE '%nfl%' OR groupTitle LIKE '%nba%' OR groupTitle LIKE '%mlb%'
        )
        ORDER BY channelNumber ASC, name ASC
        LIMIT :limit
        """
    )
    fun observeSportsGroupChannelsLimited(limit: Int = 400): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE isHidden = 0 AND (
            name LIKE '%espn%' OR name LIKE '%fox%' OR name LIKE '%fs1%' OR
            name LIKE '%cbs%' OR name LIKE '%nbc%' OR name LIKE '%abc%'
        )
        ORDER BY channelNumber ASC, name ASC
        LIMIT :limit
        """
    )
    fun observeBroadcastSportsChannelsLimited(limit: Int = 300): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE isHidden = 0 AND (
            name LIKE '%tnt%' OR name LIKE '%tbs%' OR name LIKE '%bein%' OR
            name LIKE '%sky%' OR name LIKE '%btn%' OR name LIKE '%sec%'
        )
        ORDER BY channelNumber ASC, name ASC
        LIMIT :limit
        """
    )
    fun observeCableSportsChannelsLimited(limit: Int = 250): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE isHidden = 0 AND (
            groupTitle LIKE '%nhl%' OR groupTitle LIKE '%ppv%' OR groupTitle LIKE '%ufc%' OR
            name LIKE '%dazn%' OR name LIKE '%peacock%' OR name LIKE '%paramount%'
        )
        ORDER BY channelNumber ASC, name ASC
        LIMIT :limit
        """
    )
    fun observeEventSportsChannelsLimited(limit: Int = 300): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE isHidden = 0 AND (
            name LIKE '%mls%' OR name LIKE '%f1%' OR name LIKE '%golf%' OR
            name LIKE '%tennis%' OR name LIKE '%tudn%' OR name LIKE '%usa%'
        )
        ORDER BY channelNumber ASC, name ASC
        LIMIT :limit
        """
    )
    fun observeSpecialtySportsChannelsLimited(limit: Int = 250): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE isHidden = 0 AND (
            name LIKE '%' || :query || '%' OR
            groupTitle LIKE '%' || :query || '%' OR
            tvgName LIKE '%' || :query || '%'
        )
        ORDER BY channelNumber ASC, name ASC
        LIMIT :limit
        """
    )
    fun observeSearchLimited(query: String, limit: Int = 300): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE isHidden = 0 AND (
            name LIKE '%' || :query || '%' OR
            groupTitle LIKE '%' || :query || '%' OR
            tvgName LIKE '%' || :query || '%'
        )
        ORDER BY channelNumber ASC, name ASC
        LIMIT :limit
        """
    )
    suspend fun searchChannelsOnce(query: String, limit: Int = 40): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE isFavorite = 1 AND isHidden = 0 ORDER BY channelNumber ASC, name ASC LIMIT 500")
    fun observeFavorites(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE lastWatchedMs > 0 AND isHidden = 0 ORDER BY lastWatchedMs DESC LIMIT 30")
    fun observeRecentlyWatched(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE isHidden = 0 ORDER BY channelNumber ASC, name ASC LIMIT :limit")
    suspend fun getFirstVisibleOnce(limit: Int = 20): List<ChannelEntity>

    @Query("SELECT DISTINCT LOWER(tvgId) FROM channels WHERE isHidden = 0 AND tvgId != ''")
    suspend fun getDistinctLowerTvgIds(): List<String>

    @Query("SELECT * FROM channels WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ChannelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<ChannelEntity>)

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteByPlaylist(playlistId: Long)

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: Long, isFavorite: Boolean)

    @Query("UPDATE channels SET isHidden = :isHidden WHERE id = :channelId")
    suspend fun setHidden(channelId: Long, isHidden: Boolean)

    @Query("UPDATE channels SET lastWatchedMs = :timestampMs WHERE id = :channelId")
    suspend fun markWatched(channelId: Long, timestampMs: Long)

    @Query("UPDATE channels SET lastWatchedMs = 0")
    suspend fun clearAllWatchHistory()

    @Query("SELECT * FROM channels WHERE lastWatchedMs > 0 AND isHidden = 0 ORDER BY lastWatchedMs DESC LIMIT 1")
    suspend fun getLastWatchedChannelOnce(): ChannelEntity?

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun countAll(): Int
}

@Dao
interface VodMovieDao {
    @Query("SELECT COUNT(*) FROM vod_movies")
    fun observeTotalCount(): Flow<Int>

    @Query(
        "SELECT categoryName, COUNT(*) AS itemCount FROM vod_movies GROUP BY categoryName ORDER BY itemCount DESC, categoryName ASC LIMIT 120"
    )
    fun observeCategoryCounts(): Flow<List<VodCategoryCount>>

    @Query(
        "SELECT streamingServiceTag, COUNT(*) AS itemCount FROM vod_movies WHERE streamingServiceTag != '' GROUP BY streamingServiceTag ORDER BY itemCount DESC"
    )
    fun observeServiceCounts(): Flow<List<ServiceCount>>

    @Query("SELECT * FROM vod_movies ORDER BY addedAtMs DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 150): Flow<List<VodMovieEntity>>

    @Query("SELECT * FROM vod_movies ORDER BY rating DESC, addedAtMs DESC LIMIT :limit")
    fun observeTopRated(limit: Int = 150): Flow<List<VodMovieEntity>>

    @Query("SELECT * FROM vod_movies ORDER BY title ASC LIMIT :limit")
    fun observeAlphabetical(limit: Int = 150): Flow<List<VodMovieEntity>>

    @Query("SELECT * FROM vod_movies ORDER BY year DESC, rating DESC LIMIT :limit")
    fun observeByYear(limit: Int = 150): Flow<List<VodMovieEntity>>

    @Query("SELECT * FROM vod_movies WHERE categoryName = :category COLLATE NOCASE ORDER BY addedAtMs DESC, title ASC LIMIT :limit")
    fun observeByCategory(category: String, limit: Int = 200): Flow<List<VodMovieEntity>>

    @Query("SELECT * FROM vod_movies WHERE streamingServiceTag = :serviceTag COLLATE NOCASE ORDER BY addedAtMs DESC, title ASC LIMIT :limit")
    fun observeByService(serviceTag: String, limit: Int = 200): Flow<List<VodMovieEntity>>

    @Query("SELECT * FROM vod_movies WHERE isFavorite = 1 ORDER BY addedAtMs DESC, title ASC LIMIT 200")
    fun observeFavorites(): Flow<List<VodMovieEntity>>

    @Query("SELECT * FROM vod_movies WHERE lastWatchedMs > 0 ORDER BY lastWatchedMs DESC LIMIT 25")
    fun observeContinueWatching(): Flow<List<VodMovieEntity>>

    @Query(
        """
        SELECT * FROM vod_movies
        WHERE title LIKE '%' || :query || '%' OR categoryName LIKE '%' || :query || '%'
        ORDER BY rating DESC, title ASC
        LIMIT :limit
        """
    )
    fun observeSearch(query: String, limit: Int = 150): Flow<List<VodMovieEntity>>

    @Query("SELECT * FROM vod_movies WHERE title LIKE '%' || :query || '%' ORDER BY rating DESC LIMIT :limit")
    suspend fun searchOnce(query: String, limit: Int = 10): List<VodMovieEntity>

    @Query("SELECT * FROM vod_movies WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VodMovieEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movies: List<VodMovieEntity>)

    @Update
    suspend fun update(movie: VodMovieEntity)

    @Query("UPDATE vod_movies SET isFavorite = :isFavorite WHERE id = :movieId")
    suspend fun setFavorite(movieId: Long, isFavorite: Boolean)

    @Query(
        "UPDATE vod_movies SET lastWatchedMs = :timestampMs, resumePositionMs = :positionMs, durationMs = :durationMs WHERE id = :movieId"
    )
    suspend fun updateProgress(movieId: Long, timestampMs: Long, positionMs: Long, durationMs: Long)

    @Query("UPDATE vod_movies SET lastWatchedMs = 0, resumePositionMs = 0")
    suspend fun clearAllWatchHistory()

    @Query("DELETE FROM vod_movies WHERE playlistId = :playlistId")
    suspend fun deleteByPlaylist(playlistId: Long)
}

@Dao
interface VodSeriesDao {
    @Query("SELECT COUNT(*) FROM vod_series")
    fun observeTotalCount(): Flow<Int>

    @Query(
        "SELECT categoryName, COUNT(*) AS itemCount FROM vod_series GROUP BY categoryName ORDER BY itemCount DESC, categoryName ASC LIMIT 120"
    )
    fun observeCategoryCounts(): Flow<List<VodCategoryCount>>

    @Query(
        "SELECT streamingServiceTag, COUNT(*) AS itemCount FROM vod_series WHERE streamingServiceTag != '' GROUP BY streamingServiceTag ORDER BY itemCount DESC"
    )
    fun observeServiceCounts(): Flow<List<ServiceCount>>

    @Query("SELECT * FROM vod_series ORDER BY addedAtMs DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 150): Flow<List<VodSeriesEntity>>

    @Query("SELECT * FROM vod_series ORDER BY rating DESC, addedAtMs DESC LIMIT :limit")
    fun observeTopRated(limit: Int = 150): Flow<List<VodSeriesEntity>>

    @Query("SELECT * FROM vod_series ORDER BY title ASC LIMIT :limit")
    fun observeAlphabetical(limit: Int = 150): Flow<List<VodSeriesEntity>>

    @Query("SELECT * FROM vod_series ORDER BY year DESC, rating DESC LIMIT :limit")
    fun observeByYear(limit: Int = 150): Flow<List<VodSeriesEntity>>

    @Query("SELECT * FROM vod_series WHERE categoryName = :category COLLATE NOCASE ORDER BY addedAtMs DESC, title ASC LIMIT :limit")
    fun observeByCategory(category: String, limit: Int = 200): Flow<List<VodSeriesEntity>>

    @Query("SELECT * FROM vod_series WHERE streamingServiceTag = :serviceTag COLLATE NOCASE ORDER BY addedAtMs DESC, title ASC LIMIT :limit")
    fun observeByService(serviceTag: String, limit: Int = 200): Flow<List<VodSeriesEntity>>

    @Query("SELECT * FROM vod_series WHERE isFavorite = 1 ORDER BY addedAtMs DESC, title ASC LIMIT 200")
    fun observeFavorites(): Flow<List<VodSeriesEntity>>

    @Query("SELECT * FROM vod_series WHERE lastWatchedMs > 0 ORDER BY lastWatchedMs DESC LIMIT 25")
    fun observeContinueWatching(): Flow<List<VodSeriesEntity>>

    @Query(
        """
        SELECT * FROM vod_series
        WHERE title LIKE '%' || :query || '%' OR categoryName LIKE '%' || :query || '%'
        ORDER BY rating DESC, title ASC
        LIMIT :limit
        """
    )
    fun observeSearch(query: String, limit: Int = 150): Flow<List<VodSeriesEntity>>

    @Query("SELECT * FROM vod_series WHERE title LIKE '%' || :query || '%' ORDER BY rating DESC LIMIT :limit")
    suspend fun searchOnce(query: String, limit: Int = 10): List<VodSeriesEntity>

    @Query("SELECT * FROM vod_series WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VodSeriesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(series: VodSeriesEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(series: List<VodSeriesEntity>): List<Long>

    @Update
    suspend fun update(series: VodSeriesEntity)

    @Query("UPDATE vod_series SET isFavorite = :isFavorite WHERE id = :seriesId")
    suspend fun setFavorite(seriesId: Long, isFavorite: Boolean)

    @Query("UPDATE vod_series SET lastWatchedMs = :timestampMs WHERE id = :seriesId")
    suspend fun markWatched(seriesId: Long, timestampMs: Long)

    @Query("UPDATE vod_series SET lastWatchedMs = 0")
    suspend fun clearAllWatchHistory()

    @Query("DELETE FROM vod_series WHERE playlistId = :playlistId")
    suspend fun deleteByPlaylist(playlistId: Long)
}

@Dao
interface VodEpisodeDao {
    @Query("SELECT * FROM vod_episodes WHERE seriesId = :seriesId ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeBySeries(seriesId: Long): Flow<List<VodEpisodeEntity>>

    @Query("SELECT * FROM vod_episodes WHERE seriesId = :seriesId ORDER BY seasonNumber ASC, episodeNumber ASC")
    suspend fun getBySeriesOnce(seriesId: Long): List<VodEpisodeEntity>

    @Query("SELECT COUNT(*) FROM vod_episodes WHERE seriesId = :seriesId")
    suspend fun countBySeries(seriesId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(episodes: List<VodEpisodeEntity>)

    @Query(
        "UPDATE vod_episodes SET lastWatchedMs = :timestampMs, resumePositionMs = :positionMs, durationMs = :durationMs WHERE id = :episodeId"
    )
    suspend fun updateProgress(episodeId: Long, timestampMs: Long, positionMs: Long, durationMs: Long)

    @Query("UPDATE vod_episodes SET lastWatchedMs = 0, resumePositionMs = 0")
    suspend fun clearAllWatchHistory()

    @Query("DELETE FROM vod_episodes WHERE seriesId = :seriesId")
    suspend fun deleteBySeries(seriesId: Long)

    @Query("DELETE FROM vod_episodes WHERE playlistId = :playlistId")
    suspend fun deleteByPlaylist(playlistId: Long)
}

@Dao
interface VodCatalogSourceDao {
    @Query("SELECT * FROM vod_catalog_sources ORDER BY addedAtMs DESC")
    fun observeAll(): Flow<List<VodCatalogSourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(source: VodCatalogSourceEntity): Long

    @Query("DELETE FROM vod_catalog_sources WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM vod_catalog_sources WHERE manifestUrl = :url")
    suspend fun countByUrl(url: String): Int
}

@Dao
interface EpgDao {
    @Query(
        "SELECT * FROM epg_programs WHERE endTimeMs >= :windowStartMs AND startTimeMs <= :windowEndMs ORDER BY startTimeMs ASC LIMIT :limit"
    )
    fun observeProgramsInWindow(
        windowStartMs: Long,
        windowEndMs: Long,
        limit: Int = 3000
    ): Flow<List<EpgProgramEntity>>

    @Query(
        "SELECT * FROM epg_programs WHERE endTimeMs >= :windowStartMs AND startTimeMs <= :windowEndMs ORDER BY startTimeMs ASC LIMIT :limit"
    )
    suspend fun getProgramsInWindowOnce(
        windowStartMs: Long,
        windowEndMs: Long,
        limit: Int = 3000
    ): List<EpgProgramEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE endTimeMs < :olderThanMs")
    suspend fun pruneOld(olderThanMs: Long)

    @Query("DELETE FROM epg_programs")
    suspend fun clearAll()
}

@Dao
interface EpgSourceDao {
    @Query("SELECT * FROM epg_sources ORDER BY addedAtMs DESC")
    fun observeAll(): Flow<List<EpgSourceEntity>>

    @Query("SELECT * FROM epg_sources WHERE isEnabled = 1 ORDER BY addedAtMs DESC")
    suspend fun getEnabledOnce(): List<EpgSourceEntity>

    @Query("SELECT * FROM epg_sources WHERE LOWER(url) = LOWER(:url) LIMIT 1")
    suspend fun findByUrl(url: String): EpgSourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(source: EpgSourceEntity): Long

    @Update
    suspend fun update(source: EpgSourceEntity)

    @Query("DELETE FROM epg_sources WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FollowedSportsDao {
    @Query("SELECT * FROM followed_sports ORDER BY addedAtMs DESC")
    fun observeAll(): Flow<List<FollowedSportsItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FollowedSportsItemEntity)

    @Query("DELETE FROM followed_sports WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ScheduledRecordingDao {
    @Query("SELECT * FROM scheduled_recordings ORDER BY startTimeMs ASC")
    fun observeAll(): Flow<List<ScheduledRecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recording: ScheduledRecordingEntity): Long

    @Query("DELETE FROM scheduled_recordings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scheduled_recordings WHERE eventId = :eventId")
    suspend fun deleteByEventId(eventId: String)
}
