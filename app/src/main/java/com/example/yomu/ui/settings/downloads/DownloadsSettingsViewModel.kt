package com.example.yomu.ui.settings.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.repository.NovelRepository
import com.example.yomu.util.DownloadSettingsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DownloadsSettingsViewModel @Inject constructor(
    private val downloadSettingsManager: DownloadSettingsManager,
    private val novelRepository: NovelRepository
) : ViewModel() {

    val onlyOnWiFi: StateFlow<Boolean> = downloadSettingsManager.onlyOnWiFi
    val downloadNewChapters: StateFlow<Boolean> = downloadSettingsManager.downloadNewChapters
    val downloadLibrary: StateFlow<Boolean> = downloadSettingsManager.downloadLibrary
    val autoDownloadWhileReading: StateFlow<String> = downloadSettingsManager.autoDownloadWhileReading
    val deleteAfterRead: StateFlow<Boolean> = downloadSettingsManager.deleteAfterRead
    val autoDelete: StateFlow<Boolean> = downloadSettingsManager.autoDelete

    fun setOnlyOnWiFi(enabled: Boolean) {
        downloadSettingsManager.setOnlyOnWiFi(enabled)
    }

    fun setDownloadNewChapters(enabled: Boolean) {
        downloadSettingsManager.setDownloadNewChapters(enabled)
    }

    fun setDownloadLibrary(enabled: Boolean) {
        val wasEnabled = downloadSettingsManager.downloadLibrary.value
        downloadSettingsManager.setDownloadLibrary(enabled)
        
        // If enabling download library, trigger download of all library chapters
        if (enabled && !wasEnabled) {
            viewModelScope.launch {
                downloadAllLibraryChapters()
            }
        }
    }

    fun setAutoDownloadWhileReading(option: String) {
        downloadSettingsManager.setAutoDownloadWhileReading(option)
    }

    fun setDeleteAfterRead(enabled: Boolean) {
        downloadSettingsManager.setDeleteAfterRead(enabled)
    }

    fun setAutoDelete(enabled: Boolean) {
        downloadSettingsManager.setAutoDelete(enabled)
    }

    private suspend fun downloadAllLibraryChapters() {
        try {
            // Get all bookmarked novels
            val novels = novelRepository.getBookmarkedNovelsOnce()
            
            for (novel in novels) {
                // Get all chapters for this novel
                val chapters = novelRepository.getChaptersByNovelIdOnce(novel.id)
                
                // Filter chapters that are not yet downloaded
                val chaptersToDownload = chapters.filter { !it.isDownloaded }
                
                if (chaptersToDownload.isNotEmpty()) {
                    // Enqueue chapters for download
                    novelRepository.enqueueChaptersForDownload(novel, chaptersToDownload)
                }
            }
        } catch (e: Exception) {
            // Handle error silently for now - could add error state later
        }
    }
}
