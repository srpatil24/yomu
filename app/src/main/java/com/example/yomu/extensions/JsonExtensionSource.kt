package com.example.yomu.extensions

import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.extensions.models.ExtensionConfig
import com.example.yomu.network.HttpClient
import kotlinx.coroutines.delay
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.util.*

/**
 * Extension source implementation based on JSON configuration
 */
class JsonExtensionSource(
    private val config: ExtensionConfig,
    private val httpClient: HttpClient
) : ExtensionSource {
    
    override val id: String = config.id
    override val name: String = config.name
    override val baseUrl: String = config.baseUrl
    override val lang: String = config.lang
    override val version: String = config.version
    
    override suspend fun searchNovels(query: String, page: Int): List<Novel> {
        delay(config.settings.searchDelay)
        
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
        delay(config.settings.delayBetweenRequests)
        
        val html = httpClient.get(novelUrl)
        val document = Jsoup.parse(html)
        val selectors = config.selectors.novel
        
        val title = document.selectFirst(selectors.title)?.text() ?: ""
        val author = if (selectors.author.isNotEmpty()) {
            document.selectFirst(selectors.author)?.text() ?: ""
        } else ""
        val description = if (selectors.description.isNotEmpty()) {
            document.selectFirst(selectors.description)?.text() ?: ""
        } else ""
        val coverUrl = if (selectors.cover.isNotEmpty()) {
            document.selectFirst(selectors.cover)?.attr("src") ?: ""
        } else ""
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
        delay(config.settings.delayBetweenRequests)
        
        val chapterListUrl = if (config.urls.chapterList.isNotEmpty()) {
            config.urls.chapterList.replace("{novel_url}", novelUrl)
        } else novelUrl
        
        val html = httpClient.get(chapterListUrl)
        val document = Jsoup.parse(html)
        val selectors = config.selectors.novel
        
        val novelId = generateNovelId(novelUrl)
        val chapters = mutableListOf<Chapter>()
        
        document.select(selectors.chapterList).forEachIndexed { index, element ->
            val chapterTitle = element.selectFirst(selectors.chapterTitle)?.text() ?: ""
            val chapterUrl = element.selectFirst(selectors.chapterUrl)?.attr("href") ?: ""
            
            if (chapterUrl.isNotEmpty()) {
                chapters.add(
                    Chapter(
                        id = generateChapterId(novelId, index + 1),
                        novelId = novelId,
                        chapterNumber = index + 1,
                        title = chapterTitle,
                        url = resolveUrl(chapterUrl)
                    )
                )
            }
        }
        
        return chapters
    }
    
    override suspend fun getChapterContent(chapterUrl: String): String {
        delay(config.settings.delayBetweenRequests)
        
        val html = httpClient.get(chapterUrl)
        val document = Jsoup.parse(html)
        
        val contentElement = document.selectFirst(config.selectors.chapter.content)
        return contentElement?.html() ?: ""
    }
    
    override suspend fun getPopularNovels(page: Int): List<Novel> {
        if (config.urls.popular.isEmpty()) return emptyList()
        
        delay(config.settings.delayBetweenRequests)
        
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
        
        delay(config.settings.delayBetweenRequests)
        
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
}