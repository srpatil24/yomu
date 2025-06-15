package com.example.yomu.ui.search

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.databinding.ActivityExtensionSearchBinding
import com.example.yomu.di.ServiceLocator
import com.example.yomu.ui.search.adapter.SearchNovelAdapter
import kotlinx.coroutines.launch

class ExtensionSearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExtensionSearchBinding

    private val viewModel: ExtensionSearchViewModel by viewModels {
        val extensionId = intent.getStringExtra(EXTRA_EXTENSION_ID)
            ?: throw IllegalArgumentException("Missing extension_id")
        val extensionManager = ServiceLocator.provideExtensionManager(this)
        val source = extensionManager.getExtensionSource(extensionId)
            ?: throw IllegalStateException("Extension not found: $extensionId")
        ExtensionSearchViewModel.Factory(source)
    }

    private lateinit var adapter: SearchNovelAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExtensionSearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupSearchView()
        observeViewModel()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
    }

    private fun setupRecyclerView() {
        val spanCount = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT) 3 else 5
        adapter = SearchNovelAdapter { novel ->
            // TODO: Open NovelDetailActivity once implemented with extension search flow
            Toast.makeText(this, novel.title, Toast.LENGTH_SHORT).show()
        }
        val layoutManager = GridLayoutManager(this, spanCount)
        binding.recyclerView.layoutManager = layoutManager
        binding.recyclerView.adapter = adapter

        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy <= 0) return // only check when scrolling down
                val visibleItemCount = layoutManager.childCount
                val totalItemCount = layoutManager.itemCount
                val firstVisibleItem = layoutManager.findFirstVisibleItemPosition()
                if (visibleItemCount + firstVisibleItem >= totalItemCount - 4) {
                    viewModel.loadNextPage()
                }
            }
        })
    }

    private fun setupSearchView() {
        binding.searchView.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                query?.let { viewModel.search(it) }
                binding.searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                // No immediate search to reduce requests; Wait for submit
                return true
            }
        })
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.novels.collect { list ->
                        adapter.submitList(list)
                        binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    viewModel.isLoading.collect { loading ->
                        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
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

    companion object {
        const val EXTRA_EXTENSION_ID = "extra_extension_id"
    }
} 