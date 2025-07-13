package com.example.yomu.util

import javax.inject.Inject
import javax.inject.Singleton

interface LibraryUpdateListener {
    suspend fun onNovelAddedToLibrary(novelId: String)
}

@Singleton
class LibraryUpdateListenerImpl @Inject constructor(
    private val libraryUpdateManager: LibraryUpdateManager
) : LibraryUpdateListener {
    
    override suspend fun onNovelAddedToLibrary(novelId: String) {
        libraryUpdateManager.handleNovelAddedToLibrary(novelId)
    }
}
