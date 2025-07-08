package com.example.yomu.ui.novel

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.TextUtils
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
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
import com.example.yomu.ui.novel.sheet.ChapterOptionsBottomSheet
import com.google.android.material.snackbar.Snackbar
import com.example.yomu.util.getParcelableExtraCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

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

        binding.swipeRefresh.setOnRefreshListener { viewModel.refreshNovelDetails() }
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
            onDownloadToggle = { chapter ->
                viewModel.toggleChapterDownload(chapter)
            },
            downloadsEnabled = viewModel.isBookmarked.value
        )
        binding.chaptersRecyclerView.adapter = chapterAdapter
        binding.chaptersRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun setupClickListeners() {
        binding.bookmarkButton.setOnClickListener {
            viewModel.toggleBookmark()
        }

        binding.readFab.setOnClickListener {
            val novel = viewModel.novel.value ?: return@setOnClickListener
            lifecycleScope.launch {
                val lastChapterId = viewModel.getLastReadChapterId()
                val targetChapterId = lastChapterId ?: viewModel.chapters.value.firstOrNull()?.id
                if (targetChapterId != null) {
                    val intent = Intent(this@NovelDetailActivity, ReaderActivity::class.java).apply {
                        putExtra(ReaderActivity.EXTRA_NOVEL_ID, novel.id)
                        putExtra(ReaderActivity.EXTRA_CHAPTER_ID, targetChapterId)
                    }
                    startActivity(intent)
                } else {
                    Snackbar.make(binding.root, R.string.label_no_results, Snackbar.LENGTH_SHORT).show()
                }
            }
        }

        binding.filterButton.setOnClickListener {
            ChapterOptionsBottomSheet(viewModel).show(supportFragmentManager, "chapterOptions")
        }

        // Handle description expand/collapse
        binding.novelDescription.setOnClickListener {
            if (binding.novelDescription.maxLines == 3) {
                binding.novelDescription.maxLines = Integer.MAX_VALUE
                binding.novelDescription.ellipsize = null
            } else {
                binding.novelDescription.maxLines = 3
                binding.novelDescription.ellipsize = TextUtils.TruncateAt.END
            }
        }

        // Shrink / extend FAB based on scroll (AppBar offset)
        binding.appbar.addOnOffsetChangedListener { appBarLayout, verticalOffset ->
            if (kotlin.math.abs(verticalOffset) >= appBarLayout.totalScrollRange) {
                // Collapsed
                binding.readFab.shrink()
            } else {
                binding.readFab.extend()
            }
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
                        binding.chapterCountText.text = "${chapters.size} Chapters"
                    }
                }
                launch {
                    viewModel.isBookmarked.collect { isBookmarked ->
                        updateBookmarkButton(isBookmarked)
                        chapterAdapter.downloadsEnabled = isBookmarked
                        chapterAdapter.notifyDataSetChanged()
                    }
                }
                launch {
                    viewModel.isLoading.collect { isLoading ->
                        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
                        binding.bookmarkButton.isEnabled = !isLoading
                    }
                }
                launch {
                    viewModel.isRefreshing.collect { refreshing ->
                        binding.swipeRefresh.isRefreshing = refreshing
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
                launch {
                    viewModel.queuedChapterIds.collect { queued ->
                        chapterAdapter.queuedChapterIds = queued
                        chapterAdapter.notifyDataSetChanged()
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

    private fun updateBookmarkButton(isBookmarked: Boolean) {
        binding.bookmarkButton.apply {
            if (isBookmarked) {
                text = getString(R.string.remove_from_library)
                icon = ContextCompat.getDrawable(context, R.drawable.ic_bookmark)
            } else {
                text = getString(R.string.add_to_library)
                icon = ContextCompat.getDrawable(context, R.drawable.ic_bookmark_border)
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_novel_detail, menu)
        // Disable actions for non-bookmarked novels
        if (viewModel.isBookmarked.value.not()) {
            menu.findItem(R.id.action_download_all).isEnabled = false
            menu.findItem(R.id.action_delete_all).isEnabled = false
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_download_all -> {
                lifecycleScope.launch { viewModel.enqueueDownloadAll() }
                true
            }
            R.id.action_delete_all -> {
                lifecycleScope.launch { viewModel.deleteAllDownloads() }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {
        const val EXTRA_NOVEL = "extra_novel"
    }
} 