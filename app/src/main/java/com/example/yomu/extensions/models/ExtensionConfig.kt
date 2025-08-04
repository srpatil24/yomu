package com.example.yomu.extensions.models

import com.google.gson.annotations.SerializedName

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
    val urls: UrlConfig,
    val settings: ExtensionSettings = ExtensionSettings()
)

/**
 * CSS/XPath selectors for different page elements
 */
data class SelectorConfig(
    val search: SearchSelectors,
    val popular: PopularSelectors? = null, // Optional popular novels selectors
    val latest: LatestSelectors? = null,   // Optional latest novels selectors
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
    val novelAuthor: String? = "",
    @SerializedName("novel_cover")
    val novelCover: String? = "",
    @SerializedName("novel_url")
    val novelUrl: String,
    @SerializedName("next_page")
    val nextPage: String? = ""
)

/**
 * Selectors for popular novels page (optional)
 */
data class PopularSelectors(
    @SerializedName("novel_list")
    val novelList: String,
    @SerializedName("novel_title")
    val novelTitle: String,
    @SerializedName("novel_author")
    val novelAuthor: String? = "",
    @SerializedName("novel_cover")
    val novelCover: String? = "",
    @SerializedName("novel_url")
    val novelUrl: String,
    @SerializedName("next_page")
    val nextPage: String? = ""
)

/**
 * Selectors for latest novels page (optional)
 */
data class LatestSelectors(
    @SerializedName("novel_list")
    val novelList: String,
    @SerializedName("novel_title")
    val novelTitle: String,
    @SerializedName("novel_author")
    val novelAuthor: String? = "",
    @SerializedName("novel_cover")
    val novelCover: String? = "",
    @SerializedName("novel_url")
    val novelUrl: String,
    @SerializedName("next_page")
    val nextPage: String? = ""
)

/**
 * Selectors for novel detail page
 */
data class NovelSelectors(
    val title: String,
    val author: String? = "",
    val description: String? = "",
    val cover: String? = "",
    val status: String? = "",
    val genres: String? = "",
    @SerializedName("chapter_list")
    val chapterList: String,
    @SerializedName("chapter_title")
    val chapterTitle: String,
    @SerializedName("chapter_url")
    val chapterUrl: String,
    @SerializedName("chapter_date")
    val chapterDate: String? = "",
    @SerializedName("chapter_list_next_page")
    val chapterListNextPage: String? = "",
    @SerializedName("chapter_list_expand_button")
    val chapterListExpandButton: String? = ""
)

/**
 * Selectors for chapter content page
 */
data class ChapterSelectors(
    val content: String,
    val title: String? = "",
    @SerializedName("next_chapter")
    val nextChapter: String? = "",
    @SerializedName("prev_chapter")
    val prevChapter: String? = ""
)

/**
 * URL templates for different operations
 */
data class UrlConfig(
    val search: String,
    val popular: String? = "",
    val latest: String? = "",
    @SerializedName("novel_detail")
    val novelDetail: String? = "",
    @SerializedName("chapter_list")
    val chapterList: String? = ""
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
    val searchDelay: Long = 1000L,
    @SerializedName("reverse_chapter_order")
    val reverseChapterOrder: Boolean = false,
    @SerializedName("separate_chapter_list_page")
    val separateChapterListPage: Boolean = false,
    @SerializedName("ajax_search")
    val ajaxSearch: AjaxSearchConfig? = null
)

/**
 * Configuration for AJAX-based search functionality
 * Used for sources where search is performed via JavaScript on the current page
 * instead of navigating to a new URL
 */
data class AjaxSearchConfig(
    @SerializedName("search_page_url")
    val searchPageUrl: String, // The base URL of the search page
    @SerializedName("search_input_selector")
    val searchInputSelector: String, // CSS selector for the search input field
    @SerializedName("search_button_selector")
    val searchButtonSelector: String, // CSS selector for the search button
    @SerializedName("wait_for_results_selector")
    val waitForResultsSelector: String, // CSS selector to wait for before extracting results
    @SerializedName("results_container_selector")
    val resultsContainerSelector: String? = null, // Optional: container to check for results
    @SerializedName("no_results_selector")
    val noResultsSelector: String? = null, // Optional: selector indicating no results found
    @SerializedName("loading_selector")
    val loadingSelector: String? = null, // Optional: selector for loading indicator
    @SerializedName("max_wait_time")
    val maxWaitTime: Long = 10000L, // Maximum time to wait for results (milliseconds)
    @SerializedName("additional_wait_time")
    val additionalWaitTime: Long = 2000L, // Additional time to wait after results appear
    @SerializedName("pre_search_script")
    val preSearchScript: String? = null, // Optional: JavaScript to execute before search
    @SerializedName("post_search_script")
    val postSearchScript: String? = null, // Optional: JavaScript to execute after search
    @SerializedName("search_trigger_events")
    val searchTriggerEvents: List<String> = listOf("click"), // Events to trigger on search button
    @SerializedName("clear_input_before_search")
    val clearInputBeforeSearch: Boolean = true, // Whether to clear input field before typing
    @SerializedName("simulate_typing")
    val simulateTyping: Boolean = false, // Whether to simulate typing instead of setting value directly
    @SerializedName("typing_delay")
    val typingDelay: Long = 100L // Delay between keystrokes when simulating typing
) 