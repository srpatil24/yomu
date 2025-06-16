package com.example.yomu.ui.novel

import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import com.google.android.material.snackbar.Snackbar
import com.example.yomu.util.getParcelableExtraCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NovelDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNovelDetailBinding
    private val viewModel: NovelDetailViewModel by viewModels()
    private lateinit var chapterAdapter: ChapterListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNovelDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val novel = intent.getParcelableExtraCompat<Novel>(EXTRA_NOVEL)
            ?: throw IllegalArgumentException("Novel not found in intent extras")

        viewModel.setInitialNovel(novel)

        setupToolbar()
        setupRecyclerView()
        setupClickListeners()
        observeViewModel()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
    }

    private fun setupRecyclerView() {
        chapterAdapter = ChapterListAdapter(
            onChapterClick = { chapter ->
                val novel = viewModel.novel.value ?: return@ChapterListAdapter
                val intent = Intent(this, ReaderActivity::class.java).apply {
                    putExtra(ReaderActivity.EXTRA_NOVEL_ID, novel.id)
                    putExtra(ReaderActivity.EXTRA_CHAPTER_ID, chapter.id)
                }
                startActivity(intent)
            },
            onChapterDownloadClick = { chapter ->
                // TODO: Implement chapter download
            }
        )
        binding.chaptersRecyclerView.adapter = chapterAdapter
        binding.chaptersRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun setupClickListeners() {
        binding.bookmarkButton.setOnClickListener {
            viewModel.toggleBookmark()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.novel.collect { novel ->
                        novel?.let { updateUi(it) }
                    }
                }
                launch {
                    viewModel.chapters.collect { chapters ->
                        chapterAdapter.submitList(chapters)
                    }
                }
                launch {
                    viewModel.isBookmarked.collect { isBookmarked ->
                        binding.bookmarkButton.text = if (isBookmarked) {
                            getString(R.string.novel_remove_from_library)
                        } else {
                            getString(R.string.novel_add_to_library)
                        }
                    }
                }
                launch {
                    viewModel.isLoading.collect { isLoading ->
                        // TODO: Add a progress bar to the layout
                    }
                }
                launch {
                    viewModel.error.collect { error ->
                        error?.let {
                            Snackbar.make(binding.root, it, Snackbar.LENGTH_LONG).show()
                            viewModel.clearError()
                        }
                    }
                }
            }
        }
    }

    private fun updateUi(novel: Novel) {
        binding.collapsingToolbar.title = novel.title
        binding.novelAuthor.text = novel.author
        binding.novelDescription.text = novel.description

        // Only load image if URL is not empty
        if (novel.coverUrl.isNotEmpty()) {
            Glide.with(this)
                .load(novel.coverUrl)
                .placeholder(R.drawable.placeholder_novel_cover)
                .error(R.drawable.placeholder_novel_cover)
                .into(binding.novelCover)
        } else {
            // If no cover URL, just show placeholder
            binding.novelCover.setImageResource(R.drawable.placeholder_novel_cover)
        }
    }

    companion object {
        const val EXTRA_NOVEL = "extra_novel"
    }
} 