package com.example.yomu.di

import com.example.yomu.data.dao.ChapterDao
import com.example.yomu.data.dao.DownloadTaskDao
import com.example.yomu.data.dao.NovelDao
import com.example.yomu.data.dao.ReadingHistoryDao
import com.example.yomu.data.dao.UpdateDao
import com.example.yomu.extensions.ExtensionManager
import com.example.yomu.repository.NovelRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideNovelRepository(
        @ApplicationContext context: android.content.Context,
        novelDao: NovelDao,
        chapterDao: ChapterDao,
        readingHistoryDao: ReadingHistoryDao,
        downloadTaskDao: DownloadTaskDao,
        updateDao: UpdateDao,
        extensionManager: ExtensionManager
    ): NovelRepository {
        return NovelRepository(novelDao, chapterDao, readingHistoryDao, downloadTaskDao, updateDao, extensionManager, context)
    }
} 