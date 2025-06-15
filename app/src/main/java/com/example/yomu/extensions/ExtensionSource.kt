package com.example.yomu.extensions

import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel

/**
 * Interface that all web novel source extensions must implement
 */
interface ExtensionSource {
    
    /**
     * Unique identifier for this source
     */
    val id: String
    
    /**
     * Display name of the source
     */
    val name: String
    
    /**
     * Base URL of the source website
     */
    val baseUrl: String
    
    /**
     * Language code (e.g., "en", "jp", "cn")
     */
    val lang: String
    
    /**
     * Version of the extension
     */
    val version: String
    
    /**
     * Search for novels on this source
     * @param query Search query string
     * @param page Page number (1-based)
     * @return List of novels matching the search
     */
    suspend fun searchNovels(query: String, page: Int = 1): List<Novel>
    
    /**
     * Get novel details including description and chapter list
     * @param novelUrl URL of the novel
     * @return Novel with full details
     */
    suspend fun getNovelDetails(novelUrl: String): Novel
    
    /**
     * Get list of chapters for a novel
     * @param novelUrl URL of the novel
     * @return List of chapters
     */
    suspend fun getChapterList(novelUrl: String): List<Chapter>
    
    /**
     * Get the content of a specific chapter
     * @param chapterUrl URL of the chapter
     * @return Chapter with content
     */
    suspend fun getChapterContent(chapterUrl: String): String
    
    /**
     * Get popular novels from this source
     * @param page Page number (1-based)
     * @return List of popular novels
     */
    suspend fun getPopularNovels(page: Int = 1): List<Novel>
    
    /**
     * Get latest novels from this source
     * @param page Page number (1-based)
     * @return List of latest novels
     */
    suspend fun getLatestNovels(page: Int = 1): List<Novel>
} 