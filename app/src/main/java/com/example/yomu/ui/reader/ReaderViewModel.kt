package com.example.yomu.ui.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.data.entities.ReadingHistory
import com.example.yomu.repository.NovelRepository
import com.example.yomu.repository.OfflineModeException
import com.example.yomu.util.AppModeManager
import com.example.yomu.util.ReadingProgressManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.cancel
import androidx.core.text.HtmlCompat

data class NavigationState(
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val currentChapterNumber: Int = 0,
    val totalChapters: Int = 0,
    val progressText: String = ""
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val novelRepository: NovelRepository,
    private val appModeManager: AppModeManager,
    private val readingProgressManager: ReadingProgressManager,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val novelId: String = savedStateHandle.get<String>(ReaderActivity.EXTRA_NOVEL_ID)!!
    private val chapterId: String = savedStateHandle.get<String>(ReaderActivity.EXTRA_CHAPTER_ID)!!

    private val _currentChapter = MutableStateFlow<Chapter?>(null)
    val currentChapter = _currentChapter.asStateFlow()

    private val _novel = MutableStateFlow<Novel?>(null)
    val novel: StateFlow<Novel?> = _novel

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _navigationState = MutableStateFlow(NavigationState())
    val navigationState = _navigationState.asStateFlow()

    private val _chapterList = MutableStateFlow<List<Chapter>>(emptyList())
    val chapterList: StateFlow<List<Chapter>> = _chapterList

    private var allChapters: List<Chapter> = emptyList()
    private var availableChapters: List<Chapter> = emptyList() // Filtered list for offline mode
    private var currentChapterIndex: Int = 0
    private var readingStartTime: Long = 0
    private var lastScrollPos: Int = 0
    private var readMarked: Boolean = false
    private var lastProgressPercent: Int = 0

    // Font zoom percentage (WebView textZoom).
    private val prefs = appContext.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    private val _fontZoom = MutableStateFlow(prefs.getInt("font_zoom", 100))
    val fontZoom: StateFlow<Int> = _fontZoom.asStateFlow()

    init {
        loadNovelAndChapter()
    }

    private fun loadNovelAndChapter() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                // Load novel
                val novel = novelRepository.getNovelByIdOnce(novelId)
                if (novel == null) {
                    _error.value = "Novel not found"
                    return@launch
                }
                _novel.value = novel

                // Load all chapters for navigation
                novelRepository.getChaptersByNovelId(novelId).collect { chapters ->
                    allChapters = chapters.sortedBy { it.chapterNumber }
                    
                    // Filter chapters based on offline mode
                    availableChapters = if (appModeManager.isNetworkAllowed()) {
                        allChapters // All chapters available in online mode
                    } else {
                        allChapters.filter { it.isDownloaded } // Only downloaded chapters in offline mode
                    }
                    
                    // Update the UI with available chapters
                    _chapterList.value = availableChapters
                    
                    // Find current chapter in the available chapters list
                    val chapterIndex = availableChapters.indexOfFirst { it.id == chapterId }
                    if (chapterIndex >= 0) {
                        currentChapterIndex = chapterIndex
                        val chapter = availableChapters[chapterIndex]
                        
                        // Load chapter content if needed and allowed
                        if (chapter.content.isEmpty()) {
                            if (appModeManager.isNetworkAllowed()) {
                                loadChapterContent(chapter)
                            } else {
                                _error.value = "Chapter not downloaded. Cannot load in offline mode."
                                _isLoading.value = false
                                return@collect
                            }
                        } else {
                            _currentChapter.value = chapter
                        }
                        
                        updateNavigationState()
                        recordReadingSession(chapter)
                        readMarked = chapter.isRead
                        
                        // Handle auto-download while reading (only if not disabled)
                        viewModelScope.launch {
                            val autoDownloadSetting = readingProgressManager.getAutoDownloadSetting()
                            if (autoDownloadSetting != "Disabled" && autoDownloadSetting != "None") {
                                readingProgressManager.handleCurrentChapterDownload(novel.id, chapter.chapterNumber)
                                readingProgressManager.handleAutoDownloadWhileReading(novel.id, chapter.chapterNumber)
                            }
                        }
                    } else {
                        if (appModeManager.isNetworkAllowed()) {
                            _error.value = "Chapter not found"
                        } else {
                            _error.value = "Chapter not downloaded. Cannot access in offline mode."
                        }
                    }
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _isLoading.value = false
                _error.value = e.message ?: "Failed to load chapter"
            }
        }
    }

    private suspend fun loadChapterContent(chapter: Chapter) {
        try {
            val novel = _novel.value ?: return
            
            // Check if we can load content (network available)
            if (!appModeManager.isNetworkAllowed()) {
                _error.value = "Cannot load chapter content in offline mode"
                return
            }
            
            // Only load content if it's empty
            if (chapter.content.isEmpty()) {
                val content = novelRepository.getChapterContent(chapter.url, novel.sourceId)
                
                if (content.isNotEmpty()) {
                    // Check if auto-download is disabled
                    val autoDownloadSetting = readingProgressManager.getAutoDownloadSetting()
                    if (autoDownloadSetting == "Disabled" || autoDownloadSetting == "None") {
                        // Don't mark as downloaded, just load content for reading
                        novelRepository.loadChapterContentForReading(chapter.id, content)
                    } else {
                        // Mark as downloaded (original behavior)
                        novelRepository.updateChapterContent(chapter.id, content)
                    }
                    _currentChapter.value = chapter.copy(content = content)
                } else {
                    _error.value = "Failed to load chapter content"
                }
            } else {
                _currentChapter.value = chapter
            }
        } catch (e: OfflineModeException) {
            _error.value = "Cannot load chapter content in offline mode"
        } catch (e: Exception) {
            _error.value = e.message ?: "Failed to load chapter content"
        }
    }

    fun navigateNextChapter() {
        if (currentChapterIndex < availableChapters.size - 1) {
            val nextIndex = currentChapterIndex + 1
            saveCurrentProgress()
            currentChapterIndex = nextIndex
            val nextChapter = availableChapters[currentChapterIndex]
            
            viewModelScope.launch {
                if (nextChapter.content.isEmpty()) {
                    if (appModeManager.isNetworkAllowed()) {
                        loadChapterContent(nextChapter)
                    } else {
                        _error.value = "Next chapter not downloaded. Cannot access in offline mode."
                        currentChapterIndex = nextIndex - 1 // Revert
                        return@launch
                    }
                } else {
                    _currentChapter.value = nextChapter
                }
                updateNavigationState()
                recordReadingSession(nextChapter)
                
                // Handle auto-download while reading (only if not disabled)
                val autoDownloadSetting = readingProgressManager.getAutoDownloadSetting()
                if (autoDownloadSetting != "Disabled" && autoDownloadSetting != "None") {
                    readingProgressManager.handleCurrentChapterDownload(_novel.value?.id ?: "", nextChapter.chapterNumber)
                    readingProgressManager.handleAutoDownloadWhileReading(_novel.value?.id ?: "", nextChapter.chapterNumber)
                }
            }
        }
    }

    fun navigatePreviousChapter() {
        if (currentChapterIndex > 0) {
            val prevIndex = currentChapterIndex - 1
            saveCurrentProgress()
            currentChapterIndex = prevIndex
            val prevChapter = availableChapters[currentChapterIndex]
            
            viewModelScope.launch {
                if (prevChapter.content.isEmpty()) {
                    if (appModeManager.isNetworkAllowed()) {
                        loadChapterContent(prevChapter)
                    } else {
                        _error.value = "Previous chapter not downloaded. Cannot access in offline mode."
                        currentChapterIndex = prevIndex + 1 // Revert
                        return@launch
                    }
                } else {
                    _currentChapter.value = prevChapter
                }
                updateNavigationState()
                recordReadingSession(prevChapter)
                
                // Handle auto-download while reading (only if not disabled)
                val autoDownloadSetting = readingProgressManager.getAutoDownloadSetting()
                if (autoDownloadSetting != "Disabled" && autoDownloadSetting != "None") {
                    readingProgressManager.handleCurrentChapterDownload(_novel.value?.id ?: "", prevChapter.chapterNumber)
                    readingProgressManager.handleAutoDownloadWhileReading(_novel.value?.id ?: "", prevChapter.chapterNumber)
                }
            }
        }
    }

    private fun findNextAvailableChapter(fromIndex: Int): Int {
        return if (fromIndex + 1 < availableChapters.size) fromIndex + 1 else -1
    }

    private fun findPreviousAvailableChapter(fromIndex: Int): Int {
        return if (fromIndex - 1 >= 0) fromIndex - 1 else -1
    }

    fun updateScrollPosition(scrollY: Int, progressPercent: Int) {
        val currentChapter = _currentChapter.value ?: return

        lastScrollPos = scrollY

        // We intentionally avoid mutating _currentChapter or _chapterList here to prevent constant
        // emissions that would cause the WebView to reload (jitter). Scroll position is preserved in
        // memory via lastScrollPos and persisted when the reader pauses/exits.

        // Update progress in navigation state
        lastProgressPercent = progressPercent

        val updatedState = _navigationState.value.copy(
            progressText = "Chapter ${currentChapter.chapterNumber} • ${progressPercent}%"
        )
        _navigationState.value = updatedState

        // Mark as read if near the bottom (>=95%) and not already marked - respect incognito mode
        if (!readMarked && progressPercent >= 95 && appModeManager.shouldSaveProgress()) {
            readMarked = true
            viewModelScope.launch {
                novelRepository.setChapterReadStatus(currentChapter.id, true)
            }
        }
    }

    fun saveReadingProgress() {
        saveCurrentProgress()
    }

    private fun saveCurrentProgress() {
        val chapter = _currentChapter.value ?: return
        val novel = _novel.value ?: return
        
        // Only save progress if not in incognito mode
        if (!appModeManager.shouldSaveProgress()) {
            return
        }
        
        val scrollPos = lastScrollPos
        viewModelScope.launch {
            // Update novel's last read chapter and scroll position in DB
            novelRepository.updateReadingProgress(novel.id, chapter.chapterNumber)
            novelRepository.updateScrollPosition(chapter.id, scrollPos)

            // Mark as read if user read most of the chapter (>90%)
            if (lastProgressPercent >= 90 && !readMarked) {
                readMarked = true
                novelRepository.setChapterReadStatus(chapter.id, true)
                
                // Handle reading progress tracking for downloads/deletions
                readingProgressManager.handleChapterRead(novel.id, chapter.id, chapter.chapterNumber)
            }
            
            // Save detailed reading history - respect incognito mode
            if (appModeManager.shouldTrackHistory()) {
                val readingTime = System.currentTimeMillis() - readingStartTime
                val history = ReadingHistory(
                    novelId = novel.id,
                    chapterId = chapter.id,
                    chapterNumber = chapter.chapterNumber,
                    scrollPosition = scrollPos,
                    totalProgress = calculateTotalProgress().toFloat(),
                    readingTime = readingTime,
                    timestamp = System.currentTimeMillis()
                )
                
                novelRepository.insertReadingHistory(history)
            }
        }
    }

    private fun recordReadingSession(chapter: Chapter) {
        readingStartTime = System.currentTimeMillis()
        readMarked = chapter.isRead
    }

    private fun updateNavigationState() {
        val hasNext = currentChapterIndex < availableChapters.size - 1
        val hasPrevious = currentChapterIndex > 0
        
        val currentChapter = _currentChapter.value
        val state = NavigationState(
            hasPrevious = hasPrevious,
            hasNext = hasNext,
            currentChapterNumber = currentChapter?.chapterNumber ?: 0,
            totalChapters = if (appModeManager.isNetworkAllowed()) allChapters.size else availableChapters.size,
            progressText = currentChapter?.let { 
                if (appModeManager.isNetworkAllowed()) {
                    "Chapter ${it.chapterNumber} • ${lastProgressPercent}%"
                } else {
                    "Chapter ${it.chapterNumber} • ${lastProgressPercent}% (Downloaded: ${currentChapterIndex + 1}/${availableChapters.size})"
                }
            } ?: ""
        )
        _navigationState.value = state
    }

    private fun calculateTotalProgress(): Double {
        val chaptersToConsider = if (appModeManager.isNetworkAllowed()) allChapters else availableChapters
        if (chaptersToConsider.isEmpty()) return 0.0
        val readChapters = chaptersToConsider.count { it.isRead }
        return (readChapters.toDouble() / chaptersToConsider.size) * 100.0
    }

    fun setFontZoom(zoom: Int) {
        _fontZoom.value = zoom
        prefs.edit().putInt("font_zoom", zoom).apply()
    }

    fun increaseFontSize() {
        val current = _fontZoom.value
        val new = (current + 10).coerceAtMost(200)
        setFontZoom(new)
    }

    fun decreaseFontSize() {
        val current = _fontZoom.value
        val new = (current - 10).coerceAtLeast(50)
        setFontZoom(new)
    }

    fun onPageSelected(position: Int) {
        if (position >= 0 && position < availableChapters.size) {
            currentChapterIndex = position
            val chapter = availableChapters[position]

            // If the chapter content is missing (not downloaded) load it when online
            viewModelScope.launch {
                if (chapter.content.isEmpty()) {
                    if (appModeManager.isNetworkAllowed()) {
                        loadChapterContent(chapter)
                    } else {
                        _error.value = "Chapter not downloaded. Cannot load in offline mode."
                    }
                } else {
                    _currentChapter.value = chapter
                }
                updateNavigationState()

                if (_isTTSEnabled.value) {
                    startTTS()
                }
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    // New features for enhanced reader UI
    
    // Translation toggle
    private val _isTranslationEnabled = MutableStateFlow(prefs.getBoolean("translation_enabled", false))
    val isTranslationEnabled: StateFlow<Boolean> = _isTranslationEnabled.asStateFlow()
    
    fun toggleTranslation() {
        val newValue = !_isTranslationEnabled.value
        _isTranslationEnabled.value = newValue
        prefs.edit().putBoolean("translation_enabled", newValue).apply()
    }
    
    // TTS toggle
    private val _isTTSEnabled = MutableStateFlow(prefs.getBoolean("tts_enabled", false))
    val isTTSEnabled: StateFlow<Boolean> = _isTTSEnabled.asStateFlow()
    
    // Paragraph spacing
    private val _paragraphSpacing = MutableStateFlow(prefs.getInt("paragraph_spacing", 100))
    val paragraphSpacing: StateFlow<Int> = _paragraphSpacing.asStateFlow()
    
    fun increaseParagraphSpacing() {
        val current = _paragraphSpacing.value
        val new = (current + 10).coerceAtMost(300)
        _paragraphSpacing.value = new
        prefs.edit().putInt("paragraph_spacing", new).apply()
    }
    
    fun decreaseParagraphSpacing() {
        val current = _paragraphSpacing.value
        val new = (current - 10).coerceAtLeast(50)
        _paragraphSpacing.value = new
        prefs.edit().putInt("paragraph_spacing", new).apply()
    }
    
    // Paragraph indent
    private val _paragraphIndent = MutableStateFlow(prefs.getInt("paragraph_indent", 0))
    val paragraphIndent: StateFlow<Int> = _paragraphIndent.asStateFlow()
    
    fun increaseParagraphIndent() {
        val current = _paragraphIndent.value
        val new = (current + 5).coerceAtMost(50)
        _paragraphIndent.value = new
        prefs.edit().putInt("paragraph_indent", new).apply()
    }
    
    fun decreaseParagraphIndent() {
        val current = _paragraphIndent.value
        val new = (current - 5).coerceAtLeast(0)
        _paragraphIndent.value = new
        prefs.edit().putInt("paragraph_indent", new).apply()
    }
    
    // TTS Speed
    private val _ttsSpeed = MutableStateFlow(prefs.getFloat("tts_speed", 1.0f))
    val ttsSpeed: StateFlow<Float> = _ttsSpeed.asStateFlow()
    
    fun setTTSSpeed(speed: Float) {
        val clampedSpeed = speed.coerceIn(0.1f, 3.0f)
        _ttsSpeed.value = clampedSpeed
        prefs.edit().putFloat("tts_speed", clampedSpeed).apply()
    }
    
    // TTS Pitch
    private val _ttsPitch = MutableStateFlow(prefs.getFloat("tts_pitch", 1.0f))
    val ttsPitch: StateFlow<Float> = _ttsPitch.asStateFlow()
    
    fun setTTSPitch(pitch: Float) {
        val clampedPitch = pitch.coerceIn(0.1f, 3.0f)
        _ttsPitch.value = clampedPitch
        prefs.edit().putFloat("tts_pitch", clampedPitch).apply()
    }
    
    // Auto Next Chapter
    private val _autoNextChapter = MutableStateFlow(prefs.getBoolean("auto_next_chapter", false))
    val autoNextChapter: StateFlow<Boolean> = _autoNextChapter.asStateFlow()
    
    fun setAutoNextChapter(enabled: Boolean) {
        _autoNextChapter.value = enabled
        prefs.edit().putBoolean("auto_next_chapter", enabled).apply()
    }

    // Highlight current sentence toggle
    private val _highlightSentence = MutableStateFlow(prefs.getBoolean("tts_highlight_sentence", false))
    val highlightSentence: StateFlow<Boolean> = _highlightSentence.asStateFlow()

    fun setHighlightSentence(enabled: Boolean) {
        _highlightSentence.value = enabled
        prefs.edit().putBoolean("tts_highlight_sentence", enabled).apply()
    }

    // Auto scroll to current sentence toggle
    private val _autoScrollSentence = MutableStateFlow(prefs.getBoolean("tts_auto_scroll", false))
    val autoScrollSentence: StateFlow<Boolean> = _autoScrollSentence.asStateFlow()

    fun setAutoScrollSentence(enabled: Boolean) {
        _autoScrollSentence.value = enabled
        prefs.edit().putBoolean("tts_auto_scroll", enabled).apply()
    }

    // Current TTS sentence index observable for UI (highlight/scroll)
    private val _ttsSentenceIndex = MutableStateFlow(-1)
    val ttsSentenceIndex: StateFlow<Int> = _ttsSentenceIndex.asStateFlow()

    // Total sentences in current chapter observable
    private val _totalSentencesInChapter = MutableStateFlow(0)
    val totalSentencesInChapter: StateFlow<Int> = _totalSentencesInChapter.asStateFlow()

    // Reset TTS progress
    fun resetTTSProgress() {
        val chapter = _currentChapter.value ?: return
        ttsManager.clearProgress(chapter.id)

        if (_isTTSEnabled.value) {
            // Restart from beginning
            stopTTS() // will also toggle flag off
            _isTTSEnabled.value = true // re-enable flag before start
            startTTS()
        }
    }

    fun handleActivityPaused() {
        if (_isTTSEnabled.value) {
            stopTTS()
        }
    }

    // ----------------------------------------------------------------------
    // Text-To-Speech orchestration
    // ----------------------------------------------------------------------

    private val ttsManager: com.example.yomu.tts.TTSManager by lazy {
        com.example.yomu.tts.TTSManager(appContext).apply {
            setRate(_ttsSpeed.value)
            setPitch(_ttsPitch.value)
        }
    }

    /**
     * Start or resume TTS playback from the saved sentence index for the current chapter.
     */
    private fun startTTS() {
        val chapter = _currentChapter.value ?: return
        if (chapter.content.isEmpty()) {
            _error.value = "Cannot start TTS – chapter content is empty"
            return
        }

        val startIdx = ttsManager.savedProgress(chapter.id)

        ttsManager.setRate(_ttsSpeed.value)
        ttsManager.setPitch(_ttsPitch.value)

        val plainText = HtmlCompat.fromHtml(chapter.content, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()

        val totalSentences = ttsManager.playChapter(
            chapterId = chapter.id,
            text = plainText,
            startSentenceIdx = startIdx,
            onSentenceIndexChanged = { idx ->
                // Persist handled internally, but we also sync scroll progress heuristically.
                // Could map idx to percent but kept optional for now.
                _ttsSentenceIndex.value = idx
            },
            onChapterCompleted = {
                // When a chapter is finished via TTS
                onTTSCompletedChapter()
            }
        )
        // Inform observers about total sentences for potential progress mapping if needed.
        _totalSentencesInChapter.value = totalSentences
    }

    private fun pauseTTS() {
        ttsManager.pause()
    }

    private fun stopTTS() {
        ttsManager.stop()
        _isTTSEnabled.value = false
        prefs.edit().putBoolean("tts_enabled", false).apply()
    }

    private fun onTTSCompletedChapter() {
        val chapter = _currentChapter.value ?: return

        // Mark as read & save progress like reaching >= 95%
        viewModelScope.launch {
            // Mark chapter as read (respect incognito mode handled in repo)
            novelRepository.setChapterReadStatus(chapter.id, true)
        }

        // Clear saved TTS progress so replay starts from beginning next time
        ttsManager.clearProgress(chapter.id)

        // Auto-advance logic
        if (_autoNextChapter.value && currentChapterIndex < availableChapters.size - 1) {
            navigateNextChapter()

            // Wait until the _currentChapter StateFlow emits a new chapter before restarting TTS
            viewModelScope.launch {
                currentChapter.collect { newChapter ->
                    if (newChapter != null && newChapter.id != chapter.id) {
                        startTTS()
                        this.cancel()
                    }
                }
            }
        } else {
            // Disable TTS toggle in UI when finished
            _isTTSEnabled.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
    }

    // Update TTSManager when user changes speed or pitch in real-time
    init {
        viewModelScope.launch {
            _ttsSpeed.collect { ttsManager.setRate(it) }
        }
        viewModelScope.launch {
            _ttsPitch.collect { ttsManager.setPitch(it) }
        }
    }

    // Modify toggleTTS to actually start/stop TTS
    fun toggleTTS() {
        val newValue = !_isTTSEnabled.value
        _isTTSEnabled.value = newValue
        prefs.edit().putBoolean("tts_enabled", newValue).apply()

        if (newValue) {
            startTTS()
        } else {
            stopTTS()
        }
    }
} 