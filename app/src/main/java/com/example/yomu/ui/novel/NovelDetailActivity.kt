package com.example.yomu.ui.novel

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.yomu.R
import com.example.yomu.data.entities.Novel
import com.example.yomu.databinding.ActivityNovelDetailBinding
import com.example.yomu.ui.novel.adapter.ChapterListAdapter
import com.example.yomu.ui.reader.ReaderActivity
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NovelDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNovelDetailBinding
    private val viewModel: NovelDetailViewModel by viewModels<NovelDetailViewModel>()
    private lateinit var chapterAdapter: ChapterListAdapter

    companion object {
        private const val EXTRA_NOVEL = "extra_novel"

        fun start(context: Context, novel: Novel) {
            val intent = Intent(context, NovelDetailActivity::class.java).apply {
                putExtra(EXTRA_NOVEL, novel)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNovelDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val novel = intent.getParcelableExtra<Novel>(EXTRA_NOVEL)
        if (novel == null) {
            finish()
            return
        }

        viewModel.setNovel(novel)
        setupUI()
        setupRecyclerView()
        observeData()
    }

    private fun setupUI() {
        binding.apply {
            addToLibraryButton.setOnClickListener {
                viewModel.toggleLibraryStatus()
            }

            startReadingButton.setOnClickListener {
                viewModel.startReading()
            }

            downloadButton.setOnClickListener {
                viewModel.downloadChapters()
            }
        }
    }

    private fun setupRecyclerView() {
        chapterAdapter = ChapterListAdapter(
            onChapterClick = { chapter ->
                ReaderActivity.start(this, chapter.novelId, chapter.chapterNumber)
            },
            onChapterDownloadClick = { chapter ->
                viewModel.downloadChapter(chapter)
            }
        )

        binding.chaptersRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@NovelDetailActivity)
            adapter = chapterAdapter
            setHasFixedSize(true)
        }
    }

    private fun observeData() {
        lifecycleScope.launch {
            viewModel.novel.collect { novel ->
                novel?.let { updateNovelInfo(it) }
            }
        }

        lifecycleScope.launch {
            viewModel.chapters.collect { chapters ->
                chapterAdapter.submitList(chapters)
                binding.chapterCount.text = getString(R.string.novel_chapters_count, chapters.size)
            }
        }

        lifecycleScope.launch {
            viewModel.isInLibrary.collect { isInLibrary ->
                updateLibraryButton(isInLibrary)
            }
        }

        lifecycleScope.launch {
            viewModel.isLoading.collect { isLoading ->
                binding.progressBar.visibility = if (isLoading) {
                    android.view.View.VISIBLE
                } else {
                    android.view.View.GONE
                }
            }
        }

        lifecycleScope.launch {
            viewModel.snackbarMessage.collect { message ->
                if (message.isNotEmpty()) {
                    Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateNovelInfo(novel: Novel) {
        binding.apply {
            // Load cover image
            Glide.with(this@NovelDetailActivity)
                .load(novel.coverUrl)
                .placeholder(R.drawable.placeholder_novel_cover)
                .error(R.drawable.placeholder_novel_cover)
                .transition(DrawableTransitionOptions.withCrossFade())
                .into(novelCover)

            // Set text content
            novelTitle.text = novel.title
            novelAuthor.text = getString(R.string.novel_author_by, novel.author)
            novelDescription.text = novel.description.ifEmpty { "No description available" }
            
            if (novel.status.isNotEmpty()) {
                novelStatus.text = getString(R.string.novel_status, novel.status)
                novelStatus.visibility = android.view.View.VISIBLE
            } else {
                novelStatus.visibility = android.view.View.GONE
            }

            // Show genres
            if (novel.genres.isNotEmpty()) {
                genresChipGroup.removeAllViews()
                novel.genres.forEach { genre ->
                    val chip = com.google.android.material.chip.Chip(this@NovelDetailActivity)
                    chip.text = genre
                    chip.isClickable = false
                    genresChipGroup.addView(chip)
                }
                genresChipGroup.visibility = android.view.View.VISIBLE
            } else {
                genresChipGroup.visibility = android.view.View.GONE
            }

            // Update reading progress
            if (novel.totalChapters > 0 && novel.lastChapterRead > 0) {
                val progress = (novel.lastChapterRead.toFloat() / novel.totalChapters.toFloat() * 100).toInt()
                readingProgressBar.progress = progress
                readingProgressText.text = getString(
                    R.string.chapter_progress_format,
                    novel.lastChapterRead,
                    novel.totalChapters
                )
                readingProgressContainer.visibility = android.view.View.VISIBLE
                
                startReadingButton.text = getString(R.string.novel_continue_reading)
            } else {
                readingProgressContainer.visibility = android.view.View.GONE
                startReadingButton.text = getString(R.string.novel_start_reading)
            }
        }

        title = novel.title
    }

    private fun updateLibraryButton(isInLibrary: Boolean) {
        binding.addToLibraryButton.apply {
            if (isInLibrary) {
                text = getString(R.string.novel_remove_from_library)
                setIconResource(R.drawable.ic_favorite_24)
            } else {
                text = getString(R.string.novel_add_to_library)
                setIconResource(R.drawable.ic_favorite_border_24)
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.novel_detail_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            R.id.action_share -> {
                viewModel.shareNovel()
                true
            }
            R.id.action_web_view -> {
                viewModel.openInWebView()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
} 