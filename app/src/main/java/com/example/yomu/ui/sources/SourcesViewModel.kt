package com.example.yomu.ui.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Extension
import com.example.yomu.extensions.ExtensionManager
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SourcesViewModel @Inject constructor(
    private val extensionManager: ExtensionManager,
    private val novelRepository: NovelRepository
) : ViewModel() {

    val extensions: StateFlow<List<Extension>> =
        extensionManager.getExtensionInfo()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleEnabled(extension: Extension) {
        viewModelScope.launch {
            extensionManager.toggleExtensionStatus(extension.id, !extension.isActive)
        }
    }

    fun deleteExtension(extensionId: String, deleteLibrary: Boolean, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val uninstall = extensionManager.uninstallExtension(extensionId)
            if (uninstall.isSuccess) {
                if (deleteLibrary) {
                    novelRepository.deleteNovelsBySource(extensionId)
                }
                onResult(true, null)
            } else {
                onResult(false, uninstall.exceptionOrNull()?.message)
            }
        }
    }
} 