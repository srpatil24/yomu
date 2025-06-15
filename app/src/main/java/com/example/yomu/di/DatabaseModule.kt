package com.example.yomu.di

import android.content.Context
import androidx.room.Room
import com.example.yomu.data.database.YomuDatabase
import com.example.yomu.data.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideYomuDatabase(@ApplicationContext context: Context): YomuDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            YomuDatabase::class.java,
            YomuDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }
    
    @Provides
    fun provideNovelDao(database: YomuDatabase): NovelDao {
        return database.novelDao()
    }
    
    @Provides
    fun provideChapterDao(database: YomuDatabase): ChapterDao {
        return database.chapterDao()
    }
    
    @Provides
    fun provideReadingHistoryDao(database: YomuDatabase): ReadingHistoryDao {
        return database.readingHistoryDao()
    }
    
    @Provides
    fun provideExtensionDao(database: YomuDatabase): ExtensionDao {
        return database.extensionDao()
    }
} 