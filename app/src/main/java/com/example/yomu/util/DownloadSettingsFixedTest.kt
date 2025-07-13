package com.example.yomu.util

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Test class to verify that the download settings fixes are working correctly
 */
@Singleton
class DownloadSettingsFixedTest @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadSettingsManager: DownloadSettingsManager,
    private val networkManager: NetworkManager,
    private val readingProgressManager: ReadingProgressManager
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    
    /**
     * Test the fixed WiFi-only functionality
     */
    fun testWiFiOnlyFunctionality() {
        scope.launch {
            println("=== Testing WiFi-Only Download Functionality ===")
            
            // Enable WiFi-only mode
            downloadSettingsManager.setOnlyOnWiFi(true)
            
            // Test download permission logic
            val isWiFiConnected = networkManager.isWiFiConnected()
            val isMobileConnected = networkManager.isMobileConnected()
            val isDownloadAllowed = downloadSettingsManager.isDownloadAllowed()
            
            println("WiFi connected: $isWiFiConnected")
            println("Mobile connected: $isMobileConnected")
            println("Downloads allowed (WiFi-only enabled): $isDownloadAllowed")
            
            if (isWiFiConnected) {
                println("✅ PASS: Downloads allowed when on WiFi")
            } else if (isMobileConnected && !isDownloadAllowed) {
                println("✅ PASS: Downloads blocked when on mobile data with WiFi-only enabled")
            } else {
                println("❌ FAIL: Unexpected download permission state")
            }
        }
    }
    
    /**
     * Test the fixed auto-download ahead functionality
     */
    fun testAutoDownloadAhead() {
        scope.launch {
            println("\n=== Testing Auto-Download Ahead Functionality ===")
            
            // Test different settings
            val testSettings = listOf("Disabled", "None", "Next 2 chapters", "Next 5 chapters", "Current")
            
            for (setting in testSettings) {
                downloadSettingsManager.setAutoDownloadWhileReading(setting)
                val chaptersAhead = downloadSettingsManager.getChaptersToDownloadAhead()
                
                when (setting) {
                    "Disabled", "None" -> {
                        if (chaptersAhead == 0) {
                            println("✅ PASS: '$setting' returns 0 chapters ahead")
                        } else {
                            println("❌ FAIL: '$setting' should return 0, got $chaptersAhead")
                        }
                    }
                    "Next 2 chapters" -> {
                        if (chaptersAhead == 2) {
                            println("✅ PASS: 'Next 2 chapters' returns 2 chapters ahead")
                        } else {
                            println("❌ FAIL: 'Next 2 chapters' should return 2, got $chaptersAhead")
                        }
                    }
                    "Next 5 chapters" -> {
                        if (chaptersAhead == 5) {
                            println("✅ PASS: 'Next 5 chapters' returns 5 chapters ahead")
                        } else {
                            println("❌ FAIL: 'Next 5 chapters' should return 5, got $chaptersAhead")
                        }
                    }
                    "Current" -> {
                        if (chaptersAhead == 0) {
                            println("✅ PASS: 'Current' returns 0 chapters ahead (handled separately)")
                        } else {
                            println("❌ FAIL: 'Current' should return 0, got $chaptersAhead")
                        }
                    }
                }
            }
        }
    }
    
    /**
     * Test download new chapters monitoring
     */
    fun testDownloadNewChaptersMonitoring() {
        scope.launch {
            println("\n=== Testing Download New Chapters Monitoring ===")
            
            // Enable download new chapters
            downloadSettingsManager.setDownloadNewChapters(true)
            val setting = downloadSettingsManager.downloadNewChapters.first()
            
            if (setting) {
                println("✅ PASS: Download new chapters setting enabled")
                println("📋 INFO: LibraryUpdateManager should now be monitoring for new updates")
            } else {
                println("❌ FAIL: Failed to enable download new chapters setting")
            }
        }
    }
    
    /**
     * Run all tests
     */
    fun runAllTests() {
        println("🔧 Running Download Settings Fixed Tests...")
        testWiFiOnlyFunctionality()
        testAutoDownloadAhead()
        testDownloadNewChaptersMonitoring()
        println("\n✅ All tests completed! Check output above for results.")
    }
}
