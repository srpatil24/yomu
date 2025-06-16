package com.example.yomu.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.yomu.data.dao.ChapterDao
import com.example.yomu.data.dao.NovelDao
import com.example.yomu.data.dao.ReadingHistoryDao
import com.example.yomu.data.dao.ExtensionDao
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.data.entities.ReadingHistory
import com.example.yomu.data.entities.Extension

@Database(entities = [Novel::class, Chapter::class, ReadingHistory::class, Extension::class], version = 1)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun novelDao(): NovelDao
    abstract fun chapterDao(): ChapterDao
    abstract fun readingHistoryDao(): ReadingHistoryDao
    abstract fun extensionDao(): ExtensionDao
} 