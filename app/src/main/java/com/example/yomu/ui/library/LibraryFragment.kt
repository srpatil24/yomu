package com.example.yomu.ui.library

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.yomu.R
import com.example.yomu.databinding.FragmentLibraryBinding
import com.example.yomu.ui.library.adapter.LibraryAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels()

    private lateinit var adapter: LibraryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLibraryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        setupRecyclerView()
        setupSwipeRefresh()
        observeViewModel()
    }

    private fun setupToolbar() {
        // Main toolbar action buttons
        binding.btnSearch.setOnClickListener {
            enterSearchMode()
        }

        binding.btnFilter.setOnClickListener {
            showFilterBottomSheet()
        }

        binding.btnOverflow.setOnClickListener {
            showOverflowMenu(it)
        }

        // Search toolbar setup
        binding.searchToolbar.setNavigationOnClickListener {
            exitSearchMode()
        }

        binding.btnSearchFilter.setOnClickListener {
            showFilterBottomSheet()
        }

        binding.btnSearchOverflow.setOnClickListener {
            showOverflowMenu(it)
        }

        binding.searchEditText.addTextChangedListener { text ->
            viewModel.updateSearchQuery(text?.toString() ?: "")
        }
    }

    private fun enterSearchMode() {
        viewModel.enterSearchMode()
        
        // Hide main toolbar and show search toolbar
        binding.toolbar.visibility = View.GONE
        binding.searchToolbar.visibility = View.VISIBLE
        
        // Focus search field and show keyboard
        binding.searchEditText.requestFocus()
        val inputMethodManager = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        inputMethodManager.showSoftInput(binding.searchEditText, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
    }

    private fun exitSearchMode() {
        viewModel.exitSearchMode()
        
        // Show main toolbar and hide search toolbar
        binding.searchToolbar.visibility = View.GONE
        binding.toolbar.visibility = View.VISIBLE
        
        // Clear search and hide keyboard
        binding.searchEditText.text?.clear()
        val inputMethodManager = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        inputMethodManager.hideSoftInputFromWindow(binding.searchEditText.windowToken, 0)
    }

    private fun showFilterBottomSheet() {
        val bottomSheet = LibraryOptionsBottomSheet()
        bottomSheet.show(parentFragmentManager, "LibraryOptionsBottomSheet")
    }

    private fun showOverflowMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.menu_library_overflow, popup.menu)
        
        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_update_library -> {
                    viewModel.refreshLibrary()
                    true
                }
                R.id.action_random_entry -> {
                    viewModel.openRandomEntry()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun setupRecyclerView() {
        // Show grid with 3 columns in portrait, 5 in landscape
        val spanCount = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT) 3 else 5
        adapter = LibraryAdapter(
            onNovelClick = { novel ->
                val intent = Intent(requireContext(), com.example.yomu.ui.novel.NovelDetailActivity::class.java).apply {
                    putExtra(com.example.yomu.ui.novel.NovelDetailActivity.EXTRA_NOVEL, novel)
                }
                startActivity(intent)
            },
            onNovelLongClick = { novel ->
                // TODO: show contextual menu – for now remove bookmark
                viewModel.removeFromLibrary(novel)
                true
            }
        )
        binding.recyclerView.layoutManager = GridLayoutManager(requireContext(), spanCount)
        binding.recyclerView.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshLibrary()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.libraryNovels.collectLatest { novels ->
                adapter.submitList(novels)
                binding.emptyView.isVisible = novels.isEmpty()
            }
        }

        lifecycleScope.launch {
            viewModel.isRefreshing.collectLatest { refreshing ->
                binding.swipeRefresh.isRefreshing = refreshing
            }
        }

        lifecycleScope.launch {
            viewModel.error.collectLatest { err ->
                err?.let {
                    android.widget.Toast.makeText(requireContext(), it, android.widget.Toast.LENGTH_LONG).show()
                    viewModel.clearError()
                }
            }
        }

        lifecycleScope.launch {
            viewModel.isSearchMode.collectLatest { isSearchMode ->
                if (!isSearchMode && binding.searchToolbar.visibility == View.VISIBLE) {
                    exitSearchMode()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 