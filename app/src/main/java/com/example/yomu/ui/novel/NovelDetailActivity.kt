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
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.yomu.R
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.databinding.ActivityNovelDetailBinding
import com.example.yomu.ui.novel.adapter.ChapterListAdapter
import com.example.yomu.ui.reader.ReaderActivity
import com.example.yomu.ui.novel.sheet.ChapterOptionsBottomSheet
import com.google.android.material.snackbar.Snackbar
import com.example.yomu.util.getParcelableExtraCompat
import com.example.yomu.util.AppModeManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import javax.inject.Inject

@AndroidEntryPoint
class NovelDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNovelDetailBinding
    private val viewModel: NovelDetailViewModel by viewModels()
    private lateinit var chapterAdapter: ChapterListAdapter

    @Inject
    lateinit var appModeManager: AppModeManager

    private var isSelectionMode = false
    private var selectedCount = 0
    private var autoStartPending = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNovelDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val novel = intent.getParcelableExtraCompat<Novel>(EXTRA_NOVEL)
            ?: throw IllegalArgumentException("Novel not found in intent extras")

        // Defer heavy operations to reduce initial lag
        lifecycleScope.launch {
            // Set novel data immediately for basic UI
            viewModel.setInitialNovel(novel)
            
            // Setup UI components in order of priority
            setupToolbar()
            setupClickListeners()
            
            // Defer RecyclerView setup to reduce initial lag
            kotlinx.coroutines.delay(50)
            setupRecyclerView()
            
            // Start observing after UI is ready
            observeViewModel()
        }

        binding.swipeRefresh.setOnRefreshListener { viewModel.refreshNovelDetails() }
        
        // Store flag and defer auto-start until chapters list is ready
        autoStartPending = intent.getBooleanExtra("auto_start_reading", false)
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
                
                // Check if in offline mode and chapter is not downloaded
                if (!appModeManager.isNetworkAllowed() && !chapter.isDownloaded) {
                    Snackbar.make(binding.root, "Chapter not downloaded. Cannot open in offline mode.", Snackbar.LENGTH_LONG).show()
                    return@ChapterListAdapter
                }
                
                val intent = Intent(this, ReaderActivity::class.java).apply {
                    putExtra(ReaderActivity.EXTRA_NOVEL_ID, novel.id)
                    putExtra(ReaderActivity.EXTRA_CHAPTER_ID, chapter.id)
                }
                startActivity(intent)
            },
            onDownloadToggle = { chapter ->
                viewModel.toggleChapterDownload(chapter)
            },
            onSelectionChanged = { count ->
                handleSelectionChanged(count)
            },
            downloadsEnabled = viewModel.isBookmarked.value
        )
        binding.chaptersRecyclerView.adapter = chapterAdapter
        
        // Memory optimizations for large chapter lists
        val layoutManager = LinearLayoutManager(this)
        binding.chaptersRecyclerView.layoutManager = layoutManager
        
        // Set cache sizes to prevent memory issues with large lists
        binding.chaptersRecyclerView.setItemViewCacheSize(20) // Reduce from default 30
        binding.chaptersRecyclerView.recycledViewPool.setMaxRecycledViews(0, 40) // Limit recycled views
        
        // Disable nested scrolling for better memory performance
        binding.chaptersRecyclerView.isNestedScrollingEnabled = false
        
        // Set drawing cache enabled false to save memory
        binding.chaptersRecyclerView.setDrawingCacheEnabled(false)
    }

    private fun setupClickListeners() {
        binding.bookmarkButton.setOnClickListener {
            viewModel.toggleBookmark()
        }

        binding.readFab.setOnClickListener {
            val novel = viewModel.novel.value ?: return@setOnClickListener
            lifecycleScope.launch {
                val chapters = viewModel.chapters.value
                if (chapters.isEmpty()) {
                    Snackbar.make(binding.root, R.string.label_no_results, Snackbar.LENGTH_SHORT).show()
                    return@launch
                }

                val lastSessionChapterId = viewModel.getLastReadChapterId()
                var targetChapterId: String? = null

                if (lastSessionChapterId != null) {
                    val lastChapter = chapters.firstOrNull { it.id == lastSessionChapterId }
                    if (lastChapter != null && lastChapter.isRead) {
                        // Last chapter read is already marked as read → navigate to first unread
                        targetChapterId = chapters.firstOrNull { !it.isRead }?.id
                        if (targetChapterId == null) {
                            // All chapters are read, continue where we left off (last session)
                            targetChapterId = lastSessionChapterId
                        }
                    } else {
                        // Not fully read yet → continue
                        targetChapterId = lastSessionChapterId
                    }
                } else {
                    // No reading history
                    targetChapterId = chapters.firstOrNull { !it.isRead }?.id ?: chapters.first().id
                }

                targetChapterId?.let { chapterId ->
                    val targetChapter = chapters.firstOrNull { it.id == chapterId }
                    
                    // Check if in offline mode and chapter is not downloaded
                    if (!appModeManager.isNetworkAllowed() && targetChapter?.isDownloaded != true) {
                        Snackbar.make(binding.root, "Target chapter not downloaded. Cannot open in offline mode.", Snackbar.LENGTH_LONG).show()
                        return@launch
                    }
                    
                    val intent = Intent(this@NovelDetailActivity, ReaderActivity::class.java).apply {
                        putExtra(ReaderActivity.EXTRA_NOVEL_ID, novel.id)
                        putExtra(ReaderActivity.EXTRA_CHAPTER_ID, chapterId)
                    }
                    startActivity(intent)
                } ?: run {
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
                        // Memory optimization: Handle large chapter lists more efficiently
                        if (chapters.size > 1000) {
                            // For very large lists, suggest GC before submitting
                            System.gc()
                            
                            // Submit in smaller chunks to prevent memory spikes
                            lifecycleScope.launch {
                                // Show first 500 chapters immediately for better UX
                                val initialChapters = chapters.take(500)
                                chapterAdapter.submitList(initialChapters)
                                binding.chapterCountText.text = "${chapters.size} Chapters (Showing first ${initialChapters.size})"
                                
                                // Load the rest after a short delay
                                kotlinx.coroutines.delay(500)
                                chapterAdapter.submitList(chapters)
                                binding.chapterCountText.text = "${chapters.size} Chapters"
                            }
                        } else {
                            // Normal loading for smaller lists
                            chapterAdapter.submitList(chapters)
                            binding.chapterCountText.text = "${chapters.size} Chapters"
                        }

                        if (autoStartPending && chapters.isNotEmpty()) {
                            autoStartPending = false
                            binding.readFab.performClick()
                        }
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

        // Bottom bar actions
        binding.selectionBottomBar.apply {
            actionDownload.setOnClickListener {
                val ids = chapterAdapter.getSelectedChapterIds()
                viewModel.enqueueDownloadSelected(ids)
                exitSelectionMode()
            }
            actionMarkRead.setOnClickListener {
                val ids = chapterAdapter.getSelectedChapterIds()
                viewModel.setChaptersReadStatus(ids, true)
                exitSelectionMode()
            }
            actionMarkUnread.setOnClickListener {
                val ids = chapterAdapter.getSelectedChapterIds()
                viewModel.setChaptersReadStatus(ids, false)
                exitSelectionMode()
            }
        }
    }

    private fun handleSelectionChanged(count: Int) {
        selectedCount = count
        if (count == 0) {
            if (isSelectionMode) exitSelectionMode()
        } else {
            if (!isSelectionMode) enterSelectionMode()
            // update toolbar title with current selection count
            binding.toolbar.title = "$count selected"
        }
    }

    private fun enterSelectionMode() {
        isSelectionMode = true
        // Replace menu
        invalidateOptionsMenu()
        // Show bottom bar
        binding.selectionBottomBar.root.visibility = View.VISIBLE
        // Disable large expanded title to avoid showing the selected-count when AppBar is expanded
        binding.collapsingToolbar.isTitleEnabled = false
        // Set small toolbar title immediately
        binding.toolbar.title = "$selectedCount selected"
        // Hide floating Read FAB
        binding.readFab.visibility = View.GONE
        // Change navigation icon to close
        binding.toolbar.setNavigationIcon(android.R.drawable.ic_menu_close_clear_cancel)
        binding.toolbar.setNavigationOnClickListener { exitSelectionMode() }
        // Disable AppBar collapsing to focus on selection maybe
    }

    private fun exitSelectionMode() {
        isSelectionMode = false
        chapterAdapter.clearSelection()
        // Restore original title behaviour
        binding.collapsingToolbar.isTitleEnabled = true
        binding.toolbar.title = ""
        binding.collapsingToolbar.title = viewModel.novel.value?.title ?: ""
        // Hide bottom bar
        binding.selectionBottomBar.root.visibility = View.GONE
        // Restore FAB
        binding.readFab.visibility = View.VISIBLE
        // Restore default back arrow icon
        binding.toolbar.navigationIcon = null
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        invalidateOptionsMenu()
    }

    private fun updateUi(novel: Novel) {
        if (!isSelectionMode) {
            binding.collapsingToolbar.title = novel.title
        }
        binding.novelAuthor.text = novel.author
        binding.novelDescription.text = novel.description

        // Only load image if URL is not empty
        if (novel.coverUrl.isNotEmpty()) {
            Glide.with(this)
                .load(novel.coverUrl)
                .placeholder(R.drawable.placeholder_novel_cover)
                .error(R.drawable.placeholder_novel_cover)
                .timeout(10000) // 10 second timeout to prevent hanging
                .fitCenter() // Optimize image scaling
                .diskCacheStrategy(DiskCacheStrategy.ALL) // Cache both original and resized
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
        if (isSelectionMode) {
            menuInflater.inflate(R.menu.menu_chapter_selection, menu)
        } else {
            menuInflater.inflate(R.menu.menu_novel_detail, menu)
            // Disable actions for non-bookmarked novels
            if (viewModel.isBookmarked.value.not()) {
                menu.findItem(R.id.action_download_all)?.isEnabled = false
                menu.findItem(R.id.action_delete_all)?.isEnabled = false
            }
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
            R.id.action_select_all -> {
                chapterAdapter.selectAll(); true
            }
            R.id.action_inverse_selection -> {
                chapterAdapter.inverseSelection(); true
            }
            android.R.id.home -> {
                if (isSelectionMode) {
                    exitSelectionMode(); true
                } else {
                    onBackPressedDispatcher.onBackPressed(); true
                }
            }
            else -> if (isSelectionMode) false else super.onOptionsItemSelected(item)
        }
    }

    override fun onBackPressed() {
        if (isSelectionMode) {
            exitSelectionMode()
        } else {
            super.onBackPressed()
        }
    }

    companion object {
        const val EXTRA_NOVEL = "extra_novel"
    }
} 