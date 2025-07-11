package com.example.yomu.ui.sources.models

import com.example.yomu.data.entities.Extension

sealed class SourceItem {
    data class SectionHeader(val title: String) : SourceItem()
    data class SourceEntry(val extension: Extension, val isPinned: Boolean) : SourceItem()
} 