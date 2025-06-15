package com.example.yomu

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager

class YomuApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        
        // Initialize WorkManager with default configuration
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(
                this,
                Configuration.Builder().build()
            )
        }
    }
} 