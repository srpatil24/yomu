package com.example.yomu.ui.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Extension
import com.example.yomu.extensions.ExtensionManager
import com.example.yomu.repository.NovelRepository
import com.example.yomu.ui.sources.models.SourceItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SourcesViewModel @Inject constructor(
    private val extensionManager: ExtensionManager,
    private val novelRepository: NovelRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val allExtensions = extensionManager.getExtensionInfo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val extensions: StateFlow<List<SourceItem>> = combine(
        allExtensions,
        _searchQuery
    ) { extensions, query ->
        val filteredExtensions = if (query.isBlank()) {
            extensions
        } else {
            extensions.filter { extension ->
                extension.name.contains(query, ignoreCase = true) ||
                extension.lang.contains(query, ignoreCase = true) ||
                extension.sourceUrl.contains(query, ignoreCase = true)
            }
        }
        
        createSectionedList(filteredExtensions)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun createSectionedList(extensions: List<Extension>): List<SourceItem> {
        val result = mutableListOf<SourceItem>()
        
        // Group extensions by pinned status and language
        val pinnedExtensions = extensions.filter { it.isPinned }
        val unpinnedExtensions = extensions.filter { !it.isPinned }
        
        // Add pinned section if there are pinned extensions
        if (pinnedExtensions.isNotEmpty()) {
            result.add(SourceItem.SectionHeader("Pinned"))
            pinnedExtensions.sortedBy { it.name }.forEach { extension ->
                result.add(SourceItem.SourceEntry(extension, true))
            }
        }
        
        // Group unpinned extensions by language
        val languageGroups = unpinnedExtensions.groupBy { it.lang }.toSortedMap()
        
        languageGroups.forEach { (langCode, extensionsInLang) ->
            if (extensionsInLang.isNotEmpty()) {
                val languageName = getLanguageName(langCode)
                result.add(SourceItem.SectionHeader(languageName))
                extensionsInLang.sortedBy { it.name }.forEach { extension ->
                    result.add(SourceItem.SourceEntry(extension, false))
                }
            }
        }
        
        return result
    }

    private fun getLanguageName(langCode: String): String {
        return when (langCode.lowercase()) {
            "en" -> "English"
            "jp", "ja" -> "Japanese"
            "cn", "zh" -> "Chinese"
            "kr", "ko" -> "Korean"
            "es" -> "Spanish"
            "fr" -> "French"
            "de" -> "German"
            "it" -> "Italian"
            "pt" -> "Portuguese"
            "ru" -> "Russian"
            else -> langCode.uppercase()
        }
    }

    fun searchSources(query: String) {
        _searchQuery.value = query
    }

    fun togglePin(extension: Extension, isPinned: Boolean) {
        viewModelScope.launch {
            extensionManager.toggleExtensionPinStatus(extension.id, isPinned)
        }
    }

    fun refreshSources() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                extensionManager.loadExtensions()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleEnabled(extension: Extension) {
        viewModelScope.launch {
            extensionManager.toggleExtensionStatus(extension.id, !extension.isActive)
        }
    }

    fun deleteExtension(extensionId: String, deleteLibrary: Boolean, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val uninstall = extensionManager.uninstallExtension(extensionId)
                if (uninstall.isSuccess) {
                    if (deleteLibrary) {
                        novelRepository.deleteNovelsBySource(extensionId)
                    }
                    onResult(true, null)
                } else {
                    onResult(false, uninstall.exceptionOrNull()?.message)
                }
            } finally {
                _isLoading.value = false
            }
        }
    }
} 