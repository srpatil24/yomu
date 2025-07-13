package com.example.yomu.util

import android.util.Log
import com.example.yomu.repository.NovelRepository
import kotlinx.coroutines.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReadingProgressManager @Inject constructor(
    private val downloadSettingsManager: DownloadSettingsManager,
    private val novelRepository: NovelRepository,
    private val appModeManager: AppModeManager
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    suspend fun handleChapterRead(novelId: String, chapterId: String, chapterNumber: Int) {
        if (!appModeManager.shouldSaveProgress()) return
        
        // Handle auto-delete after reading
        if (downloadSettingsManager.autoDelete.value) {
            handleAutoDelete(chapterId)
        }
        
        // Handle auto-download while reading
        handleAutoDownloadWhileReading(novelId, chapterNumber)
    }
    
    suspend fun handleChapterMarkedAsRead(chapterId: String) {
        if (!downloadSettingsManager.deleteAfterRead.value) return
        
        try {
            val chapter = novelRepository.getChapterById(chapterId)
            if (chapter?.isDownloaded == true) {
                novelRepository.removeChapterDownload(chapterId)
                Log.d("ReadingProgressManager", "Deleted download for manually marked chapter: ${chapter.title}")
            }
        } catch (e: Exception) {
            Log.e("ReadingProgressManager", "Error deleting chapter after marking as read", e)
        }
    }
    
    suspend fun handleChaptersMarkedAsRead(chapterIds: List<String>) {
        if (!downloadSettingsManager.deleteAfterRead.value) return
        
        try {
            for (chapterId in chapterIds) {
                val chapter = novelRepository.getChapterById(chapterId)
                if (chapter?.isDownloaded == true) {
                    novelRepository.removeChapterDownload(chapterId)
                }
            }
            Log.d("ReadingProgressManager", "Deleted downloads for ${chapterIds.size} manually marked chapters")
        } catch (e: Exception) {
            Log.e("ReadingProgressManager", "Error deleting chapters after marking as read", e)
        }
    }
    
    private suspend fun handleAutoDelete(chapterId: String) {
        try {
            val chapter = novelRepository.getChapterById(chapterId)
            if (chapter?.isDownloaded == true) {
                novelRepository.removeChapterDownload(chapterId)
                Log.d("ReadingProgressManager", "Auto-deleted chapter after reading: ${chapter.title}")
            }
        } catch (e: Exception) {
            Log.e("ReadingProgressManager", "Error auto-deleting chapter after reading", e)
        }
    }
    
    suspend fun handleAutoDownloadWhileReading(novelId: String, currentChapterNumber: Int) {
        if (appModeManager.isOfflineMode.value) {
            Log.d("ReadingProgressManager", "Skipping auto-download: App is in offline mode")
            return
        }
        if (!downloadSettingsManager.isDownloadAllowed()) {
            Log.d("ReadingProgressManager", "Skipping auto-download: Download not allowed (paused or WiFi-only)")
            return
        }
        
        val chaptersToDownload = downloadSettingsManager.getChaptersToDownloadAhead()
        if (chaptersToDownload <= 0) {
            Log.d("ReadingProgressManager", "Auto-download disabled or set to 'None'")
            return
        }
        
        try {
            val novel = novelRepository.getNovelByIdOnce(novelId) ?: return
            val allChapters = novelRepository.getChaptersByNovelIdOnce(novelId)
            
            // Find chapters to download ahead
            val targetChapters = allChapters
                .filter { it.chapterNumber > currentChapterNumber }
                .sortedBy { it.chapterNumber }
                .take(chaptersToDownload)
                .filter { !it.isDownloaded }
            
            if (targetChapters.isNotEmpty()) {
                novelRepository.enqueueChaptersForDownload(novel, targetChapters)
                Log.d("ReadingProgressManager", "Auto-downloading ${targetChapters.size} chapters ahead while reading")
            } else {
                Log.d("ReadingProgressManager", "No chapters ahead need downloading")
            }
        } catch (e: Exception) {
            Log.e("ReadingProgressManager", "Error auto-downloading chapters while reading", e)
        }
    }
    
    suspend fun handleCurrentChapterDownload(novelId: String, chapterNumber: Int) {
        if (appModeManager.isOfflineMode.value) return
        if (!downloadSettingsManager.isDownloadAllowed()) return
        
        val autoDownloadSetting = downloadSettingsManager.autoDownloadWhileReading.value
        // Only download current chapter if setting is specifically "Current"
        if (autoDownloadSetting != "Current") return
        
        try {
            val novel = novelRepository.getNovelByIdOnce(novelId) ?: return
            val chapter = novelRepository.getChaptersByNovelIdOnce(novelId)
                .find { it.chapterNumber == chapterNumber }
            
            if (chapter != null && !chapter.isDownloaded) {
                novelRepository.enqueueChaptersForDownload(novel, listOf(chapter))
                Log.d("ReadingProgressManager", "Auto-downloading current chapter while reading: ${chapter.title}")
            }
        } catch (e: Exception) {
            Log.e("ReadingProgressManager", "Error auto-downloading current chapter", e)
        }
    }
    
    fun getAutoDownloadSetting(): String {
        return downloadSettingsManager.autoDownloadWhileReading.value
    }
}
