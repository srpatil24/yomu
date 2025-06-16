package com.example.yomu.ui.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Extension
import com.example.yomu.extensions.ExtensionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SourcesViewModel @Inject constructor(
    private val extensionManager: ExtensionManager
) : ViewModel() {

    val extensions: StateFlow<List<Extension>> =
        extensionManager.getExtensionInfo()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleEnabled(extension: Extension) {
        viewModelScope.launch {
            extensionManager.toggleExtensionStatus(extension.id, !extension.isActive)
        }
    }
} 