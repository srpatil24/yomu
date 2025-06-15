package com.example.yomu.ui.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.ExtensionInfo
import com.example.yomu.extensions.ExtensionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SourcesViewModel(
    private val extensionManager: ExtensionManager
) : ViewModel() {

    private val _extensions = MutableStateFlow<List<ExtensionInfo>>(emptyList())
    val extensions: StateFlow<List<ExtensionInfo>> = _extensions.asStateFlow()

    init {
        viewModelScope.launch {
            extensionManager.getExtensionInfo().collect { list ->
                _extensions.value = list
            }
        }
    }

    fun toggleEnabled(extension: ExtensionInfo) {
        viewModelScope.launch {
            extensionManager.toggleExtensionStatus(extension.id, !extension.isEnabled)
        }
    }

    @Suppress("UNCHECKED_CAST")
    class Factory(private val extensionManager: ExtensionManager) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SourcesViewModel::class.java)) {
                return SourcesViewModel(extensionManager) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
} 