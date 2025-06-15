package com.example.yomu.data.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import android.content.Context
import com.example.yomu.data.converters.Converters
import com.example.yomu.data.dao.*
import com.example.yomu.data.entities.*

@Database(
    entities = [
        Novel::class,
        Chapter::class,
        ReadingHistory::class,
        ExtensionInfo::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class YomuDatabase : RoomDatabase() {
    
    abstract fun novelDao(): NovelDao
    abstract fun chapterDao(): ChapterDao
    abstract fun readingHistoryDao(): ReadingHistoryDao
    abstract fun extensionDao(): ExtensionDao
    
    companion object {
        const val DATABASE_NAME = "yomu_database"
        
        @Volatile
        private var INSTANCE: YomuDatabase? = null
        
        fun getDatabase(context: Context): YomuDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    YomuDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
} 