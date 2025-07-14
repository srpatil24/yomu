package com.example.yomu.extensions

import android.content.Context
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.extensions.models.ExtensionConfig
import com.example.yomu.extensions.utils.WebViewScraper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.io.IOException
import java.util.*

/**
 * Extension source implementation based on JSON configuration
 */
class JsonExtensionSource(
    private val config: ExtensionConfig,
    private val httpClient: OkHttpClient,
    private val context: Context
) : ExtensionSource {
    
    private val webViewScraper = WebViewScraper(context)
    
    override val id: String = config.id
    override val name: String = config.name
    override val baseUrl: String = config.baseUrl
    override val lang: String = config.lang
    override val version: String = config.version
    
    override suspend fun searchNovels(query: String, page: Int): List<Novel> {
        val searchUrl = config.urls.search
            .replace("{query}", query)
            .replace("{page}", page.toString())
        
        val fullUrl = resolveUrl(searchUrl)
        val html = httpClient.get(fullUrl)
        val document = Jsoup.parse(html)
        
        return parseNovelList(document, config.selectors.search.novelList) { element ->
            val title = element.selectFirst(config.selectors.search.novelTitle)?.text() ?: ""
            val author = if (!config.selectors.search.novelAuthor.isNullOrEmpty()) {
                element.selectFirst(config.selectors.search.novelAuthor)?.text() ?: ""
            } else ""
            val coverUrl = if (!config.selectors.search.novelCover.isNullOrEmpty()) {
                element.selectFirst(config.selectors.search.novelCover)?.getBestImageUrl()
            } else null
            val resolvedCover = coverUrl ?: element.selectFirst("img[data-src]")?.getBestImageUrl()
                ?: element.selectFirst("img")?.getBestImageUrl() ?: ""
            val novelUrl = element.selectFirst(config.selectors.search.novelUrl)?.attr("href") ?: ""
            
            Novel(
                id = generateNovelId(novelUrl),
                title = title,
                author = author,
                coverUrl = resolveUrl(resolvedCover),
                sourceId = config.id,
                url = resolveUrl(novelUrl)
            )
        }
    }
    
    override suspend fun getNovelDetails(novelUrl: String): Novel {
        val html = httpClient.get(novelUrl)
        val document = Jsoup.parse(html)
        val selectors = config.selectors.novel
        
        // Try multiple ways to get the title
        val title = when {
            !selectors.title.isNullOrEmpty() -> {
                document.selectFirst(selectors.title)?.text()
                    ?: document.selectFirst("meta[property='og:title']")?.attr("content")
                    ?: ""
            }
            else -> document.selectFirst("meta[property='og:title']")?.attr("content") ?: ""
        }.trim()
        
        // Try multiple ways to get the author
        val author = when {
            !selectors.author.isNullOrEmpty() -> {
                document.selectFirst(selectors.author)?.text()
                    ?: document.selectFirst("h4.font-white a")?.text()
                    ?: ""
            }
            else -> document.selectFirst("h4.font-white a")?.text() ?: ""
        }.trim()
        
        val description = if (!selectors.description.isNullOrEmpty()) {
            document.selectFirst(selectors.description)?.text() ?: ""
        } else ""
        
        // Try multiple ways to get the cover URL
        val coverUrl = when {
            !selectors.cover.isNullOrEmpty() -> {
                // Use getBestImageUrl to handle lazy loading and multiple image source attributes
                val coverElement = document.selectFirst(selectors.cover)
                coverElement?.getBestImageUrl()
                    ?: document.selectFirst("meta[property='og:image']")?.attr("content")
                    ?: ""
            }
            else -> document.selectFirst("meta[property='og:image']")?.attr("content") ?: ""
        }
        
        val status = if (!selectors.status.isNullOrEmpty()) {
            document.selectFirst(selectors.status)?.text() ?: ""
        } else ""
        val genres = if (!selectors.genres.isNullOrEmpty()) {
            document.select(selectors.genres).map { it.text() }
        } else emptyList()
        
        return Novel(
            id = generateNovelId(novelUrl),
            title = title,
            author = author,
            description = description,
            coverUrl = resolveUrl(coverUrl),
            sourceId = config.id,
            url = novelUrl,
            status = status,
            genres = genres
        )
    }
    
    override suspend fun getChapterList(novelUrl: String): List<Chapter> {
        // Debug info (reduced for performance)
        android.util.Log.d("JsonExtensionSource", "=== Getting chapters for: ${config.name} ===")
        
        val chapters = mutableListOf<Chapter>()
        val novelId = generateNovelId(novelUrl)
        
        // Determine the URL to get chapters from
        val chapterListUrl = if (config.settings.separateChapterListPage && !config.urls.chapterList.isNullOrEmpty()) {
            // Use separate chapter list page
            val url = config.urls.chapterList.replace("{id}", extractIdFromUrl(novelUrl))
            android.util.Log.d("JsonExtensionSource", "Using separate chapter list page: $url")
            url
        } else {
            // Use novel detail page
            android.util.Log.d("JsonExtensionSource", "Using novel detail page: $novelUrl")
            novelUrl
        }
        
        val selectors = config.selectors.novel
        if (!selectors.chapterListExpandButton.isNullOrEmpty()) {
            android.util.Log.d("JsonExtensionSource", "Using WebView for expand button: ${selectors.chapterListExpandButton}")
        }
        
        // Check if we need to use WebView for expand button functionality
        val html = if (!selectors.chapterListExpandButton.isNullOrEmpty()) {
            // Use WebView to handle expand button click with memory management
            android.util.Log.d("JsonExtensionSource", "Using WebView for expand button functionality")
            try {
                withContext(Dispatchers.Main) {
                    // Force GC before WebView usage to free memory
                    System.gc()
                    
                    webViewScraper.scrapeWithExpandButton(
                        url = chapterListUrl,
                        expandButtonSelector = selectors.chapterListExpandButton,
                        customHeaders = config.settings.customHeaders
                    ).also {
                        // Force cleanup after WebView usage
                        System.gc()
                    }
                }
            } catch (e: OutOfMemoryError) {
                // Fallback to regular HTTP if WebView fails due to memory
                android.util.Log.w("JsonExtensionSource", "WebView failed due to memory, falling back to HTTP", e)
                httpClient.get(chapterListUrl)
            }
        } else {
            // Use regular HTTP client
            android.util.Log.d("JsonExtensionSource", "Using regular HTTP client (no expand button)")
            httpClient.get(chapterListUrl)
        }
        
        android.util.Log.d("JsonExtensionSource", "Retrieved HTML length: ${html.length}")
        val document = Jsoup.parse(html)
        
        var currentUrl = chapterListUrl
        var hasNextPage = true
        
        while (hasNextPage) {
            val pageHtml = if (currentUrl == chapterListUrl) html else httpClient.get(currentUrl)
            val pageDoc = if (currentUrl == chapterListUrl) document else Jsoup.parse(pageHtml)
            
            // Extract chapters from the page
            val chapterElements = pageDoc.select(selectors.chapterList)
            if (chapterElements.size > 0) {
                android.util.Log.d("JsonExtensionSource", "Found ${chapterElements.size} chapters on page")
            }
            
            chapterElements.forEachIndexed { index, element ->
                // Get the chapter title and URL using the specified selectors
                val titleElement = if (selectors.chapterTitle.isNotEmpty()) {
                    element.selectFirst(selectors.chapterTitle)
                } else {
                    element.selectFirst("a")
                }
                
                val urlElement = if (selectors.chapterUrl.isNotEmpty()) {
                    element.selectFirst(selectors.chapterUrl)
                } else {
                    element.selectFirst("a")
                }
                
                if (titleElement != null && urlElement != null) {
                    val chapterTitle = titleElement.text().trim()
                    val chapterUrl = urlElement.attr("href")
                    
                    if (chapterTitle.isNotEmpty() && chapterUrl.isNotEmpty()) {
                        // Extract date if selector is provided (simplified for performance)
                        val chapterDate = if (!selectors.chapterDate.isNullOrEmpty()) {
                            element.selectFirst(selectors.chapterDate)?.text() ?: ""
                        } else ""
                        
                        chapters.add(
                            Chapter(
                                id = generateChapterId(novelId, chapters.size + 1),
                                novelId = novelId,
                                chapterNumber = chapters.size + 1,
                                title = chapterTitle,
                                url = resolveUrl(chapterUrl),
                                dateUploaded = parseDate(chapterDate)
                            )
                        )
                    }
                }
                
                // Yield to UI thread periodically for large lists to prevent ANR
                if (chapterElements.size > 1000 && index % 100 == 0 && index > 0) {
                    // This is in a suspend function, so we can yield without blocking
                    kotlinx.coroutines.yield()
                }
            }
            
            // Get the next page URL
            val nextPageElement = if (!selectors.chapterListNextPage.isNullOrEmpty()) {
                pageDoc.selectFirst(selectors.chapterListNextPage)
            } else {
                pageDoc.selectFirst(".next a")
            }
            
            hasNextPage = nextPageElement != null
            if (hasNextPage) {
                val nextUrl = nextPageElement!!.attr("href")
                currentUrl = resolveUrl(nextUrl)
                // Add delay between requests
                delay(config.settings.delayBetweenRequests)
            }
        }
        
        android.util.Log.d("JsonExtensionSource", "Total chapters extracted: ${chapters.size}")
        android.util.Log.d("JsonExtensionSource", "Reverse chapter order setting: ${config.settings.reverseChapterOrder}")
        
        // Suggest garbage collection if we have many chapters to free up memory
        if (chapters.size > 1000) {
            android.util.Log.d("JsonExtensionSource", "Large chapter count detected (${chapters.size}), suggesting GC")
            System.gc()
        }
        
        // Reverse chapter order if configured to do so
        val finalChapters = if (config.settings.reverseChapterOrder) {
            android.util.Log.d("JsonExtensionSource", "Reversing chapter order and reassigning chapter numbers")
            
            // For very large lists, use memory-efficient processing with periodic yielding
            if (chapters.size > 1000) {
                val result = ArrayList<Chapter>(chapters.size)
                val batchSize = 500 // Process in smaller batches
                
                for (batchStart in 0 until chapters.size step batchSize) {
                    val batchEnd = minOf(batchStart + batchSize, chapters.size)
                    
                    // Process batch in reverse order
                    for (i in batchEnd - 1 downTo batchStart) {
                        val originalChapter = chapters[i]
                        val newChapterNumber = chapters.size - i
                        result.add(
                            originalChapter.copy(
                                chapterNumber = newChapterNumber,
                                id = generateChapterId(novelId, newChapterNumber)
                            )
                        )
                    }
                    
                    // Yield to UI thread every batch to prevent ANR
                    if (batchStart + batchSize < chapters.size) {
                        delay(1) // Very brief yield
                    }
                }
                
                // Clear original list early to free memory
                chapters.clear()
                System.gc() // Suggest cleanup
                result
            } else {
                // Regular processing for smaller lists
                val result = ArrayList<Chapter>(chapters.size)
                for (i in chapters.size - 1 downTo 0) {
                    val originalChapter = chapters[i]
                    val newChapterNumber = chapters.size - i
                    result.add(
                        originalChapter.copy(
                            chapterNumber = newChapterNumber,
                            id = generateChapterId(novelId, newChapterNumber)
                        )
                    )
                }
                chapters.clear()
                result
            }
        } else {
            chapters
        }
        
        android.util.Log.d("JsonExtensionSource", "=== Returning ${finalChapters.size} chapters ===")
        if (finalChapters.isNotEmpty()) {
            android.util.Log.d("JsonExtensionSource", "First chapter: ${finalChapters.first().title} (number: ${finalChapters.first().chapterNumber})")
            android.util.Log.d("JsonExtensionSource", "Last chapter: ${finalChapters.last().title} (number: ${finalChapters.last().chapterNumber})")
        }
        return finalChapters
    }
    
    override suspend fun getChapterContent(chapterUrl: String): String {
        val html = httpClient.get(chapterUrl)
        val document = Jsoup.parse(html)
        
        val contentElement = document.selectFirst(config.selectors.chapter.content)
        return contentElement?.html() ?: ""
    }
    
    override suspend fun getPopularNovels(page: Int): List<Novel> {
        if (config.urls.popular.isNullOrEmpty()) return emptyList()
        
        val popularUrl = config.urls.popular.replace("{page}", page.toString())
        val fullUrl = resolveUrl(popularUrl)
        val html = httpClient.get(fullUrl)
        val document = Jsoup.parse(html)
        
        return parseNovelList(document, config.selectors.search.novelList) { element ->
            val title = element.selectFirst(config.selectors.search.novelTitle)?.text() ?: ""
            val author = if (!config.selectors.search.novelAuthor.isNullOrEmpty()) {
                element.selectFirst(config.selectors.search.novelAuthor)?.text() ?: ""
            } else ""
            val coverUrl = if (!config.selectors.search.novelCover.isNullOrEmpty()) {
                element.selectFirst(config.selectors.search.novelCover)?.getBestImageUrl()
            } else null
            val resolvedCover = coverUrl ?: element.selectFirst("img[data-src]")?.getBestImageUrl()
                ?: element.selectFirst("img")?.getBestImageUrl() ?: ""
            val novelUrl = element.selectFirst(config.selectors.search.novelUrl)?.attr("href") ?: ""
            
            Novel(
                id = generateNovelId(novelUrl),
                title = title,
                author = author,
                coverUrl = resolveUrl(resolvedCover),
                sourceId = config.id,
                url = resolveUrl(novelUrl)
            )
        }
    }
    
    override suspend fun getLatestNovels(page: Int): List<Novel> {
        if (config.urls.latest.isNullOrEmpty()) return emptyList()
        
        val latestUrl = config.urls.latest.replace("{page}", page.toString())
        val fullUrl = resolveUrl(latestUrl)
        val html = httpClient.get(fullUrl)
        val document = Jsoup.parse(html)
        
        return parseNovelList(document, config.selectors.search.novelList) { element ->
            val title = element.selectFirst(config.selectors.search.novelTitle)?.text() ?: ""
            val author = if (!config.selectors.search.novelAuthor.isNullOrEmpty()) {
                element.selectFirst(config.selectors.search.novelAuthor)?.text() ?: ""
            } else ""
            val coverUrl = if (!config.selectors.search.novelCover.isNullOrEmpty()) {
                element.selectFirst(config.selectors.search.novelCover)?.getBestImageUrl()
            } else null
            val resolvedCover = coverUrl ?: element.selectFirst("img[data-src]")?.getBestImageUrl()
                ?: element.selectFirst("img")?.getBestImageUrl() ?: ""
            val novelUrl = element.selectFirst(config.selectors.search.novelUrl)?.attr("href") ?: ""
            
            Novel(
                id = generateNovelId(novelUrl),
                title = title,
                author = author,
                coverUrl = resolveUrl(resolvedCover),
                sourceId = config.id,
                url = resolveUrl(novelUrl)
            )
        }
    }
    
    private fun parseNovelList(
        document: Document,
        listSelector: String,
        novelMapper: (Element) -> Novel
    ): List<Novel> {
        return document.select(listSelector).mapNotNull { element ->
            try {
                novelMapper(element)
            } catch (e: Exception) {
                null // Skip malformed entries
            }
        }
    }
    
    private fun resolveUrl(url: String): String {
        return when {
            url.startsWith("http") -> url
            url.startsWith("//") -> "https:$url"
            url.startsWith("/") -> "${baseUrl.trimEnd('/')}$url"
            url.isNotEmpty() -> "${baseUrl.trimEnd('/')}/$url"
            else -> ""
        }
    }
    
    private fun generateNovelId(novelUrl: String): String {
        return "${config.id}_${novelUrl.hashCode().toString().replace("-", "")}"
    }
    
    private fun generateChapterId(novelId: String, chapterNumber: Int): String {
        return "${novelId}_chapter_$chapterNumber"
    }
    
    private fun extractIdFromUrl(url: String): String {
        // Extract the last part of the URL path as ID
        val uri = java.net.URI(url)
        val path = uri.path.trimEnd('/')
        return path.substringAfterLast('/')
    }
    
    private fun parseDate(dateString: String): Long {
        if (dateString.isBlank()) return System.currentTimeMillis()
        
        // Try common date formats
        val formats = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd",
            "MM/dd/yyyy",
            "dd/MM/yyyy",
            "MMM dd, yyyy",
            "MMMM dd, yyyy"
        )
        
        formats.forEach { pattern ->
            try {
                val formatter = java.time.format.DateTimeFormatter.ofPattern(pattern, java.util.Locale.ENGLISH)
                val localDate = if (pattern.contains("HH:mm:ss")) {
                    java.time.LocalDateTime.parse(dateString, formatter).atZone(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                } else {
                    java.time.LocalDate.parse(dateString, formatter).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
                }
                return localDate
            } catch (e: Exception) {
                // Continue to next format
            }
        }
        
        // If all parsing fails, return current time
        return System.currentTimeMillis()
    }
    
    private fun Element.getBestImageUrl(): String {
        return this.attr("data-src").takeIf { it.isNotBlank() } ?: // Common lazy load
            this.attr("data-lazy-src").takeIf { it.isNotBlank() } ?: // Alternative lazy load
            this.attr("data-original").takeIf { it.isNotBlank() } ?: // Some sites use this
            this.attr("data-img").takeIf { it.isNotBlank() } ?: // NovelBuddy specific
            this.attr("src").takeIf { it.isNotBlank() } ?: // Standard src
            this.attr("data-url").takeIf { it.isNotBlank() } ?: // Alternative data attribute
            ""
    }

    /**
     * Get the search page URL for manual browsing
     */
    fun getSearchPageUrl(): String {
        val searchTemplate = config.urls.search
        
        // If the search template contains parameters, create a clean search URL
        return when {
            searchTemplate.contains("{query}") -> {
                // Remove query and page parameters to get the search page
                val cleanSearchPath = searchTemplate
                    .substringBefore("?") // Remove query parameters
                    .replace("{query}", "") // Remove query placeholder
                    .replace("{page}", "") // Remove page placeholder
                    .removeSuffix("/") // Clean up trailing slash
                
                if (cleanSearchPath.startsWith("http")) {
                    cleanSearchPath
                } else {
                    "${baseUrl.trimEnd('/')}$cleanSearchPath"
                }
            }
            searchTemplate.startsWith("http") -> searchTemplate
            else -> "${baseUrl.trimEnd('/')}$searchTemplate"
        }.ifEmpty { baseUrl }
    }
}

suspend fun OkHttpClient.get(url: String): String = withContext(Dispatchers.IO) {
    val request = Request.Builder().url(url).get().build()
    try {
        val response = newCall(request).execute()
        if (response.isSuccessful) {
            response.body?.string() ?: ""
        } else {
            throw IOException("HTTP ${response.code}: ${response.message}")
        }
    } catch (e: IOException) {
        throw e
    }
}