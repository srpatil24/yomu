package com.example.yomu.ui.repositories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.dao.TrackedRepoDao
import com.example.yomu.data.entities.TrackedRepo
import com.example.yomu.util.GitHubRepoImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RepositoriesViewModel @Inject constructor(
    private val repoDao: TrackedRepoDao,
    private val importer: GitHubRepoImporter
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
} 