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
            groupTitle LIKE '%sport%' OR name LIKE '%sport%' OR
            name LIKE '%espn%' OR name LIKE '%fox%' OR name LIKE '%fs1%' OR name LIKE '%fs2%' OR
            name LIKE '%nfl%' OR name LIKE '%nba%' OR name LIKE '%wnba%' OR name LIKE '%mlb%' OR
            name LIKE '%mls%' OR name LIKE '%nhl%' OR name LIKE '%soccer%' OR name LIKE '%football%' OR
            name LIKE '%basketball%' OR name LIKE '%baseball%' OR name LIKE '%softball%' OR
            name LIKE '%volleyball%' OR name LIKE '%btn%' OR name LIKE '%sec%' OR name LIKE '%acc%' OR
            name LIKE '%cbs%' OR name LIKE '%nbc%' OR name LIKE '%abc%' OR name LIKE '%tnt%' OR
            name LIKE '%tbs%' OR name LIKE '%bein%' OR name LIKE '%tudn%' OR name LIKE '%sky%' OR
            name LIKE '%tennis%' OR name LIKE '%golf%' OR name LIKE '%ufc%' OR name LIKE '%peacock%' OR
            name LIKE '%paramount%' OR name LIKE '%usa %' OR groupTitle LIKE '%soccer%' OR
            groupTitle LIKE '%nfl%' OR groupTitle LIKE '%nba%' OR groupTitle LIKE '%mlb%' OR
            groupTitle LIKE '%college%' OR groupTitle LIKE '%ncaa%' OR groupTitle LIKE '%ppv%'
        )
        ORDER BY channelNumber ASC, name ASC
        LIMIT :limit
        """
    )
    fun observeSportsChannelsLimited(limit: Int = 800): Flow<List<ChannelEntity>>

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

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun countAll(): Int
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
