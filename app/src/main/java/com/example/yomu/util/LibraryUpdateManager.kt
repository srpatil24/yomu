package com.example.yomu.util

import android.content.Context
import android.util.Log
import com.example.yomu.data.dao.UpdateDao
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadSettingsManager: DownloadSettingsManager,
    private val novelRepository: NovelRepository,
    private val updateDao: UpdateDao,
    private val appModeManager: AppModeManager
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    init {
        observeUpdateSettings()
        // Always monitor for new updates
        observeNewUpdates()
    }
    
    private fun observeUpdateSettings() {
        // Watch for new updates and auto-download if setting is enabled
        downloadSettingsManager.downloadNewChapters
            .filter { it } // Only when enabled
            .onEach { _ ->
                // When setting is turned on, check for existing updates
                scope.launch {
                    val updates = updateDao.getAllUpdates().first()
                    if (updates.isNotEmpty()) {
                        handleNewUpdates(updates)
                    }
                }
            }
            .launchIn(scope)
    }
    
    private fun observeNewUpdates() {
        updateDao.getAllUpdates()
            .distinctUntilChanged()
            .onEach { updates ->
                if (downloadSettingsManager.downloadNewChapters.value) {
                    handleNewUpdates(updates)
                }
            }
            .launchIn(scope)
    }
    
    private suspend fun handleNewUpdates(updates: List<com.example.yomu.data.entities.UpdateEntry>) {
        if (!appModeManager.isNetworkAllowed()) {
            Log.d("LibraryUpdateManager", "Skipping auto-download: Network not allowed")
            return
        }
        if (!downloadSettingsManager.isDownloadAllowed()) {
            Log.d("LibraryUpdateManager", "Skipping auto-download: Download not allowed (paused or WiFi-only)")
            return
        }
        
        try {
            // Group by novel to download efficiently
            val chaptersByNovel = updates.groupBy { it.novelId }
            
            for ((novelId, novelUpdates) in chaptersByNovel) {
                val novel = novelRepository.getNovelByIdOnce(novelId) ?: continue
                
                // Only auto-download for novels that are in the library (bookmarked)
                if (!novel.isBookmarked) {
                    Log.d("LibraryUpdateManager", "Skipping auto-download for non-library novel: ${novel.title}")
                    continue
                }
                
                // Get chapters that need to be downloaded
                val chaptersToDownload = novelUpdates.mapNotNull { update ->
                    novelRepository.getChapterById(update.chapterId)
                }.filter { !it.isDownloaded }
                
                if (chaptersToDownload.isNotEmpty()) {
                    novelRepository.enqueueChaptersForDownload(novel, chaptersToDownload)
                    Log.d("LibraryUpdateManager", "Auto-downloading ${chaptersToDownload.size} new chapters for ${novel.title}")
                }
            }
        } catch (e: Exception) {
            Log.e("LibraryUpdateManager", "Error auto-downloading new chapters", e)
        }
    }
    
    suspend fun handleNovelAddedToLibrary(novelId: String) {
        if (!downloadSettingsManager.downloadLibrary.value) return
        if (!appModeManager.isNetworkAllowed()) return
        if (!downloadSettingsManager.isDownloadAllowed()) return
        
        try {
            val novel = novelRepository.getNovelByIdOnce(novelId) ?: return
            val chapters = novelRepository.getChaptersByNovelIdOnce(novelId)
            
            // Filter chapters that are not yet downloaded
            val chaptersToDownload = chapters.filter { !it.isDownloaded }
            
            if (chaptersToDownload.isNotEmpty()) {
                novelRepository.enqueueChaptersForDownload(novel, chaptersToDownload)
                Log.d("LibraryUpdateManager", "Auto-downloading ${chaptersToDownload.size} chapters for newly added novel: ${novel.title}")
            }
        } catch (e: Exception) {
            Log.e("LibraryUpdateManager", "Error auto-downloading chapters for new library novel", e)
        }
    }
}
