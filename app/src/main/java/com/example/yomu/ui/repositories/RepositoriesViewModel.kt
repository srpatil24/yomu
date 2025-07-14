package com.example.yomu.ui.repositories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.dao.TrackedRepoDao
import com.example.yomu.data.dao.RepoExtensionDao
import com.example.yomu.data.entities.TrackedRepo
import com.example.yomu.data.entities.RepoExtensionCrossRef
import com.example.yomu.util.UniversalRepoImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RepositoriesViewModel @Inject constructor(
    private val repoDao: TrackedRepoDao,
    private val repoExtDao: RepoExtensionDao,
    private val importer: UniversalRepoImporter
) : ViewModel() {

    val repos: StateFlow<List<TrackedRepo>> = repoDao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    fun addRepo(url: String, overwriteConflicts: Boolean = false, onError: (String) -> Unit, onConflicts: (List<String>, () -> Unit) -> Unit, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = importer.importRepo(url, overwriteConflicts)
            if (result.errors.isNotEmpty()) {
                onError(result.errors.joinToString("\n"))
                _isLoading.value = false
                return@launch
            }
            if (result.conflicts.isNotEmpty() && !overwriteConflicts) {
                onConflicts(result.conflicts) {
                    addRepo(url, true, onError, onConflicts, onSuccess)
                }
                _isLoading.value = false
                return@launch
            }
            repoDao.upsert(TrackedRepo(url, System.currentTimeMillis()))
            _isLoading.value = false
            onSuccess()
        }
    }

    fun refreshAll(onMessage: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            for (repo in repos.value) {
                val result = importer.importRepo(repo.url, false)
                if (result.imported > 0) repoDao.upsert(repo.copy(lastSynced = System.currentTimeMillis()))
                if (result.errors.isNotEmpty()) onMessage("${repo.url}: ${result.errors.joinToString()}")
            }
            _isLoading.value = false
        }
    }

    fun addLocalExtension(sourceId: String) {
        viewModelScope.launch {
            val repoKey = "local:$sourceId"
            repoDao.upsert(com.example.yomu.data.entities.TrackedRepo(repoKey, System.currentTimeMillis()))
            repoExtDao.insert(RepoExtensionCrossRef(repoKey, sourceId))
        }
    }

    fun deleteRepo(repo: TrackedRepo, deleteSources: Boolean, deleteLibrary: Boolean, novelRepository: com.example.yomu.repository.NovelRepository, extensionManager: com.example.yomu.extensions.ExtensionManager) {
        viewModelScope.launch {
            if (deleteSources) {
                val extIds = repoExtDao.getExtensionIdsForRepo(repo.url)
                for (id in extIds) {
                    extensionManager.uninstallExtension(id)
                    if (deleteLibrary) {
                        novelRepository.deleteNovelsBySource(id)
                    }
                    repoExtDao.deleteByExtension(id)
                }
            }
            repoExtDao.deleteByRepo(repo.url)
            repoDao.delete(repo)
        }
    }
} 