package com.travelpilot.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TripEntity::class,
        ItineraryItemEntity::class,
        BudgetExpenseEntity::class,
        WatchedFlightEntity::class,
        CommunityPostEntity::class,
        CommunityCommentEntity::class,
        PixelWalkStampEntity::class,
        EtiquetteProgressEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class TravelDatabase : RoomDatabase() {
    abstract fun travelDao(): TravelDao

    companion object {
        @Volatile
        private var INSTANCE: TravelDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `community_posts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `authorName` TEXT NOT NULL,
                        `authorBadge` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `destinationCity` TEXT NOT NULL,
                        `bannerKey` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `sharedPrompt` TEXT,
                        `tripDays` INTEGER NOT NULL,
                        `tripBudgetKrw` INTEGER NOT NULL,
                        `likeCount` INTEGER NOT NULL,
                        `isLiked` INTEGER NOT NULL,
                        `isMine` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `community_comments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `postId` INTEGER NOT NULL,
                        `authorName` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `isMine` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`postId`) REFERENCES `community_posts`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_community_comments_postId` ON `community_comments` (`postId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pixel_walk_stamps` (
                        `objectId` TEXT NOT NULL PRIMARY KEY,
                        `roomId` TEXT NOT NULL,
                        `stampedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `etiquette_progress` (
                        `scenarioId` TEXT NOT NULL PRIMARY KEY,
                        `roomId` TEXT NOT NULL,
                        `isPassed` INTEGER NOT NULL,
                        `bestScore` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): TravelDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TravelDatabase::class.java,
                    "travel_pilot_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
