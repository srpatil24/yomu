package com.example.yomu.ui.reader

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.yomu.R
import com.example.yomu.data.entities.Chapter
import com.example.yomu.databinding.ActivityReaderBinding
import com.google.android.material.snackbar.Snackbar
import com.example.yomu.di.ServiceLocator
import kotlinx.coroutines.launch

class ReaderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReaderBinding
    
    private val viewModel: ReaderViewModel by viewModels { 
        ReaderViewModel.Factory(ServiceLocator.provideNovelRepository(this))
    }

    companion object {
        const val EXTRA_NOVEL_ID = "extra_novel_id"
        const val EXTRA_CHAPTER_ID = "extra_chapter_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupClickListeners()
        observeViewModel()
        
        // Load chapter
        val novelId = intent.getStringExtra(EXTRA_NOVEL_ID)
        val chapterId = intent.getStringExtra(EXTRA_CHAPTER_ID)
        
        if (novelId != null && chapterId != null) {
            viewModel.loadChapter(novelId, chapterId)
        } else {
            finish()
        }
    }

    private fun setupUI() {
        // Hide system UI for immersive reading
        supportActionBar?.hide()
        
        // Setup scroll listener for progress tracking
        binding.contentScrollView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            val contentHeight = binding.chapterContent.height
            val scrollViewHeight = binding.contentScrollView.height
            
            if (contentHeight > scrollViewHeight) {
                val progress = (scrollY.toDouble() / (contentHeight - scrollViewHeight)) * 100
                viewModel.updateScrollPosition(scrollY, progress.toInt())
            }
        }
    }

    private fun setupClickListeners() {
        binding.previousChapterButton.setOnClickListener {
            viewModel.navigatePreviousChapter()
        }
        
        binding.nextChapterButton.setOnClickListener {
            viewModel.navigateNextChapter()
        }
        
        // Toggle controls on content tap
        binding.chapterContent.setOnClickListener {
            toggleReaderControls()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.currentChapter.collect { chapter ->
                        chapter?.let { updateContent(it) }
                    }
                }
                
                launch {
                    viewModel.navigationState.collect { state ->
                        binding.previousChapterButton.isEnabled = state.hasPrevious
                        binding.nextChapterButton.isEnabled = state.hasNext
                        binding.chapterProgress.text = state.progressText
                    }
                }
                
                launch {
                    viewModel.isLoading.collect { isLoading ->
                        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
                    }
                }
                
                launch {
                    viewModel.error.collect { error ->
                        error?.let {
                            showError(it)
                            viewModel.clearError()
                        }
                    }
                }
            }
        }
    }

    private fun updateContent(chapter: Chapter) {
        binding.apply {
            chapterTitle.text = chapter.title
            chapterContent.text = chapter.content.ifEmpty { "Loading content..." }
            
            // Restore scroll position if available
            chapter.scrollPosition?.let { scrollPos ->
                binding.contentScrollView.post {
                    binding.contentScrollView.scrollTo(0, scrollPos)
                }
            }
        }
    }

    private fun toggleReaderControls() {
        val isVisible = binding.previousChapterButton.visibility == View.VISIBLE
        
        val visibility = if (isVisible) View.GONE else View.VISIBLE
        binding.previousChapterButton.visibility = visibility
        binding.nextChapterButton.visibility = visibility
        binding.chapterProgress.visibility = visibility
        
        // Auto-hide after 3 seconds
        if (!isVisible) {
            binding.root.postDelayed({
                binding.previousChapterButton.visibility = View.GONE
                binding.nextChapterButton.visibility = View.GONE
                binding.chapterProgress.visibility = View.GONE
            }, 3000)
        }
    }

    private fun showError(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onPause() {
        super.onPause()
        // Save reading progress when leaving the activity
        viewModel.saveReadingProgress()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.reader_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                // TODO: Open reading settings
                true
            }
            R.id.action_share -> {
                shareChapter()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun shareChapter() {
        val chapter = viewModel.currentChapter.value ?: return
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${chapter.title}\n\n${chapter.content}")
        }
        startActivity(Intent.createChooser(shareIntent, "Share Chapter"))
    }
} 