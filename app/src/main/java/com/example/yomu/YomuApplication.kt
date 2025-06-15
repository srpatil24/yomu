package com.example.yomu

import android.app.Application
import com.example.yomu.di.ServiceLocator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class YomuApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Ensure built-in example extensions are installed on first launch
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ServiceLocator.provideExtensionManager(this@YomuApplication).createExampleExtensions()
            } catch (e: Exception) {
                // Ignore – examples may already exist
            }
        }
    }
} 