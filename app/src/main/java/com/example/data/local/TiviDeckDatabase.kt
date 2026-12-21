package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        ChannelEntity::class,
        EpgProgramEntity::class,
        FollowedSportsItemEntity::class,
        ScheduledRecordingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TiviDeckDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun channelDao(): ChannelDao
    abstract fun epgDao(): EpgDao
    abstract fun followedSportsDao(): FollowedSportsDao
    abstract fun scheduledRecordingDao(): ScheduledRecordingDao

    companion object {
        @Volatile
        private var INSTANCE: TiviDeckDatabase? = null

        fun getInstance(context: Context): TiviDeckDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TiviDeckDatabase::class.java,
                    "tivideck.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
