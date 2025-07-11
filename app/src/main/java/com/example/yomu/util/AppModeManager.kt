package com.example.yomu.util

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppModeManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("app_mode_prefs", Context.MODE_PRIVATE)
    
    private val _isOfflineMode = MutableStateFlow(prefs.getBoolean(KEY_OFFLINE_MODE, false))
    val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()
    
    private val _isIncognitoMode = MutableStateFlow(prefs.getBoolean(KEY_INCOGNITO_MODE, false))
    val isIncognitoMode: StateFlow<Boolean> = _isIncognitoMode.asStateFlow()
    
    fun setOfflineMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OFFLINE_MODE, enabled).apply()
        _isOfflineMode.value = enabled
    }
    
    fun setIncognitoMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_INCOGNITO_MODE, enabled).apply()
        _isIncognitoMode.value = enabled
    }
    
    fun isNetworkAllowed(): Boolean = !_isOfflineMode.value
    
    fun shouldTrackHistory(): Boolean = !_isIncognitoMode.value
    
    fun shouldSaveProgress(): Boolean = !_isIncognitoMode.value
    
    companion object {
        private const val KEY_OFFLINE_MODE = "offline_mode"
        private const val KEY_INCOGNITO_MODE = "incognito_mode"
    }
} 