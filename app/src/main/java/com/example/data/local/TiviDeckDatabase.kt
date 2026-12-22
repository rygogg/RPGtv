package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        ChannelEntity::class,
        EpgProgramEntity::class,
        FollowedSportsItemEntity::class,
        ScheduledRecordingEntity::class,
        VodMovieEntity::class,
        VodSeriesEntity::class,
        VodEpisodeEntity::class,
        VodCatalogSourceEntity::class,
        EpgSourceEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TiviDeckDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun channelDao(): ChannelDao
    abstract fun epgDao(): EpgDao
    abstract fun epgSourceDao(): EpgSourceDao
    abstract fun followedSportsDao(): FollowedSportsDao
    abstract fun scheduledRecordingDao(): ScheduledRecordingDao
    abstract fun vodMovieDao(): VodMovieDao
    abstract fun vodSeriesDao(): VodSeriesDao
    abstract fun vodEpisodeDao(): VodEpisodeDao
    abstract fun vodCatalogSourceDao(): VodCatalogSourceDao

    companion object {
        @Volatile
        private var INSTANCE: TiviDeckDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE playlists ADD COLUMN movieCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE playlists ADD COLUMN seriesCount INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vod_movies` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `playlistId` INTEGER NOT NULL,
                        `playlistName` TEXT NOT NULL,
                        `externalId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `streamUrl` TEXT NOT NULL,
                        `posterUrl` TEXT NOT NULL,
                        `backdropUrl` TEXT NOT NULL,
                        `plot` TEXT NOT NULL,
                        `year` TEXT NOT NULL,
                        `rating` REAL NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `qualityTag` TEXT NOT NULL,
                        `containerExtension` TEXT NOT NULL,
                        `streamingServiceTag` TEXT NOT NULL,
                        `addedAtMs` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `lastWatchedMs` INTEGER NOT NULL,
                        `resumePositionMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_movies_playlistId` ON `vod_movies` (`playlistId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_movies_categoryName` ON `vod_movies` (`categoryName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_movies_streamingServiceTag` ON `vod_movies` (`streamingServiceTag`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_movies_isFavorite` ON `vod_movies` (`isFavorite`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_movies_lastWatchedMs` ON `vod_movies` (`lastWatchedMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_movies_addedAtMs` ON `vod_movies` (`addedAtMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vod_series` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `playlistId` INTEGER NOT NULL,
                        `playlistName` TEXT NOT NULL,
                        `externalId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `posterUrl` TEXT NOT NULL,
                        `backdropUrl` TEXT NOT NULL,
                        `plot` TEXT NOT NULL,
                        `year` TEXT NOT NULL,
                        `rating` REAL NOT NULL,
                        `genre` TEXT NOT NULL,
                        `cast` TEXT NOT NULL,
                        `streamingServiceTag` TEXT NOT NULL,
                        `addedAtMs` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `lastWatchedMs` INTEGER NOT NULL,
                        `episodeCount` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_series_playlistId` ON `vod_series` (`playlistId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_series_categoryName` ON `vod_series` (`categoryName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_series_streamingServiceTag` ON `vod_series` (`streamingServiceTag`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_series_isFavorite` ON `vod_series` (`isFavorite`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_series_lastWatchedMs` ON `vod_series` (`lastWatchedMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_series_addedAtMs` ON `vod_series` (`addedAtMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vod_episodes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `seriesId` INTEGER NOT NULL,
                        `playlistId` INTEGER NOT NULL,
                        `externalId` TEXT NOT NULL,
                        `seasonNumber` INTEGER NOT NULL,
                        `episodeNumber` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `streamUrl` TEXT NOT NULL,
                        `stillUrl` TEXT NOT NULL,
                        `plot` TEXT NOT NULL,
                        `durationText` TEXT NOT NULL,
                        `containerExtension` TEXT NOT NULL,
                        `lastWatchedMs` INTEGER NOT NULL,
                        `resumePositionMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_episodes_seriesId` ON `vod_episodes` (`seriesId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_episodes_playlistId` ON `vod_episodes` (`playlistId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vod_episodes_seasonNumber` ON `vod_episodes` (`seasonNumber`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vod_catalog_sources` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `manifestUrl` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `addedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `epg_sources` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `programCount` INTEGER NOT NULL,
                        `lastSyncedMs` INTEGER NOT NULL,
                        `lastError` TEXT NOT NULL,
                        `addedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): TiviDeckDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TiviDeckDatabase::class.java,
                    "tivideck.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
