package com.example.yomu.ui.novel

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.yomu.R
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.databinding.ActivityNovelDetailBinding
import com.example.yomu.ui.novel.adapter.ChapterListAdapter
import com.example.yomu.ui.reader.ReaderActivity
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.example.yomu.di.ServiceLocator
import kotlinx.coroutines.launch

class NovelDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNovelDetailBinding
    private lateinit var chapterAdapter: ChapterListAdapter
    
    private val viewModel: NovelDetailViewModel by viewModels { 
        NovelDetailViewModel.Factory(ServiceLocator.provideNovelRepository(this))
    }

    companion object {
        const val EXTRA_NOVEL_ID = "extra_novel_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNovelDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupClickListeners()
        observeViewModel()
        
        // Load novel details
        val novelId = intent.getStringExtra(EXTRA_NOVEL_ID)
        if (novelId != null) {
            viewModel.loadNovelDetails(novelId)
        } else {
            finish()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        
        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupRecyclerView() {
        chapterAdapter = ChapterListAdapter(
            onChapterClick = { chapter ->
                startReading(chapter)
            },
            onChapterDownloadClick = { chapter ->
                viewModel.downloadChapter(chapter)
            }
        )
        
        binding.chaptersRecyclerView.adapter = chapterAdapter
        binding.chaptersRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun setupClickListeners() {
        binding.addToLibraryButton.setOnClickListener {
            viewModel.toggleBookmark()
        }
        
        binding.startReadingButton.setOnClickListener {
            startReadingFirstChapter()
        }
        
        binding.downloadButton.setOnClickListener {
            viewModel.downloadNextChapters()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.novel.collect { novel ->
                        novel?.let { updateUI(it) }
                    }
                }
                
                launch {
                    viewModel.chapters.collect { chapters ->
                        chapterAdapter.submitList(chapters)
                        binding.chapterCount.text = resources.getQuantityString(R.plurals.chapters_count, chapters.size, chapters.size)
                    }
                }
                
                launch {
                    viewModel.isBookmarked.collect { isBookmarked ->
                        binding.addToLibraryButton.setIconResource(
                            if (isBookmarked) R.drawable.ic_favorite_24 
                            else R.drawable.ic_favorite_border_24
                        )
                        binding.addToLibraryButton.text = getString(
                            if (isBookmarked) R.string.novel_remove_from_library
                            else R.string.novel_add_to_library
                        )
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

    private fun updateUI(novel: Novel) {
        binding.apply {
            novelTitle.text = novel.title
            novelAuthor.text = novel.author
            novelDescription.text = novel.description
            novelStatus.text = novel.status
            
            // Load cover image
            Glide.with(this@NovelDetailActivity)
                .load(novel.coverUrl)
                .placeholder(R.drawable.placeholder_novel_cover)
                .error(R.drawable.placeholder_novel_cover)
                .into(novelCover)
                
            // Update genres
            genresChipGroup.removeAllViews()
            novel.genres.forEach { genre ->
                val chip = Chip(this@NovelDetailActivity)
                chip.text = genre
                chip.isClickable = false
                genresChipGroup.addView(chip)
            }
        }
        
        supportActionBar?.title = novel.title
    }

    private fun startReading(chapter: Chapter) {
        val intent = Intent(this, ReaderActivity::class.java).apply {
            putExtra(ReaderActivity.EXTRA_NOVEL_ID, viewModel.novel.value?.id)
            putExtra(ReaderActivity.EXTRA_CHAPTER_ID, chapter.id)
        }
        startActivity(intent)
    }

    private fun startReadingFirstChapter() {
        val chapters = viewModel.chapters.value
        if (chapters.isNotEmpty()) {
            startReading(chapters.first())
        }
    }

    private fun showError(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.novel_detail_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_share -> {
                shareNovel()
                true
            }
            R.id.action_web_view -> {
                openInBrowser()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun shareNovel() {
        val novel = viewModel.novel.value ?: return
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${novel.title} by ${novel.author}\n${novel.url}")
        }
        startActivity(Intent.createChooser(shareIntent, "Share Novel"))
    }

    private fun openInBrowser() {
        val novel = viewModel.novel.value ?: return
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(novel.url))
        startActivity(browserIntent)
    }
} 