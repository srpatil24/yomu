package com.example.yomu.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.yomu.data.dao.ChapterDao
import com.example.yomu.data.dao.NovelDao
import com.example.yomu.data.dao.ReadingHistoryDao
import com.example.yomu.data.dao.ExtensionDao
import com.example.yomu.data.dao.DownloadTaskDao
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.data.entities.ReadingHistory
import com.example.yomu.data.entities.Extension
import com.example.yomu.data.entities.DownloadTask

@Database(
    entities = [
        Novel::class,
        Chapter::class,
        ReadingHistory::class,
        Extension::class,
        DownloadTask::class
    ],
    version = 2
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun novelDao(): NovelDao
    abstract fun chapterDao(): ChapterDao
    abstract fun readingHistoryDao(): ReadingHistoryDao
    abstract fun extensionDao(): ExtensionDao
    abstract fun downloadTaskDao(): DownloadTaskDao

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
    }
} 