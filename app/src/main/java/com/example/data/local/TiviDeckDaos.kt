package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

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
    @Query("SELECT * FROM channels WHERE isHidden = 0 ORDER BY channelNumber ASC, name ASC")
    fun observeVisibleChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE isFavorite = 1 AND isHidden = 0 ORDER BY channelNumber ASC, name ASC")
    fun observeFavorites(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE lastWatchedMs > 0 AND isHidden = 0 ORDER BY lastWatchedMs DESC LIMIT 30")
    fun observeRecentlyWatched(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId ORDER BY channelNumber ASC, name ASC")
    suspend fun getByPlaylist(playlistId: Long): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE isHidden = 0")
    suspend fun getAllVisibleOnce(): List<ChannelEntity>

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
        "SELECT * FROM epg_programs WHERE endTimeMs >= :windowStartMs AND startTimeMs <= :windowEndMs ORDER BY startTimeMs ASC"
    )
    fun observeProgramsInWindow(windowStartMs: Long, windowEndMs: Long): Flow<List<EpgProgramEntity>>

    @Query(
        "SELECT * FROM epg_programs WHERE endTimeMs >= :windowStartMs AND startTimeMs <= :windowEndMs ORDER BY startTimeMs ASC"
    )
    suspend fun getProgramsInWindowOnce(windowStartMs: Long, windowEndMs: Long): List<EpgProgramEntity>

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
