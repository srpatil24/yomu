package com.example.yomu.extensions.models

import com.google.gson.annotations.SerializedName

/**
 * CSS/XPath selectors for different page elements
 */
data class SelectorConfig(
    val search: SearchSelectors,
    val novel: NovelSelectors,
    val chapter: ChapterSelectors,
    @SerializedName("urls")
    val url: UrlConfig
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
    val chapterDate: String = "",
    @SerializedName("next_page")
    val nextPage: String = ""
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
 * URL templates for different operations
 */
data class UrlConfig(
    val search: String,
    val popular: String = "",
    val latest: String = "",
    @SerializedName("novel_detail")
    val novelDetail: String = "",
    @SerializedName("chapter_list")
    val chapterList: String = ""
) 