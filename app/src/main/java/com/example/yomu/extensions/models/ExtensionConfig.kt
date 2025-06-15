package com.example.yomu.extensions.models

import com.google.gson.annotations.SerializedName
import java.net.URL

/**
 * Configuration for JSON-based extensions
 */
data class ExtensionConfig(
    val id: String,
    val name: String,
    @SerializedName("base_url")
    val baseUrl: String,
    val lang: String = "en",
    val version: String = "1.0",
    val author: String = "",
    val description: String = "",
    @SerializedName("icon_url")
    val iconUrl: String = "",
    val selectors: SelectorConfig,
    val settings: ExtensionSettings = ExtensionSettings(),
    val url: URL
)

/**
 * CSS/XPath selectors for different page elements
 */
data class SelectorConfig(
    val search: SearchSelectors,
    val novel: NovelSelectors,
    val chapter: ChapterSelectors
)

/**
 * Selectors for search results page
 */
data class SearchSelectors(
    @SerializedName("novel_list")
    val novelList: String,
    @SerializedName("novel_title")
    val novelTitle: String,
    @SerializedName("novel_author")
    val novelAuthor: String = "",
    @SerializedName("novel_cover")
    val novelCover: String = "",
    @SerializedName("novel_url")
    val novelUrl: String,
    @SerializedName("next_page")
    val nextPage: String = ""
)

/**
 * Selectors for novel detail page
 */
data class NovelSelectors(
    val title: String,
    val author: String = "",
    val description: String = "",
    val cover: String = "",
    val status: String = "",
    val genres: String = "",
    @SerializedName("chapter_list")
    val chapterList: String,
    @SerializedName("chapter_title")
    val chapterTitle: String,
    @SerializedName("chapter_url")
    val chapterUrl: String,
    @SerializedName("chapter_date")
    val chapterDate: String = ""
)

/**
 * Selectors for chapter content page
 */
data class ChapterSelectors(
    val content: String,
    val title: String = "",
    @SerializedName("next_chapter")
    val nextChapter: String = "",
    @SerializedName("prev_chapter")
    val prevChapter: String = ""
)

/**
 * Extension-specific settings
 */
data class ExtensionSettings(
    @SerializedName("delay_between_requests")
    val delayBetweenRequests: Long = 3000L, // 3 seconds default
    @SerializedName("max_concurrent_requests")
    val maxConcurrentRequests: Int = 1,
    @SerializedName("use_cloudflare_bypass")
    val useCloudflareBypass: Boolean = false,
    @SerializedName("custom_headers")
    val customHeaders: Map<String, String> = emptyMap(),
    @SerializedName("requires_login")
    val requiresLogin: Boolean = false,
    @SerializedName("search_delay")
    val searchDelay: Long = 1000L
) 