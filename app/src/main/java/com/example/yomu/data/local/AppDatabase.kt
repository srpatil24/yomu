package com.example.yomu.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.yomu.data.dao.ChapterDao
import com.example.yomu.data.dao.NovelDao
import com.example.yomu.data.dao.ReadingHistoryDao
import com.example.yomu.data.dao.ExtensionDao
import com.example.yomu.data.dao.DownloadTaskDao
import com.example.yomu.data.dao.UpdateDao
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.data.entities.ReadingHistory
import com.example.yomu.data.entities.Extension
import com.example.yomu.data.entities.DownloadTask
import com.example.yomu.data.entities.TrackedRepo
import com.example.yomu.data.entities.RepoExtensionCrossRef
import com.example.yomu.data.entities.UpdateEntry

@Database(
    entities = [
        Novel::class,
        Chapter::class,
        ReadingHistory::class,
        Extension::class,
        DownloadTask::class,
        TrackedRepo::class,
        RepoExtensionCrossRef::class,
        UpdateEntry::class
    ],
    version = 7
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun novelDao(): NovelDao
    abstract fun chapterDao(): ChapterDao
    abstract fun readingHistoryDao(): ReadingHistoryDao
    abstract fun extensionDao(): ExtensionDao
    abstract fun downloadTaskDao(): DownloadTaskDao
    abstract fun trackedRepoDao(): com.example.yomu.data.dao.TrackedRepoDao
    abstract fun repoExtensionDao(): com.example.yomu.data.dao.RepoExtensionDao
    abstract fun updateDao(): UpdateDao

    companion object {
        /**
         * Adds the [DownloadTask] table that backs the download queue feature.
         */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                // Create the new table if it does not already exist.
                db.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS `download_queue` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `extensionId` TEXT NOT NULL,
                            `novelId` TEXT NOT NULL,
                            `chapterId` TEXT NOT NULL,
                            `chapterNumber` INTEGER NOT NULL,
                            `novelTitle` TEXT NOT NULL,
                            `novelAuthor` TEXT NOT NULL,
                            `status` INTEGER NOT NULL,
                            `addedAt` INTEGER NOT NULL
                        )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS `tracked_repo` (
                            `url` TEXT NOT NULL PRIMARY KEY,
                            `lastSynced` INTEGER NOT NULL
                        )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS `repo_extension` (
                            `repoUrl` TEXT NOT NULL,
                            `extensionId` TEXT NOT NULL,
                            PRIMARY KEY(`repoUrl`, `extensionId`)
                        )
                    """.trimIndent()
                )
            }
        }

        /**
         * Adds the isRead column to the chapters table to track read/unread status.
         */
        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chapters ADD COLUMN `isRead` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Adds the isPinned column to the extensions table to track pinned sources.
         */
        val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE extensions ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Adds the update_entries table to track novel/chapter updates.
         */
        val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                        CREATE TABLE IF NOT EXISTS `update_entries` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `novelId` TEXT NOT NULL,
                            `chapterId` TEXT NOT NULL,
                            `chapterNumber` INTEGER NOT NULL,
                            `chapterTitle` TEXT NOT NULL,
                            `novelTitle` TEXT NOT NULL,
                            `novelAuthor` TEXT NOT NULL,
                            `novelCoverUrl` TEXT NOT NULL,
                            `dateFound` INTEGER NOT NULL,
                            FOREIGN KEY(`novelId`) REFERENCES `novels`(`id`) ON DELETE CASCADE,
                            FOREIGN KEY(`chapterId`) REFERENCES `chapters`(`id`) ON DELETE CASCADE
                        )
                    """.trimIndent()
                )
                
                // Create indexes
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_update_entries_novelId` ON `update_entries` (`novelId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_update_entries_chapterId` ON `update_entries` (`chapterId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_update_entries_dateFound` ON `update_entries` (`dateFound`)")
            }
        }
    }
} 