package com.example.yomu.extensions

import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.extensions.models.ExtensionConfig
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
    private val httpClient: OkHttpClient
) : ExtensionSource {
    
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
            val author = if (config.selectors.search.novelAuthor.isNotEmpty()) {
                element.selectFirst(config.selectors.search.novelAuthor)?.text() ?: ""
            } else ""
            val coverUrl = if (config.selectors.search.novelCover.isNotEmpty()) {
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
            selectors.title.isNotEmpty() -> {
                document.selectFirst(selectors.title)?.text()
                    ?: document.selectFirst("meta[property='og:title']")?.attr("content")
                    ?: ""
            }
            else -> document.selectFirst("meta[property='og:title']")?.attr("content") ?: ""
        }.trim()
        
        // Try multiple ways to get the author
        val author = when {
            selectors.author.isNotEmpty() -> {
                document.selectFirst(selectors.author)?.text()
                    ?: document.selectFirst("h4.font-white a")?.text()
                    ?: ""
            }
            else -> document.selectFirst("h4.font-white a")?.text() ?: ""
        }.trim()
        
        val description = if (selectors.description.isNotEmpty()) {
            document.selectFirst(selectors.description)?.text() ?: ""
        } else ""
        
        // Try multiple ways to get the cover URL
        val coverUrl = when {
            selectors.cover.isNotEmpty() -> {
                document.selectFirst(selectors.cover)?.attr("src")
                    ?: document.selectFirst(selectors.cover)?.attr("data-src")
                    ?: document.selectFirst("meta[property='og:image']")?.attr("content")
                    ?: ""
            }
            else -> document.selectFirst("meta[property='og:image']")?.attr("content") ?: ""
        }
        
        val status = if (selectors.status.isNotEmpty()) {
            document.selectFirst(selectors.status)?.text() ?: ""
        } else ""
        val genres = if (selectors.genres.isNotEmpty()) {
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
        val html = httpClient.get(novelUrl)
        val document = Jsoup.parse(html)
        val selectors = config.selectors.novel
        
        val novelId = generateNovelId(novelUrl)
        val chapters = mutableListOf<Chapter>()
        var currentUrl = novelUrl
        var hasNextPage = true
        
        // Check if this is a paginated source by looking for .next on the first page
        val isPaginated = document.selectFirst(".next") != null
        
        while (hasNextPage) {
            val pageHtml = if (currentUrl == novelUrl) html else httpClient.get(currentUrl)
            val pageDoc = if (currentUrl == novelUrl) document else Jsoup.parse(pageHtml)
            
            if (isPaginated) {
                // For paginated sources (like NovelFull), get all chapter links
                pageDoc.select("${selectors.chapterList} a").forEach { element ->
                    val chapterTitle = element.text()
                    val chapterUrl = element.attr("href")
                    
                    if (chapterUrl.isNotEmpty()) {
                        chapters.add(
                            Chapter(
                                id = generateChapterId(novelId, chapters.size + 1),
                                novelId = novelId,
                                chapterNumber = chapters.size + 1,
                                title = chapterTitle,
                                url = resolveUrl(chapterUrl)
                            )
                        )
                    }
                }
            } else {
                // For non-paginated sources (like RoyalRoad), get only first link from each chapter block
                pageDoc.select(selectors.chapterList).forEach { element ->
                    val firstLink = element.selectFirst("a")
                    if (firstLink != null) {
                        val chapterTitle = firstLink.text()
                        val chapterUrl = firstLink.attr("href")
                        
                        if (chapterUrl.isNotEmpty()) {
                            chapters.add(
                                Chapter(
                                    id = generateChapterId(novelId, chapters.size + 1),
                                    novelId = novelId,
                                    chapterNumber = chapters.size + 1,
                                    title = chapterTitle,
                                    url = resolveUrl(chapterUrl)
                                )
                            )
                        }
                    }
                }
            }
            
            // Get the next page URL directly from the .next button
            val nextPageElement = pageDoc.selectFirst(".next a")
            hasNextPage = nextPageElement != null
            if (hasNextPage) {
                val nextUrl = nextPageElement!!.attr("href")
                currentUrl = resolveUrl(nextUrl)
                // Add delay between requests
                delay(config.settings.delayBetweenRequests)
            }
        }
        
        return chapters // No need to reverse since chapters are already in order
    }
    
    override suspend fun getChapterContent(chapterUrl: String): String {
        val html = httpClient.get(chapterUrl)
        val document = Jsoup.parse(html)
        
        val contentElement = document.selectFirst(config.selectors.chapter.content)
        return contentElement?.html() ?: ""
    }
    
    override suspend fun getPopularNovels(page: Int): List<Novel> {
        if (config.urls.popular.isEmpty()) return emptyList()
        
        val popularUrl = config.urls.popular.replace("{page}", page.toString())
        val fullUrl = resolveUrl(popularUrl)
        val html = httpClient.get(fullUrl)
        val document = Jsoup.parse(html)
        
        return parseNovelList(document, config.selectors.search.novelList) { element ->
            val title = element.selectFirst(config.selectors.search.novelTitle)?.text() ?: ""
            val author = if (config.selectors.search.novelAuthor.isNotEmpty()) {
                element.selectFirst(config.selectors.search.novelAuthor)?.text() ?: ""
            } else ""
            val coverUrl = if (config.selectors.search.novelCover.isNotEmpty()) {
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
        if (config.urls.latest.isEmpty()) return emptyList()
        
        val latestUrl = config.urls.latest.replace("{page}", page.toString())
        val fullUrl = resolveUrl(latestUrl)
        val html = httpClient.get(fullUrl)
        val document = Jsoup.parse(html)
        
        return parseNovelList(document, config.selectors.search.novelList) { element ->
            val title = element.selectFirst(config.selectors.search.novelTitle)?.text() ?: ""
            val author = if (config.selectors.search.novelAuthor.isNotEmpty()) {
                element.selectFirst(config.selectors.search.novelAuthor)?.text() ?: ""
            } else ""
            val coverUrl = if (config.selectors.search.novelCover.isNotEmpty()) {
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
    
    private fun Element.getBestImageUrl(): String {
        return this.attr("data-src").takeIf { it.isNotBlank() } ?: // RoyalRoad lazy load
            this.attr("data-lazy-src").takeIf { it.isNotBlank() } ?: // common alt attribute
            this.attr("src")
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