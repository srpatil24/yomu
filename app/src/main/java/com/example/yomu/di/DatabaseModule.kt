package com.example.yomu.di

import android.content.Context
import androidx.room.Room
import com.example.yomu.data.local.AppDatabase
import com.example.yomu.data.dao.ChapterDao
import com.example.yomu.data.dao.NovelDao
import com.example.yomu.data.dao.ReadingHistoryDao
import com.example.yomu.data.dao.ExtensionDao
import com.example.yomu.data.dao.DownloadTaskDao
import com.example.yomu.data.dao.TrackedRepoDao
import com.example.yomu.data.dao.RepoExtensionDao
import com.example.yomu.data.dao.UpdateDao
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
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "yomu-db"
        )
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7
            )
            .build()
    }

    @Provides
    fun provideNovelDao(appDatabase: AppDatabase): NovelDao {
        return appDatabase.novelDao()
    }

    @Provides
    fun provideChapterDao(appDatabase: AppDatabase): ChapterDao {
        return appDatabase.chapterDao()
    }

    @Provides
    fun provideReadingHistoryDao(appDatabase: AppDatabase): ReadingHistoryDao {
        return appDatabase.readingHistoryDao()
    }

    @Provides
    fun provideExtensionDao(appDatabase: AppDatabase): ExtensionDao {
        return appDatabase.extensionDao()
    }

    @Provides
    fun provideDownloadTaskDao(appDatabase: AppDatabase): DownloadTaskDao {
        return appDatabase.downloadTaskDao()
    }

    @Provides
    fun provideTrackedRepoDao(appDatabase: AppDatabase): TrackedRepoDao {
        return appDatabase.trackedRepoDao()
    }

    @Provides
    fun provideRepoExtensionDao(appDatabase: AppDatabase): RepoExtensionDao {
        return appDatabase.repoExtensionDao()
    }

    @Provides
    fun provideUpdateDao(appDatabase: AppDatabase): UpdateDao {
        return appDatabase.updateDao()
    }
} 