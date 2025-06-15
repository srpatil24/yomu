package com.example.yomu.di

import android.content.Context
import android.util.Log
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
    
    private const val TAG = "ServiceLocator"
    private var database: YomuDatabase? = null
    private var httpClient: HttpClient? = null
    private var extensionManager: ExtensionManager? = null
    private var novelRepository: NovelRepository? = null
    
    fun provideDatabase(context: Context): YomuDatabase {
        return database ?: synchronized(this) {
            database ?: try {
                Log.d(TAG, "Creating database...")
                Room.databaseBuilder(
                    context.applicationContext,
                    YomuDatabase::class.java,
                    YomuDatabase.DATABASE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { 
                        database = it 
                        Log.d(TAG, "Database created successfully")
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create database", e)
                throw e
            }
        }
    }
    
    fun provideHttpClient(): HttpClient {
        return httpClient ?: synchronized(this) {
            httpClient ?: try {
                Log.d(TAG, "Creating HttpClient...")
                HttpClient().also { 
                    httpClient = it
                    Log.d(TAG, "HttpClient created successfully")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create HttpClient", e)
                throw e
            }
        }
    }
    
    fun provideExtensionManager(context: Context): ExtensionManager {
        return extensionManager ?: synchronized(this) {
            try {
                Log.d(TAG, "Creating ExtensionManager...")
                val db = provideDatabase(context)
                val http = provideHttpClient()
                extensionManager ?: ExtensionManager(
                    context = context,
                    extensionDao = db.extensionDao(),
                    httpClient = http,
                    ioDispatcher = Dispatchers.IO
                ).also { 
                    extensionManager = it
                    Log.d(TAG, "ExtensionManager created successfully")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create ExtensionManager", e)
                throw e
            }
        }
    }
    
    fun provideNovelRepository(context: Context): NovelRepository {
        return novelRepository ?: synchronized(this) {
            try {
                Log.d(TAG, "Creating NovelRepository...")
                val db = provideDatabase(context)
                val extensions = provideExtensionManager(context)
                novelRepository ?: NovelRepository(
                    novelDao = db.novelDao(),
                    chapterDao = db.chapterDao(),
                    readingHistoryDao = db.readingHistoryDao(),
                    extensionManager = extensions,
                    ioDispatcher = Dispatchers.IO
                ).also { 
                    novelRepository = it
                    Log.d(TAG, "NovelRepository created successfully")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create NovelRepository", e)
                throw e
            }
        }
    }
    
    // Reset for testing
    fun resetDatabase() {
        database = null
    }
} 