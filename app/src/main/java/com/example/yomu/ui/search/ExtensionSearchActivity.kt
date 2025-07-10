package com.example.yomu.ui.search

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.R
import com.example.yomu.data.repository.ExtensionRepository
import com.example.yomu.databinding.ActivityExtensionSearchBinding
import com.example.yomu.ui.novel.NovelDetailActivity
import com.example.yomu.ui.search.adapter.SearchNovelAdapter
import com.example.yomu.ui.webview.WebViewActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ExtensionSearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExtensionSearchBinding
    private val viewModel: ExtensionSearchViewModel by viewModels()
    private lateinit var adapter: SearchNovelAdapter

    @Inject
    lateinit var extensionRepository: ExtensionRepository

    private var isSearchMode = false
    private var displayMode = SearchNovelAdapter.DisplayMode.COMFORTABLE_GRID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExtensionSearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbars()
        setupRecyclerView()
        setupSwipeRefresh()
        observeViewModel()

        // Load popular novels initially
        viewModel.loadPopularNovels()
    }

    private fun setupToolbars() {
        // Main toolbar setup
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        supportActionBar?.setDisplayShowTitleEnabled(false) // Hide default title

        // Set extension name as title
        val extensionId = intent.getStringExtra(EXTRA_EXTENSION_ID) ?: "Unknown Extension"
        binding.toolbarTitleText.text = extensionId

        // Navigation handling
        binding.toolbar.setNavigationOnClickListener { 
            if (isSearchMode) {
                exitSearchMode()
            } else {
                onBackPressedDispatcher.onBackPressed()
            }
        }

        // Search toolbar setup - always show back arrow
        binding.searchToolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        binding.searchToolbar.setNavigationOnClickListener {
            exitSearchMode()
        }

        setupActionButtons()
        setupSearchEditText()
    }

    private fun setupActionButtons() {
        // Main toolbar buttons
        binding.btnSearch.setOnClickListener {
            enterSearchMode()
        }

        binding.btnDisplay.setOnClickListener {
            showDisplayMenu(binding.btnDisplay)
        }

        binding.btnOverflow.setOnClickListener {
            showOverflowMenu(binding.btnOverflow)
        }

        // Search toolbar buttons
        binding.btnSearchDisplay.setOnClickListener {
            showDisplayMenu(binding.btnSearchDisplay)
        }

        binding.btnSearchOverflow.setOnClickListener {
            showOverflowMenu(binding.btnSearchOverflow)
        }
    }

    private fun setupSearchEditText() {
        // Only search on Enter key press, not on text change
        binding.searchEditText.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN) {
                val query = binding.searchEditText.text.toString().trim()
                if (query.isNotEmpty()) {
                    viewModel.search(query)
                    binding.searchEditText.clearFocus()
                    // Hide keyboard
                    val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                    imm.hideSoftInputFromWindow(binding.searchEditText.windowToken, 0)
                }
                true
            } else {
                false
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = SearchNovelAdapter { novel ->
            val intent = Intent(this, NovelDetailActivity::class.java).apply {
                putExtra(NovelDetailActivity.EXTRA_NOVEL, novel)
            }
            startActivity(intent)
        }

        updateRecyclerViewLayout()
        binding.recyclerView.adapter = adapter

        // Pagination on scroll
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy <= 0) return // only check when scrolling down

                val layoutManager = recyclerView.layoutManager
                val visibleItemCount = layoutManager?.childCount ?: 0
                val totalItemCount = layoutManager?.itemCount ?: 0
                val firstVisibleItem = when (layoutManager) {
                    is GridLayoutManager -> layoutManager.findFirstVisibleItemPosition()
                    is LinearLayoutManager -> layoutManager.findFirstVisibleItemPosition()
                    else -> 0
                }

                if (visibleItemCount + firstVisibleItem >= totalItemCount - 4) {
                    viewModel.loadNextPage()
                }
            }
        })
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            if (isSearchMode && binding.searchEditText.text.isNotEmpty()) {
                viewModel.search(binding.searchEditText.text.toString())
            } else {
                viewModel.loadPopularNovels()
            }
        }
    }

    private fun updateRecyclerViewLayout() {
        val layoutManager = when (displayMode) {
            SearchNovelAdapter.DisplayMode.COMFORTABLE_GRID -> GridLayoutManager(this, 3)
            SearchNovelAdapter.DisplayMode.COMPACT_GRID -> GridLayoutManager(this, 4)
            SearchNovelAdapter.DisplayMode.LIST -> LinearLayoutManager(this)
        }
        
        binding.recyclerView.layoutManager = layoutManager
        adapter.setDisplayMode(displayMode)
    }

    private fun showDisplayMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.apply {
            add(0, 0, 0, "Comfortable Grid").apply {
                isChecked = displayMode == SearchNovelAdapter.DisplayMode.COMFORTABLE_GRID
            }
            add(0, 1, 1, "Compact Grid").apply {
                isChecked = displayMode == SearchNovelAdapter.DisplayMode.COMPACT_GRID
            }
            add(0, 2, 2, "List").apply {
                isChecked = displayMode == SearchNovelAdapter.DisplayMode.LIST
            }
        }

        popup.setOnMenuItemClickListener { item ->
            displayMode = when (item.itemId) {
                0 -> SearchNovelAdapter.DisplayMode.COMFORTABLE_GRID
                1 -> SearchNovelAdapter.DisplayMode.COMPACT_GRID
                2 -> SearchNovelAdapter.DisplayMode.LIST
                else -> displayMode
            }
            updateRecyclerViewLayout()
            true
        }

        popup.show()
    }

    private fun showOverflowMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.search_overflow_menu, popup.menu)

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_open_webview -> {
                    openInWebView()
                    true
                }
                else -> false
            }
        }

        popup.show()
    }

    private fun openInWebView() {
        val extensionId = intent.getStringExtra(EXTRA_EXTENSION_ID) ?: return
        
        lifecycleScope.launch {
            try {
                val extension = extensionRepository.getExtensionById(extensionId)
                if (extension != null) {
                    val searchUrl = buildSearchUrl(extension.sourceUrl)
                    val intent = WebViewActivity.createIntent(
                        this@ExtensionSearchActivity,
                        searchUrl,
                        extension.name
                    )
                    startActivity(intent)
                } else {
                    Toast.makeText(this@ExtensionSearchActivity, "Extension not found", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ExtensionSearchActivity, "Failed to open web view: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun buildSearchUrl(sourceUrl: String): String {
        // Clean up the source URL and build a search URL
        val baseUrl = sourceUrl.removeSuffix("/")
        
        // Try to construct a search URL based on common patterns
        return when {
            sourceUrl.contains("novelupdates", ignoreCase = true) -> "$baseUrl/series-finder/"
            sourceUrl.contains("royalroad", ignoreCase = true) -> "$baseUrl/fictions/search"
            sourceUrl.contains("scribblehub", ignoreCase = true) -> "$baseUrl/series-finder/"
            sourceUrl.contains("webnovel", ignoreCase = true) -> "$baseUrl/search"
            sourceUrl.contains("lightnovelworld", ignoreCase = true) -> "$baseUrl/search"
            sourceUrl.contains("novelfull", ignoreCase = true) -> "$baseUrl/search"
            sourceUrl.contains("readlightnovel", ignoreCase = true) -> "$baseUrl/search-novel"
            else -> {
                // Try common search paths
                when {
                    sourceUrl.contains("/") -> "$baseUrl/search"
                    else -> sourceUrl // fallback to base URL
                }
            }
        }
    }

    private fun enterSearchMode() {
        isSearchMode = true
        binding.toolbar.visibility = View.GONE
        binding.searchToolbar.visibility = View.VISIBLE
        
        // Request focus and show keyboard
        binding.searchEditText.requestFocus()
        binding.searchEditText.postDelayed({
            val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.showSoftInput(binding.searchEditText, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
        }, 100)
    }

    private fun exitSearchMode() {
        isSearchMode = false
        binding.toolbar.visibility = View.VISIBLE
        binding.searchToolbar.visibility = View.GONE
        binding.searchEditText.text.clear()
        binding.searchEditText.clearFocus()
        
        // Hide keyboard
        val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchEditText.windowToken, 0)
        
        // Load popular novels when exiting search
        viewModel.loadPopularNovels()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.novels.collect { list ->
                        adapter.submitList(list)
                        binding.emptyView.visibility = if (list.isEmpty() && !viewModel.isLoading.value) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }
                    }
                }
                launch {
                    viewModel.isLoading.collect { loading ->
                        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
                        binding.swipeRefresh.isRefreshing = loading
                    }
                }
                launch {
                    viewModel.error.collect { error ->
                        error?.let {
                            Toast.makeText(this@ExtensionSearchActivity, it, Toast.LENGTH_LONG).show()
                            viewModel.clearError()
                        }
                    }
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isSearchMode) {
            exitSearchMode()
        } else {
            super.onBackPressed()
        }
    }

    companion object {
        const val EXTRA_EXTENSION_ID = "extra_extension_id"
    }
} 