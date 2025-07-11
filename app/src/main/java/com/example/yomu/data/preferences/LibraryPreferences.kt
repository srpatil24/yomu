package com.example.yomu.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.yomu.ui.library.LibraryViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "library_preferences"
        
        // Display Mode
        private const val KEY_DISPLAY_MODE = "display_mode"
        private const val DEFAULT_DISPLAY_MODE = "COMFORTABLE_GRID"
        
        // Grid Settings
        private const val KEY_GRID_COLUMNS = "grid_columns"
        private const val DEFAULT_GRID_COLUMNS = 3
        private const val KEY_GRID_SIZE_SLIDER = "grid_size_slider"
        private const val DEFAULT_GRID_SIZE_SLIDER = 0
        
        // Overlay Settings
        private const val KEY_SHOW_UNREAD_BADGES = "show_unread_badges"
        private const val DEFAULT_SHOW_UNREAD_BADGES = true
        private const val KEY_SHOW_CONTINUE_READING = "show_continue_reading"
        private const val DEFAULT_SHOW_CONTINUE_READING = false
        private const val KEY_SHOW_SOURCE_ICON = "show_source_icon"
        private const val DEFAULT_SHOW_SOURCE_ICON = false
        
        // Tab Settings
        private const val KEY_SHOW_ITEM_COUNT = "show_item_count"
        private const val DEFAULT_SHOW_ITEM_COUNT = false
        
        // Filter Settings
        private const val KEY_SHOW_DOWNLOADED = "filter_downloaded"
        private const val DEFAULT_SHOW_DOWNLOADED = false
        private const val KEY_SHOW_UNREAD = "filter_unread"
        private const val DEFAULT_SHOW_UNREAD = false
        private const val KEY_SHOW_STARTED = "filter_started"
        private const val DEFAULT_SHOW_STARTED = false
        
        // Sort Settings
        private const val KEY_SORT_OPTION = "sort_option"
        private const val DEFAULT_SORT_OPTION = "ALPHABETICALLY"
        private const val KEY_SORT_ASCENDING = "sort_ascending"
        private const val DEFAULT_SORT_ASCENDING = true
    }
    
    // Display Mode
    var displayMode: LibraryViewModel.DisplayMode
        get() = try {
            LibraryViewModel.DisplayMode.valueOf(
                prefs.getString(KEY_DISPLAY_MODE, DEFAULT_DISPLAY_MODE) ?: DEFAULT_DISPLAY_MODE
            )
        } catch (e: IllegalArgumentException) {
            LibraryViewModel.DisplayMode.COMFORTABLE_GRID
        }
        set(value) = prefs.edit { putString(KEY_DISPLAY_MODE, value.name) }
    
    // Grid Settings
    var gridColumns: Int
        get() = prefs.getInt(KEY_GRID_COLUMNS, DEFAULT_GRID_COLUMNS)
        set(value) = prefs.edit { putInt(KEY_GRID_COLUMNS, value) }
    
    var gridSizeSliderValue: Int
        get() = prefs.getInt(KEY_GRID_SIZE_SLIDER, DEFAULT_GRID_SIZE_SLIDER)
        set(value) = prefs.edit { putInt(KEY_GRID_SIZE_SLIDER, value) }
    
    // Overlay Settings
    var showUnreadBadges: Boolean
        get() = prefs.getBoolean(KEY_SHOW_UNREAD_BADGES, DEFAULT_SHOW_UNREAD_BADGES)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_UNREAD_BADGES, value) }
    
    var showContinueReadingButton: Boolean
        get() = prefs.getBoolean(KEY_SHOW_CONTINUE_READING, DEFAULT_SHOW_CONTINUE_READING)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_CONTINUE_READING, value) }
    
    var showSourceIcon: Boolean
        get() = prefs.getBoolean(KEY_SHOW_SOURCE_ICON, DEFAULT_SHOW_SOURCE_ICON)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_SOURCE_ICON, value) }
    
    // Tab Settings
    var showItemCount: Boolean
        get() = prefs.getBoolean(KEY_SHOW_ITEM_COUNT, DEFAULT_SHOW_ITEM_COUNT)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_ITEM_COUNT, value) }
    
    // Filter Settings
    var showDownloaded: Boolean
        get() = prefs.getBoolean(KEY_SHOW_DOWNLOADED, DEFAULT_SHOW_DOWNLOADED)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_DOWNLOADED, value) }
    
    var showUnread: Boolean
        get() = prefs.getBoolean(KEY_SHOW_UNREAD, DEFAULT_SHOW_UNREAD)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_UNREAD, value) }
    
    var showStarted: Boolean
        get() = prefs.getBoolean(KEY_SHOW_STARTED, DEFAULT_SHOW_STARTED)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_STARTED, value) }
    
    // Sort Settings
    var sortOption: LibraryViewModel.SortOption
        get() = try {
            LibraryViewModel.SortOption.valueOf(
                prefs.getString(KEY_SORT_OPTION, DEFAULT_SORT_OPTION) ?: DEFAULT_SORT_OPTION
            )
        } catch (e: IllegalArgumentException) {
            LibraryViewModel.SortOption.ALPHABETICALLY
        }
        set(value) = prefs.edit { putString(KEY_SORT_OPTION, value.name) }
    
    var sortAscending: Boolean
        get() = prefs.getBoolean(KEY_SORT_ASCENDING, DEFAULT_SORT_ASCENDING)
        set(value) = prefs.edit { putBoolean(KEY_SORT_ASCENDING, value) }
} 