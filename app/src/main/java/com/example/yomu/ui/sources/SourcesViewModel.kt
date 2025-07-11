package com.example.yomu.ui.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Extension
import com.example.yomu.extensions.ExtensionManager
import com.example.yomu.repository.NovelRepository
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

    val extensions: StateFlow<List<Extension>> = combine(
        allExtensions,
        _searchQuery
    ) { extensions, query ->
        if (query.isBlank()) {
            extensions
        } else {
            extensions.filter { extension ->
                extension.name.contains(query, ignoreCase = true) ||
                extension.lang.contains(query, ignoreCase = true) ||
                extension.sourceUrl.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun searchSources(query: String) {
        _searchQuery.value = query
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