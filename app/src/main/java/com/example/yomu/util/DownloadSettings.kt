package com.example.yomu.util

import android.content.Context
import androidx.core.content.edit

object DownloadSettings {
    private const val PREFS = "download_prefs"
    private const val KEY_PAUSED = "downloads_paused"

    fun isPaused(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_PAUSED, false)

    fun setPaused(context: Context, paused: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_PAUSED, paused)
        }
    }
} 