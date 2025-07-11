package com.example.yomu.repository

import com.example.yomu.data.dao.ChapterDao
import com.example.yomu.data.dao.NovelDao
import com.example.yomu.data.dao.ReadingHistoryDao
import com.example.yomu.data.dao.DownloadTaskDao
import com.example.yomu.data.dao.UpdateDao
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.data.entities.ReadingHistory
import com.example.yomu.data.entities.DownloadTask
import com.example.yomu.data.entities.UpdateEntry
import com.example.yomu.extensions.ExtensionManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random
import kotlinx.coroutines.delay

class NovelRepository(
    private val novelDao: NovelDao,
    private val chapterDao: ChapterDao,
    private val readingHistoryDao: ReadingHistoryDao,
    private val downloadTaskDao: DownloadTaskDao,
    private val updateDao: UpdateDao,
    private val extensionManager: ExtensionManager,
    @ApplicationContext private val appContext: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    
    // Novel operations
    fun getAllNovels(): Flow<List<Novel>> = novelDao.getAllNovels()
    
    fun getBookmarkedNovels(): Flow<List<Novel>> = novelDao.getBookmarkedNovels()
    
    fun getRecentlyReadNovels(): Flow<List<Novel>> = novelDao.getRecentlyReadNovels()
    
    fun getNovelById(novelId: String): Flow<Novel?> = novelDao.getNovelByIdFlow(novelId)
    
    suspend fun getNovelByIdOnce(novelId: String): Novel? = withContext(ioDispatcher) {
        novelDao.getNovelById(novelId)
    }
    
    suspend fun insertNovel(novel: Novel) = withContext(ioDispatcher) {
        novelDao.insertNovel(novel)
    }
    
    suspend fun updateNovel(novel: Novel) = withContext(ioDispatcher) {
        novelDao.updateNovel(novel)
    }
    
    suspend fun updateBookmarkStatus(novelId: String, isBookmarked: Boolean) = withContext(ioDispatcher) {
        if (isBookmarked) {
            // If bookmarking, we need the full novel data
            val novel = novelDao.getNovelById(novelId) ?: return@withContext
            addNovelToLibrary(novel)
        } else {
            // If removing bookmark, just remove from library
            removeFromLibrary(novelId)
        }
    }
    
    suspend fun updateReadingProgress(novelId: String, chapterNumber: Int) = withContext(ioDispatcher) {
        val timestamp = System.currentTimeMillis()
        novelDao.updateReadingProgress(novelId, chapterNumber, timestamp)
    }
    
    suspend fun deleteNovel(novel: Novel) = withContext(ioDispatcher) {
        novelDao.deleteNovel(novel)
    }
    
    suspend fun deleteNovelsBySource(sourceId: String) = withContext(ioDispatcher) {
        novelDao.deleteNovelsBySource(sourceId)
    }
    
    // Chapter operations
    fun getChaptersByNovelId(novelId: String): Flow<List<Chapter>> = chapterDao.getChaptersByNovelId(novelId)
    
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
    
    suspend fun updateScrollPosition(chapterId: String, scrollPosition: Int) = withContext(ioDispatcher) {
        chapterDao.updateScrollPosition(chapterId, scrollPosition)
    }
    
    suspend fun removeChapterDownload(chapterId: String) = withContext(ioDispatcher) {
        chapterDao.removeChapterContent(chapterId)
    }
    
    // Reading history operations
    fun getHistoryByNovelId(novelId: String): Flow<List<ReadingHistory>> = readingHistoryDao.getHistoryByNovelId(novelId)
    
    fun getRecentHistory(): Flow<List<ReadingHistory>> = readingHistoryDao.getRecentHistory()
    
    suspend fun insertReadingHistory(history: ReadingHistory) = withContext(ioDispatcher) {
        readingHistoryDao.insertHistory(history)
    }
    
    suspend fun getLastReadingSession(novelId: String): ReadingHistory? = withContext(ioDispatcher) {
        readingHistoryDao.getLastReadingSession(novelId)
    }
    
    suspend fun deleteHistoryByNovelId(novelId: String) = withContext(ioDispatcher) {
        readingHistoryDao.deleteHistoryByNovelId(novelId)
    }
    
    suspend fun clearAllHistory() = withContext(ioDispatcher) {
        readingHistoryDao.clearAllHistory()
    }
    
    // Extension-based operations
    suspend fun searchNovels(query: String, extensionId: String? = null): List<Novel> = withContext(ioDispatcher) {
        val results = mutableListOf<Novel>()
        
        if (extensionId != null) {
            // Search in specific extension
            val source = extensionManager.getExtensionSource(extensionId)
            source?.let { 
                try {
                    results.addAll(it.searchNovels(query))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } else {
            // Search across all enabled extensions
            val sources = extensionManager.getAllExtensionSources()
            for (source in sources) {
                try {
                    results.addAll(source.searchNovels(query))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        
        results
    }
    
    suspend fun getNovelDetails(novelUrl: String, extensionId: String): Novel? = withContext(ioDispatcher) {
        val source = extensionManager.getExtensionSource(extensionId)
        try {
            source?.getNovelDetails(novelUrl)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    suspend fun getChapterList(novelUrl: String, extensionId: String): List<Chapter> = withContext(ioDispatcher) {
        val source = extensionManager.getExtensionSource(extensionId)
        try {
            source?.getChapterList(novelUrl) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    suspend fun getChapterContent(chapterUrl: String, extensionId: String): String = withContext(ioDispatcher) {
        val source = extensionManager.getExtensionSource(extensionId)
        try {
            source?.getChapterContent(chapterUrl) ?: ""
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }
    
    suspend fun getPopularNovels(extensionId: String): List<Novel> = withContext(ioDispatcher) {
        val source = extensionManager.getExtensionSource(extensionId)
        try {
            source?.getPopularNovels() ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    suspend fun getLatestNovels(extensionId: String): List<Novel> = withContext(ioDispatcher) {
        val source = extensionManager.getExtensionSource(extensionId)
        try {
            source?.getLatestNovels() ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    // Combined operations
    // Guard to avoid parallel bulk refreshes
    private val bulkRefreshing = AtomicBoolean(false)

    suspend fun refreshLibrary(onProgress: ((processed: Int, total: Int) -> Unit)? = null): Result<Unit> = withContext(ioDispatcher) {
        if (!bulkRefreshing.compareAndSet(false, true)) {
            return@withContext Result.failure(Exception("Bulk refresh already running"))
        }
        try {
            val novels = novelDao.getAllBookmarkedOnce()
            val total = novels.size
            if (total == 0) return@withContext Result.success(Unit)

            // Group by source then create round-robin queue
            val bySource = novels.groupBy { it.sourceId }.mapValues { it.value.toMutableList() }
            val sourceIds = bySource.keys.toList()

            var processed = 0
            var consecutiveErrors = 0

            while (bySource.values.any { it.isNotEmpty() }) {
                for (src in sourceIds) {
                    val list = bySource[src] ?: continue
                    if (list.isEmpty()) continue
                    val novel = list.removeAt(0)

                    val res = refreshNovel(novel.id)
                    if (res.isFailure) {
                        consecutiveErrors++
                        Log.w("LibraryRefresh", "Failed refresh ${novel.title}: ${res.exceptionOrNull()?.message}")
                        if (consecutiveErrors >= 5) {
                            Log.e("LibraryRefresh", "Aborting bulk refresh after repeated errors")
                            return@withContext Result.failure(Exception("Bulk refresh aborted"))
                        }
                    } else {
                        consecutiveErrors = 0
                    }

                    processed++
                    onProgress?.invoke(processed, total)

                    // Random delay 1–3 s
                    delay(Random.nextLong(1_000L, 3_000L))
                }
            }

            Log.d("LibraryRefresh", "Bulk refresh completed: $processed/$total novels updated")
            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        } finally {
            bulkRefreshing.set(false)
        }
    }

    suspend fun refreshNovel(novelId: String): Result<Unit> = withContext(ioDispatcher) {
        try {
            val novel = novelDao.getNovelById(novelId) ?: return@withContext Result.failure(Exception("Novel not found"))

            // Update novel meta ------------------------------------------
            val details = getNovelDetails(novel.url, novel.sourceId)
            val updatedNovel = novel.copy(
                title = details?.title?.takeIf { it.isNotBlank() } ?: novel.title,
                author = details?.author?.takeIf { it.isNotBlank() } ?: novel.author,
                coverUrl = details?.coverUrl?.takeIf { it.isNotBlank() } ?: novel.coverUrl,
                description = details?.description ?: novel.description,
                status = details?.status ?: novel.status,
                genres = if (details?.genres?.isNullOrEmpty() == false) details.genres else novel.genres
            )
            novelDao.updateNovel(updatedNovel)

            // Merge chapters ---------------------------------------------
            val localChapters = chapterDao.getChaptersByNovelIdOnce(novelId)
            val byUrl = localChapters.associateBy { it.url }
            val byNum = localChapters.associateBy { it.chapterNumber }

            val remote = getChapterList(novel.url, novel.sourceId)

            val seenIds = mutableSetOf<String>()
            val toInsert = mutableListOf<Chapter>()
            val toUpdate = mutableListOf<Chapter>()
            var deletedCount = 0

            for (remoteCh in remote) {
                val localMatchUrl = byUrl[remoteCh.url]
                if (localMatchUrl != null) {
                    // Same chapter via URL – maybe renumber or retitle
                    val needUpdate = (remoteCh.chapterNumber != localMatchUrl.chapterNumber || remoteCh.title != localMatchUrl.title)
                    if (needUpdate) {
                        toUpdate += localMatchUrl.copy(
                            chapterNumber = remoteCh.chapterNumber,
                            title = remoteCh.title
                        )
                    }
                    seenIds += localMatchUrl.id
                    continue
                }

                val localMatchNum = byNum[remoteCh.chapterNumber]
                if (localMatchNum != null) {
                    // Number matches but URL changed (slug change)
                    val needUpdate = (remoteCh.title != localMatchNum.title || remoteCh.url != localMatchNum.url)
                    if (needUpdate) {
                        toUpdate += localMatchNum.copy(title = remoteCh.title, url = remoteCh.url)
                    }
                    seenIds += localMatchNum.id
                    continue
                }

                // Completely new
                toInsert += remoteCh.copy(novelId = novelId)
            }

            // Apply DB changes
            if (toInsert.isNotEmpty()) chapterDao.insertChapters(toInsert)
            toUpdate.forEach { chapterDao.updateChapter(it) }

            // Track new chapters as updates (only for bookmarked novels)
            if (novel.isBookmarked && toInsert.isNotEmpty()) {
                val updateEntries = toInsert.map { chapter ->
                    UpdateEntry(
                        novelId = novel.id,
                        chapterId = chapter.id,
                        chapterNumber = chapter.chapterNumber,
                        chapterTitle = chapter.title,
                        novelTitle = updatedNovel.title,
                        novelAuthor = updatedNovel.author,
                        novelCoverUrl = updatedNovel.coverUrl,
                        dateFound = System.currentTimeMillis()
                    )
                }
                updateDao.insertUpdates(updateEntries)
                
                // Clean up old updates (older than 30 days)
                val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
                updateDao.deleteOldUpdates(thirtyDaysAgo)
            }

            // Detect mass rewrite (only if remote chapters < local chapters AND >90% unmatched)
            // This prevents deletion when new chapters are added through pagination
            val unmatched = localChapters.filter { it.id !in seenIds }
            if (remote.size < localChapters.size && unmatched.size >= localChapters.size * 0.9) {
                // treat as wholesale rewrite: delete undownloaded unmatched rows
                val toDelete = unmatched.filter { !it.isDownloaded }
                if (toDelete.isNotEmpty()) {
                    toDelete.forEach { chapterDao.deleteChapter(it) }
                    deletedCount = toDelete.size
                }
            }

            // Update total count
            val newTotal = chapterDao.getChapterCount(novelId)
            novelDao.updateTotalChapters(novelId, newTotal)

            Log.d("NovelRefresh", "Novel $novelId: +${toInsert.size} new, ~${toUpdate.size} updated, -$deletedCount deleted")
            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    suspend fun addNovelToLibrary(novel: Novel): Result<Unit> = withContext(ioDispatcher) {
        try {
            // Get full novel details if not already in library
            val detailedNovel = if (!novel.isBookmarked) {
                getNovelDetails(novel.url, novel.sourceId)
                    ?: return@withContext Result.failure(Exception("Failed to get novel details"))
            } else novel

            // Save novel to database with bookmark flag
            val bookmarkedNovel = detailedNovel.copy(
                isBookmarked = true,
                dateAdded = System.currentTimeMillis()
            )
            insertNovel(bookmarkedNovel)
            
            // Get chapter list and save if not already in database
            val existingChapters = chapterDao.getChaptersByNovelIdOnce(novel.id)
            if (existingChapters.isEmpty()) {
                val chapters = getChapterList(novel.url, novel.sourceId)
                if (chapters.isNotEmpty()) {
                    insertChapters(chapters)
                    // Update total chapters count
                    novelDao.updateTotalChapters(bookmarkedNovel.id, chapters.size)
                }
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeFromLibrary(novelId: String) = withContext(ioDispatcher) {
        try {
            // Clear any queued tasks for this novel so UI updates immediately
            downloadTaskDao.deleteByNovel(novelId)

            // Reset downloaded chapters' content & flags
            chapterDao.clearDownloadsByNovel(novelId)

            // Delete chapters linked to this novel
            chapterDao.deleteChaptersByNovelId(novelId)
            // Completely remove the novel entry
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

    // ---- Download queue operations ----
    suspend fun enqueueChaptersForDownload(novel: Novel, chapters: List<Chapter>) = withContext(ioDispatcher) {
        // Filter out chapters that are already queued/downloading/paused
        val existingIds = downloadTaskDao.getAllQueuedChapterIds().toSet()

        val tasks = chapters.filter { it.content.isEmpty() && it.id !in existingIds }.map { ch ->
            com.example.yomu.data.entities.DownloadTask(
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

    suspend fun removeAllChapterDownloads(novelId: String) = withContext(ioDispatcher) {
        downloadTaskDao.deleteByNovel(novelId)
        chapterDao.clearDownloadsByNovel(novelId)
    }

    // Novel update scheduling
    fun scheduleNovelUpdate(novelId: String, novelTitle: String) {
        val data = androidx.work.Data.Builder()
            .putString(com.example.yomu.worker.NovelUpdateWorker.KEY_NOVEL_ID, novelId)
            .putString(com.example.yomu.worker.NovelUpdateWorker.KEY_NOVEL_TITLE, novelTitle)
            .build()
        
        val request = androidx.work.OneTimeWorkRequestBuilder<com.example.yomu.worker.NovelUpdateWorker>()
            .setInputData(data)
            .setConstraints(
                androidx.work.Constraints.Builder()
                    .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                    .build()
            )
            .build()
        
        androidx.work.WorkManager.getInstance(appContext)
            .enqueueUniqueWork("novel_update_$novelId", androidx.work.ExistingWorkPolicy.REPLACE, request)
    }

    // Worker scheduling will be implemented in App module entry point with WorkManager

    fun scheduleWorkerForExtension(extensionId: String) {
        val data = androidx.work.Data.Builder().putString(com.example.yomu.worker.DownloadWorker.KEY_EXTENSION_ID, extensionId).build()
        val request = androidx.work.OneTimeWorkRequestBuilder<com.example.yomu.worker.DownloadWorker>()
            .setInputData(data)
            .setConstraints(androidx.work.Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build())
            .build()
        androidx.work.WorkManager.getInstance(appContext)
            .enqueueUniqueWork("download_ext_$extensionId", androidx.work.ExistingWorkPolicy.KEEP, request)
    }

    // ---- Read status operations ----
    suspend fun setChapterReadStatus(chapterId: String, isRead: Boolean) = withContext(ioDispatcher) {
        chapterDao.setChapterReadStatus(chapterId, isRead)
    }

    suspend fun setChaptersReadStatus(chapterIds: List<String>, isRead: Boolean) = withContext(ioDispatcher) {
        if (chapterIds.isNotEmpty()) chapterDao.setChaptersReadStatus(chapterIds, isRead)
    }

    // ---- Library filtering and sorting support methods ----
    suspend fun getDownloadedChapterCount(novelId: String): Int = withContext(ioDispatcher) {
        chapterDao.getDownloadedChapterCount(novelId)
    }

    suspend fun getUnreadChapterCount(novelId: String): Int = withContext(ioDispatcher) {
        chapterDao.getUnreadChapterCount(novelId)
    }

    suspend fun hasReadingHistory(novelId: String): Boolean = withContext(ioDispatcher) {
        val history = getLastReadingSession(novelId)
        history != null
    }

    suspend fun getLastReadTimestamp(novelId: String): Long? = withContext(ioDispatcher) {
        val history = getLastReadingSession(novelId)
        history?.timestamp
    }

    fun getLibraryNovels(): Flow<List<Novel>> {
        return getBookmarkedNovels()
    }

    // Download queue observation
    fun getQueuedChapterIdsByNovel(novelId: String): Flow<List<String>> {        
        return downloadTaskDao.getChapterIdsByNovel(novelId)
    }

    // ---- Update operations ----
    fun getRecentUpdates(): Flow<List<UpdateEntry>> {
        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
        return updateDao.getRecentUpdates(thirtyDaysAgo)
    }

    suspend fun getLastLibraryUpdateTimestamp(): Long? = withContext(ioDispatcher) {
        updateDao.getLastUpdateTimestamp()
    }

    suspend fun downloadSingleChapter(chapterId: String) = withContext(ioDispatcher) {
        val chapter = chapterDao.getChapterById(chapterId) ?: return@withContext
        val novel = novelDao.getNovelById(chapter.novelId) ?: return@withContext

        try {
            val content = getChapterContent(chapter.url, novel.sourceId)
            if (content.isNotEmpty()) {
                updateChapterContent(chapter.id, content)
            }
        } catch (e: Exception) {
            Log.e("SingleChapterDownload", "Failed to download chapter ${chapter.title}", e)
        }
    }

    suspend fun clearAllUpdates() = withContext(ioDispatcher) {
        updateDao.clearAllUpdates()
    }
} 