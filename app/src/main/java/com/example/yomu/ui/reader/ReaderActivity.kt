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
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import androidx.viewpager2.widget.ViewPager2
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

@AndroidEntryPoint
class ReaderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReaderBinding
    private lateinit var pagerAdapter: ChapterPagerAdapter
    private var chapters: List<Chapter> = emptyList()
    private var initialChapterIndex: Int = 0

    private val viewModel: ReaderViewModel by viewModels()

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
    }

    private fun setupUI() {
        // Hide system UI for immersive reading
        supportActionBar?.hide()
        
        // Setup ViewPager2
        pagerAdapter = ChapterPagerAdapter(this)
        binding.chapterViewPager.adapter = pagerAdapter
        binding.chapterViewPager.offscreenPageLimit = 1
        binding.chapterViewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                viewModel.onPageSelected(position)
            }
        })
    }

    private fun setupClickListeners() {
        binding.previousChapterButton.setOnClickListener {
            val prev = binding.chapterViewPager.currentItem - 1
            if (prev >= 0) binding.chapterViewPager.currentItem = prev
        }
        
        binding.nextChapterButton.setOnClickListener {
            val next = binding.chapterViewPager.currentItem + 1
            if (next < chapters.size) binding.chapterViewPager.currentItem = next
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.chapterList.collect { chapterList ->
                        chapters = chapterList
                        pagerAdapter.setChapters(chapters)
                        // Set initial page if needed
                        if (chapters.isNotEmpty()) {
                            val idx = viewModel.getCurrentChapterIndex()
                            binding.chapterViewPager.setCurrentItem(idx, false)
                        }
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
        val idx = binding.chapterViewPager.currentItem
        val chapter = chapters.getOrNull(idx) ?: return
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${chapter.title}\n\n${chapter.content}")
        }
        startActivity(Intent.createChooser(shareIntent, "Share Chapter"))
    }

    inner class ChapterPagerAdapter(fa: FragmentActivity) : FragmentStateAdapter(fa) {
        private var chapters: List<Chapter> = emptyList()
        override fun getItemCount(): Int = chapters.size
        override fun createFragment(position: Int): Fragment =
            ReaderPagerFragment.newInstance(chapters[position])
        fun setChapters(newChapters: List<Chapter>) {
            chapters = newChapters
            notifyDataSetChanged()
        }
    }
} 