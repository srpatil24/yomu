package com.example.yomu.repository

import android.content.Context
import android.util.Log
import androidx.work.WorkManager
import com.example.yomu.data.dao.*
import com.example.yomu.data.entities.*
import com.example.yomu.data.local.AppDatabase
import com.example.yomu.di.IODispatcher
import com.example.yomu.extensions.ExtensionManager
import com.example.yomu.util.AppModeManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NovelRepository @Inject constructor(
    private val novelDao: NovelDao,
    private val chapterDao: ChapterDao,
    private val readingHistoryDao: ReadingHistoryDao,
    private val downloadTaskDao: DownloadTaskDao,
    private val updateDao: UpdateDao,
    private val extensionManager: ExtensionManager,
    private val appModeManager: AppModeManager,
    private val downloadSettingsManager: com.example.yomu.util.DownloadSettingsManager,
    @ApplicationContext private val appContext: Context,
    @IODispatcher private val ioDispatcher: CoroutineDispatcher
) {

    // Novel operations
    fun getBookmarkedNovels(): Flow<List<Novel>> = novelDao.getBookmarkedNovels()

    suspend fun getBookmarkedNovelsOnce(): List<Novel> = withContext(ioDispatcher) {
        novelDao.getBookmarkedNovelsOnce()
    }

    suspend fun getNovelByIdOnce(novelId: String): Novel? = withContext(ioDispatcher) {
        novelDao.getNovelById(novelId)
    }

    fun getNovelById(novelId: String): Flow<Novel?> = novelDao.getNovelByIdFlow(novelId)

    suspend fun insertNovel(novel: Novel) = withContext(ioDispatcher) {
        novelDao.insertNovel(novel)
    }

    suspend fun updateNovel(novel: Novel) = withContext(ioDispatcher) {
        novelDao.updateNovel(novel)
    }

    suspend fun addNovelToLibrary(novel: Novel) = withContext(ioDispatcher) {
        val updatedNovel = novel.copy(
            isBookmarked = true,
            dateAdded = System.currentTimeMillis()
        )
        novelDao.insertNovel(updatedNovel)
        
        // Only fetch chapters from network if not in offline mode
        if (appModeManager.isNetworkAllowed()) {
            try {
                val source = extensionManager.getExtensionSource(novel.sourceId)
                if (source != null) {
                    val chapters = source.getChapterList(novel.url)
                    if (chapters.isNotEmpty()) {
                        chapterDao.insertChapters(chapters.map { it.copy(novelId = novel.id) })
                    }
                }
            } catch (e: Exception) {
                Log.e("NovelRepository", "Failed to fetch chapters for novel ${novel.id}", e)
            }
        }
    }

    // Chapter operations
    fun getChaptersByNovelId(novelId: String): Flow<List<Chapter>> = chapterDao.getChaptersByNovelId(novelId)

    suspend fun getChaptersByNovelIdOnce(novelId: String): List<Chapter> = withContext(ioDispatcher) {
        chapterDao.getChaptersByNovelIdOnce(novelId)
    }

    fun getDownloadedChapters(novelId: String): Flow<List<Chapter>> = chapterDao.getDownloadedChapters(novelId)
    
    suspend fun getChapterById(chapterId: String): Chapter? = withContext(ioDispatcher) {
        chapterDao.getChapterById(chapterId)
    }
    
    suspend fun insertChapters(chapters: List<Chapter>) = withContext(ioDispatcher) {
        chapterDao.insertChapters(chapters)
    }
    
    suspend fun updateChapterContent(chapterId: String, content: String) = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        chapterDao.markChapterDownloaded(chapterId, content, now)
    }
    
    suspend fun loadChapterContentForReading(chapterId: String, content: String) = withContext(ioDispatcher) {
        // Only update content without marking as downloaded - for reading purposes only
        chapterDao.updateChapterContentWithoutDownload(chapterId, content)
    }
    
    suspend fun updateScrollPosition(chapterId: String, scrollPosition: Int) = withContext(ioDispatcher) {
        // Only save progress if not in incognito mode
        if (appModeManager.shouldSaveProgress()) {
            chapterDao.updateScrollPosition(chapterId, scrollPosition)
        }
    }
    
    suspend fun removeChapterDownload(chapterId: String) = withContext(ioDispatcher) {
        chapterDao.removeChapterContent(chapterId)
    }

    // Reading history operations - respect incognito mode
    fun getHistoryByNovelId(novelId: String): Flow<List<ReadingHistory>> = readingHistoryDao.getHistoryByNovelId(novelId)
    
    fun getRecentHistory(): Flow<List<ReadingHistory>> = readingHistoryDao.getRecentHistory()
    
    suspend fun insertReadingHistory(history: ReadingHistory) = withContext(ioDispatcher) {
        // Only track history if not in incognito mode
        if (appModeManager.shouldTrackHistory()) {
            readingHistoryDao.insertHistory(history)
        }
    }
    
    suspend fun getLastReadingSession(novelId: String): ReadingHistory? = withContext(ioDispatcher) {
        // Only return history if not in incognito mode
        if (appModeManager.shouldTrackHistory()) {
            readingHistoryDao.getLastReadingSession(novelId)
        } else {
            null
        }
    }
    
    suspend fun deleteHistoryByNovelId(novelId: String) = withContext(ioDispatcher) {
        readingHistoryDao.deleteHistoryByNovelId(novelId)
    }
    
    suspend fun clearAllHistory() = withContext(ioDispatcher) {
        readingHistoryDao.clearAllHistory()
    }

    // Extension-based operations - respect offline mode
    suspend fun searchNovels(query: String, sourceId: String): Result<List<Novel>> = withContext(ioDispatcher) {
        if (!appModeManager.isNetworkAllowed()) {
            return@withContext Result.failure(OfflineModeException("Search is not available in offline mode"))
        }
        
        try {
            val source = extensionManager.getExtensionSource(sourceId)
            if (source != null) {
                val novels = source.searchNovels(query)
                Result.success(novels)
            } else {
                Result.failure(Exception("Extension source not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getChapterContent(chapterUrl: String, sourceId: String): String = withContext(ioDispatcher) {
        if (!appModeManager.isNetworkAllowed()) {
            throw OfflineModeException("Cannot load chapter content in offline mode")
        }
        
        try {
            val source = extensionManager.getExtensionSource(sourceId)
            if (source != null) {
                source.getChapterContent(chapterUrl)
            } else {
                throw Exception("Extension source not found")
            }
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to fetch chapter content", e)
            throw e
        }
    }

    suspend fun updateReadingProgress(novelId: String, chapterNumber: Int) = withContext(ioDispatcher) {
        // Only save progress if not in incognito mode
        if (appModeManager.shouldSaveProgress()) {
            val timestamp = System.currentTimeMillis()
            novelDao.updateReadingProgress(novelId, chapterNumber, timestamp)
        }
    }

    suspend fun setChapterReadStatus(chapterId: String, isRead: Boolean) = withContext(ioDispatcher) {
        // Only mark as read if not in incognito mode
        if (appModeManager.shouldSaveProgress()) {
            chapterDao.setChapterReadStatus(chapterId, isRead)
        }
    }

    suspend fun setChaptersReadStatus(chapterIds: List<String>, isRead: Boolean) = withContext(ioDispatcher) {
        // Only mark as read if not in incognito mode
        if (appModeManager.shouldSaveProgress() && chapterIds.isNotEmpty()) {
            chapterDao.setChaptersReadStatus(chapterIds, isRead)
        }
    }

    // Download operations - respect offline mode
    suspend fun enqueueChaptersForDownload(novel: Novel, chapters: List<Chapter>) = withContext(ioDispatcher) {
        if (!appModeManager.isNetworkAllowed()) {
            throw OfflineModeException("Downloads are not available in offline mode")
        }
        
        // Filter out chapters that are already queued/downloading/paused
        val existingIds = downloadTaskDao.getAllQueuedChapterIds().toSet()

        val tasks = chapters.filter { it.content.isEmpty() && it.id !in existingIds }.map { ch ->
            DownloadTask(
                extensionId = novel.sourceId,
                novelId = novel.id,
                chapterId = ch.id,
                chapterNumber = ch.chapterNumber,
                novelTitle = novel.title,
                novelAuthor = novel.author
            )
        }
        if (tasks.isNotEmpty()) downloadTaskDao.insertAll(tasks)
        if (!com.example.yomu.util.DownloadSettings.isPaused(appContext)) {
            scheduleWorkerForExtension(novel.sourceId)
        }
    }

    suspend fun downloadSingleChapter(chapterId: String) = withContext(ioDispatcher) {
        if (!appModeManager.isNetworkAllowed()) {
            throw OfflineModeException("Downloads are not available in offline mode")
        }
        
        // Check WiFi-only download restrictions
        if (!downloadSettingsManager.isDownloadAllowed()) {
            throw Exception("Downloads are not allowed: WiFi-only mode enabled or downloads paused")
        }
        
        val chapter = chapterDao.getChapterById(chapterId) ?: return@withContext
        val novel = novelDao.getNovelById(chapter.novelId) ?: return@withContext
        
        try {
            val content = getChapterContent(chapter.url, novel.sourceId)
            if (content.isNotEmpty()) {
                updateChapterContent(chapter.id, content)
            }
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to download chapter $chapterId", e)
            throw e
        }
    }

    // Library refresh operations - respect offline mode
    suspend fun refreshLibrary(progressCallback: (Int, Int) -> Unit = { _, _ -> }): Result<Unit> = withContext(ioDispatcher) {
        if (!appModeManager.isNetworkAllowed()) {
            return@withContext Result.failure(OfflineModeException("Library refresh is not available in offline mode"))
        }
        
        try {
            val novels = novelDao.getBookmarkedNovelsOnce()
            var processed = 0
            val total = novels.size

            for (novel in novels) {
                try {
                    delay(1000) // Rate limiting
                    val source = extensionManager.getExtensionSource(novel.sourceId)
                    if (source != null) {
                        val latestChapters = source.getChapterList(novel.url)
                        val existingChapters = chapterDao.getChaptersByNovelIdOnce(novel.id)
                        val existingChapterNumbers = existingChapters.map { it.chapterNumber }.toSet()

                        val newChapters = latestChapters.filter { 
                            it.chapterNumber !in existingChapterNumbers 
                        }.map { 
                            it.copy(novelId = novel.id) 
                        }

                        if (newChapters.isNotEmpty()) {
                            chapterDao.insertChapters(newChapters)
                            
                            // Track updates only if not in incognito mode
                            if (appModeManager.shouldTrackHistory()) {
                                val updateEntries = newChapters.map { chapter ->
                                    UpdateEntry(
                                        novelId = novel.id,
                                        chapterId = chapter.id,
                                        chapterNumber = chapter.chapterNumber,
                                        chapterTitle = chapter.title,
                                        novelTitle = novel.title,
                                        novelAuthor = novel.author,
                                        novelCoverUrl = novel.coverUrl
                                    )
                                }
                                updateDao.insertUpdates(updateEntries)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w("NovelRepository", "Failed to refresh novel: ${novel.title}", e)
                }
                
                processed++
                progressCallback(processed, total)
            }
            
            // Update timestamp only if not in incognito mode
            if (appModeManager.shouldTrackHistory()) {
                val prefs = appContext.getSharedPreferences("library_prefs", Context.MODE_PRIVATE)
                prefs.edit().putLong("last_library_update", System.currentTimeMillis()).apply()
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Helper methods
    suspend fun scheduleWorkerForExtension(extensionId: String) {
        // Schedule a one-shot DownloadWorker that processes the queue for the given extension.
        // If a worker for the same extension is already running or queued we keep the existing one.
        val workName = "download_worker_" + extensionId
        val data = androidx.work.Data.Builder()
            .putString(com.example.yomu.worker.DownloadWorker.KEY_EXTENSION_ID, extensionId)
            .build()

        val constraints = androidx.work.Constraints.Builder()
            .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
            .build()

        val request = androidx.work.OneTimeWorkRequestBuilder<com.example.yomu.worker.DownloadWorker>()
            .setConstraints(constraints)
            .setInputData(data)
            .addTag(workName)
            .build()

        androidx.work.WorkManager.getInstance(appContext)
            .enqueueUniqueWork(workName, androidx.work.ExistingWorkPolicy.KEEP, request)
    }

    // Rest of the existing methods remain unchanged...
    suspend fun removeFromLibrary(novelId: String): Result<Unit> = withContext(ioDispatcher) {
        try {
            downloadTaskDao.deleteByNovel(novelId)
            chapterDao.deleteChaptersByNovelId(novelId)
            novelDao.deleteNovelById(novelId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getNovelByUrlOnce(novelUrl: String): Novel? = withContext(ioDispatcher) {
        novelDao.getNovelByUrl(novelUrl)
    }

    suspend fun getChapterByNumber(novelId: String, chapterNumber: Int): Chapter? = withContext(ioDispatcher) {
        chapterDao.getChapterByNumber(novelId, chapterNumber)
    }

    suspend fun removeAllChapterDownloads(novelId: String) = withContext(ioDispatcher) {
        downloadTaskDao.deleteByNovel(novelId)
        chapterDao.clearDownloadsByNovel(novelId)
    }

    suspend fun getDownloadedChapterCount(novelId: String): Int = withContext(ioDispatcher) {
        chapterDao.getDownloadedChapterCount(novelId)
    }

    suspend fun getUnreadChapterCount(novelId: String): Int = withContext(ioDispatcher) {
        chapterDao.getUnreadChapterCount(novelId)
    }

    suspend fun hasReadingHistory(novelId: String): Boolean = withContext(ioDispatcher) {
        if (!appModeManager.shouldTrackHistory()) {
            return@withContext false
        }
        val history = getLastReadingSession(novelId)
        history != null
    }

    suspend fun getLastReadTimestamp(novelId: String): Long? = withContext(ioDispatcher) {
        if (!appModeManager.shouldTrackHistory()) {
            return@withContext null
        }
        val history = getLastReadingSession(novelId)
        history?.timestamp
    }

    fun getLibraryNovels(): Flow<List<Novel>> {
        return getBookmarkedNovels()
    }

    fun getQueuedChapterIdsByNovel(novelId: String): Flow<List<String>> {        
        return downloadTaskDao.getChapterIdsByNovel(novelId)
    }

    // Update operations
    fun getRecentUpdates(): Flow<List<UpdateEntry>> {
        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
        return updateDao.getRecentUpdates(thirtyDaysAgo)
    }

    suspend fun getLastLibraryUpdateTimestamp(): Long? = withContext(ioDispatcher) {
        val prefs = appContext.getSharedPreferences("library_prefs", Context.MODE_PRIVATE)
        val timestamp = prefs.getLong("last_library_update", 0L)
        if (timestamp == 0L) null else timestamp
    }

    // Additional methods that were referenced in other classes
    suspend fun deleteNovelsBySource(sourceId: String) = withContext(ioDispatcher) {
        novelDao.deleteNovelsBySource(sourceId)
    }

    suspend fun getNovelDetails(novelUrl: String, sourceId: String): Novel? = withContext(ioDispatcher) {
        if (!appModeManager.isNetworkAllowed()) {
            throw OfflineModeException("Cannot load novel details in offline mode")
        }
        
        try {
            val source = extensionManager.getExtensionSource(sourceId)
            source?.getNovelDetails(novelUrl)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get novel details", e)
            null
        }
    }

    suspend fun getChapterList(novelUrl: String, sourceId: String): List<Chapter> = withContext(ioDispatcher) {
        if (!appModeManager.isNetworkAllowed()) {
            throw OfflineModeException("Cannot load chapter list in offline mode")
        }
        
        try {
            val source = extensionManager.getExtensionSource(sourceId)
            source?.getChapterList(novelUrl) ?: emptyList()
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get chapter list", e)
            emptyList()
        }
    }

    suspend fun refreshNovel(novelId: String): Result<Unit> = withContext(ioDispatcher) {
        if (!appModeManager.isNetworkAllowed()) {
            return@withContext Result.failure(OfflineModeException("Cannot refresh novel in offline mode"))
        }
        
        try {
            val novel = novelDao.getNovelById(novelId) ?: return@withContext Result.failure(Exception("Novel not found"))
            
            val source = extensionManager.getExtensionSource(novel.sourceId)
            if (source != null) {
                val latestChapters = source.getChapterList(novel.url)
                val existingChapters = chapterDao.getChaptersByNovelIdOnce(novel.id)
                val existingChapterNumbers = existingChapters.map { it.chapterNumber }.toSet()

                val newChapters = latestChapters.filter { 
                    it.chapterNumber !in existingChapterNumbers 
                }.map { 
                    it.copy(novelId = novel.id) 
                }

                if (newChapters.isNotEmpty()) {
                    chapterDao.insertChapters(newChapters)
                }
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun scheduleNovelUpdate(novelId: String, novelTitle: String) {
        // Implementation for scheduling novel updates
        // This would use WorkManager to schedule background updates
    }
}

class OfflineModeException(message: String) : Exception(message) 