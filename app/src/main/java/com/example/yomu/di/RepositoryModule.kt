package com.example.yomu.di

import com.example.yomu.data.dao.ChapterDao
import com.example.yomu.data.dao.NovelDao
import com.example.yomu.data.dao.ReadingHistoryDao
import com.example.yomu.extensions.ExtensionManager
import com.example.yomu.repository.NovelRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideNovelRepository(
        novelDao: NovelDao,
        chapterDao: ChapterDao,
        readingHistoryDao: ReadingHistoryDao,
        extensionManager: ExtensionManager
    ): NovelRepository {
        return NovelRepository(novelDao, chapterDao, readingHistoryDao, extensionManager)
    }
} 