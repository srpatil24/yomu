package com.example.yomu.di

import android.content.Context
import androidx.room.Room
import com.example.yomu.data.database.YomuDatabase
import com.example.yomu.extensions.ExtensionManager
import com.example.yomu.network.HttpClient
import com.example.yomu.repository.NovelRepository
import kotlinx.coroutines.Dispatchers

/**
 * Simple ServiceLocator to replace Hilt temporarily
 * This provides manual dependency injection
 */
object ServiceLocator {
    
    private var database: YomuDatabase? = null
    private var httpClient: HttpClient? = null
    private var extensionManager: ExtensionManager? = null
    private var novelRepository: NovelRepository? = null
    
    fun provideDatabase(context: Context): YomuDatabase {
        return database ?: synchronized(this) {
            database ?: Room.databaseBuilder(
                context.applicationContext,
                YomuDatabase::class.java,
                YomuDatabase.DATABASE_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
                .also { database = it }
        }
    }
    
    fun provideHttpClient(): HttpClient {
        return httpClient ?: synchronized(this) {
            httpClient ?: HttpClient().also { httpClient = it }
        }
    }
    
    fun provideExtensionManager(context: Context): ExtensionManager {
        return extensionManager ?: synchronized(this) {
            val db = provideDatabase(context)
            val http = provideHttpClient()
            extensionManager ?: ExtensionManager(
                context = context,
                extensionDao = db.extensionDao(),
                httpClient = http,
                ioDispatcher = Dispatchers.IO
            ).also { extensionManager = it }
        }
    }
    
    fun provideNovelRepository(context: Context): NovelRepository {
        return novelRepository ?: synchronized(this) {
            val db = provideDatabase(context)
            val extensions = provideExtensionManager(context)
            novelRepository ?: NovelRepository(
                novelDao = db.novelDao(),
                chapterDao = db.chapterDao(),
                readingHistoryDao = db.readingHistoryDao(),
                extensionManager = extensions,
                ioDispatcher = Dispatchers.IO
            ).also { novelRepository = it }
        }
    }
    
    // Reset for testing
    fun resetDatabase() {
        database = null
    }
} 