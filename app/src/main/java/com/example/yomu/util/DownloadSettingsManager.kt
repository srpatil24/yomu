package com.example.yomu.util

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadSettingsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val networkManager: NetworkManager
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("download_settings", Context.MODE_PRIVATE)
    
    private val _onlyOnWiFi = MutableStateFlow(prefs.getBoolean("only_on_wifi", true))
    val onlyOnWiFi: StateFlow<Boolean> = _onlyOnWiFi.asStateFlow()
    
    private val _downloadNewChapters = MutableStateFlow(prefs.getBoolean("download_new_chapters", false))
    val downloadNewChapters: StateFlow<Boolean> = _downloadNewChapters.asStateFlow()
    
    private val _downloadLibrary = MutableStateFlow(prefs.getBoolean("download_library", false))
    val downloadLibrary: StateFlow<Boolean> = _downloadLibrary.asStateFlow()
    
    private val _autoDownloadWhileReading = MutableStateFlow(prefs.getString("auto_download_while_reading", "Disabled") ?: "Disabled")
    val autoDownloadWhileReading: StateFlow<String> = _autoDownloadWhileReading.asStateFlow()
    
    private val _deleteAfterRead = MutableStateFlow(prefs.getBoolean("delete_after_read", false))
    val deleteAfterRead: StateFlow<Boolean> = _deleteAfterRead.asStateFlow()
    
    private val _autoDelete = MutableStateFlow(prefs.getBoolean("auto_delete", false))
    val autoDelete: StateFlow<Boolean> = _autoDelete.asStateFlow()
    
    private val _paused = MutableStateFlow(prefs.getBoolean("paused", false))
    val paused: StateFlow<Boolean> = _paused.asStateFlow()
    
    init {
        // Monitor network changes and automatically pause/resume downloads if WiFi-only is enabled
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            networkManager.isWiFiConnected.collect { isWiFiConnected ->
                if (_onlyOnWiFi.value) {
                    handleWiFiConnectivityChange(isWiFiConnected)
                }
            }
        }
    }
    
    private suspend fun handleWiFiConnectivityChange(isWiFiConnected: Boolean) {
        // This is handled at the worker level - workers will check isDownloadAllowed()
        // No need to pause/resume downloads here as that would interfere with manual pausing
    }
    
    fun setOnlyOnWiFi(enabled: Boolean) {
        prefs.edit {
            putBoolean("only_on_wifi", enabled)
        }
        _onlyOnWiFi.value = enabled
    }
    
    fun setDownloadNewChapters(enabled: Boolean) {
        prefs.edit {
            putBoolean("download_new_chapters", enabled)
        }
        _downloadNewChapters.value = enabled
    }
    
    fun setDownloadLibrary(enabled: Boolean) {
        prefs.edit {
            putBoolean("download_library", enabled)
        }
        _downloadLibrary.value = enabled
    }
    
    fun setAutoDownloadWhileReading(value: String) {
        prefs.edit {
            putString("auto_download_while_reading", value)
        }
        _autoDownloadWhileReading.value = value
    }
    
    fun setDeleteAfterRead(enabled: Boolean) {
        prefs.edit {
            putBoolean("delete_after_read", enabled)
        }
        _deleteAfterRead.value = enabled
    }
    
    fun setAutoDelete(enabled: Boolean) {
        prefs.edit {
            putBoolean("auto_delete", enabled)
        }
        _autoDelete.value = enabled
    }
    
    fun setPaused(paused: Boolean) {
        prefs.edit {
            putBoolean("paused", paused)
        }
        _paused.value = paused
    }
    
    fun isDownloadAllowed(): Boolean {
        val isPaused = _paused.value
        val onlyWifi = _onlyOnWiFi.value
        
        // If downloads are paused, they're not allowed
        if (isPaused) return false
        
        // If only WiFi is required, check WiFi status
        if (onlyWifi) {
            return networkManager.isWiFiConnected()
        }
        
        // Otherwise, allow downloads if any internet connection is available
        return networkManager.isConnected()
    }
    
    fun getChaptersToDownloadAhead(): Int {
        // Parse the auto download setting to get number of chapters
        return when (_autoDownloadWhileReading.value) {
            "Next 1 chapter" -> 1
            "Next 2 chapters" -> 2
            "Next 3 chapters" -> 3
            "Next 5 chapters" -> 5
            "Next 10 chapters" -> 10
            "Current" -> 0 // Current chapter only, handled separately
            "Disabled", "None", "" -> 0 // Explicitly disabled
            else -> 0 // Default to disabled for unknown values
        }
    }
}
