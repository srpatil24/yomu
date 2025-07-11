package com.example.yomu.ui.library

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.yomu.R
import com.example.yomu.data.entities.Novel
import com.example.yomu.databinding.FragmentLibraryBinding
import com.example.yomu.ui.library.adapter.LibraryAdapter
import com.example.yomu.ui.novel.NovelDetailActivity
import com.google.android.material.bottomsheet.BottomSheetDialog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.example.yomu.repository.NovelRepository
import javax.inject.Inject

@AndroidEntryPoint
class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding ?: throw IllegalStateException("Fragment binding cannot be accessed before onCreateView() or after onDestroyView()")

    private val viewModel: LibraryViewModel by activityViewModels()
    private lateinit var adapter: LibraryAdapter

    @Inject
    lateinit var novelRepository: NovelRepository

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

        setupRecyclerView()
        setupToolbars()
        setupSwipeRefresh()
        setupPopupMenu()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = LibraryAdapter(
            novelRepository = novelRepository,
            scope = viewLifecycleOwner.lifecycleScope,
            onNovelClick = { novel ->
                // Navigate to novel detail
                val intent = Intent(requireContext(), NovelDetailActivity::class.java).apply {
                    putExtra(NovelDetailActivity.EXTRA_NOVEL, novel)
                }
                startActivity(intent)
            },
            onNovelLongClick = { novel ->
                // Handle long click (selection mode, etc.)
                false
            }
        )
        
        binding.recyclerView.apply {
            adapter = this@LibraryFragment.adapter
            layoutManager = GridLayoutManager(requireContext(), 3)
        }
    }

    private fun setupToolbars() {
        // Main toolbar setup
        binding.btnSearch.setOnClickListener {
            enterSearchMode()
        }

        binding.btnFilter.setOnClickListener {
            showFilterBottomSheet()
        }

        // Search toolbar setup
        binding.searchToolbar.setNavigationOnClickListener {
            exitSearchMode()
        }

        binding.searchEditText.addTextChangedListener { text ->
            viewModel.updateSearchQuery(text?.toString() ?: "")
        }

        binding.btnSearchFilter.setOnClickListener {
            showFilterBottomSheet()
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshLibrary()
        }
    }

    private fun setupPopupMenu() {
        binding.btnOverflow.setOnClickListener { view ->
            val popup = PopupMenu(requireContext(), view)
            popup.menuInflater.inflate(R.menu.library_overflow_menu, popup.menu)
            
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_update_library -> {
                        viewModel.refreshLibrary()
                        true
                    }
                    R.id.action_open_random -> {
                        viewModel.openRandomEntry()
                        true
                    }
                    R.id.action_add_sample_novels -> {
                        viewModel.addSampleNovels()
                        true
                    }
                    else -> false
                }
            }
            
            popup.show()
        }
        
        binding.btnSearchOverflow.setOnClickListener { view ->
            val popup = PopupMenu(requireContext(), view)
            popup.menuInflater.inflate(R.menu.library_overflow_menu, popup.menu)
            
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_update_library -> {
                        viewModel.refreshLibrary()
                        true
                    }
                    R.id.action_open_random -> {
                        viewModel.openRandomEntry()
                        true
                    }
                    R.id.action_add_sample_novels -> {
                        viewModel.addSampleNovels()
                        true
                    }
                    else -> false
                }
            }
            
            popup.show()
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.libraryNovels.collectLatest { novels ->
                adapter.submitList(novels)
                binding.emptyView.isVisible = novels.isEmpty()
                // Update item count display when novels list changes
                updateItemCountDisplay(viewModel.showItemCount.value)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.isSearchMode.collectLatest { isSearchMode ->
                updateToolbarVisibility(isSearchMode)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.isRefreshing.collectLatest { isRefreshing ->
                binding.swipeRefresh.isRefreshing = isRefreshing
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.error.collectLatest { error ->
                error?.let {
                    showError(it)
                    viewModel.clearError()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.randomNovelToOpen.collectLatest { novel ->
                novel?.let {
                    // Navigate to the random novel
                    navigateToNovel(it)
                    viewModel.clearRandomNovel()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.gridColumns.collectLatest { columns ->
                updateGridColumns(columns)
            }
        }

        // Observe display settings and update adapter
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.displayMode.collectLatest { displayMode ->
                updateDisplayMode(displayMode)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            launch {
                viewModel.showUnreadBadges.collect { showUnreadBadges ->
                    updateAdapterDisplaySettings()
                }
            }
            launch {
                viewModel.showContinueReadingButton.collect { showContinueReading ->
                    updateAdapterDisplaySettings()
                }
            }
            launch {
                viewModel.showSourceIcon.collect { showSourceIcon ->
                    updateAdapterDisplaySettings()
                }
            }
            launch {
                viewModel.displayMode.collect { displayMode ->
                    updateAdapterDisplaySettings()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.showItemCount.collectLatest { showItemCount ->
                updateItemCountDisplay(showItemCount)
            }
        }
    }

    private fun enterSearchMode() {
        viewModel.enterSearchMode()
    }

    private fun exitSearchMode() {
        viewModel.exitSearchMode()
        binding.searchEditText.setText("")
        binding.searchEditText.clearFocus()
        hideKeyboard()
    }

    private fun updateToolbarVisibility(isSearchMode: Boolean) {
        if (isSearchMode) {
            binding.toolbar.visibility = View.GONE
            binding.searchToolbar.visibility = View.VISIBLE
            binding.searchEditText.requestFocus()
            showKeyboard()
        } else {
            binding.toolbar.visibility = View.VISIBLE
            binding.searchToolbar.visibility = View.GONE
        }
    }

    private fun updateGridColumns(columns: Int) {
        val currentLayoutManager = binding.recyclerView.layoutManager as? GridLayoutManager
        if (currentLayoutManager?.spanCount != columns) {
            binding.recyclerView.layoutManager = GridLayoutManager(requireContext(), columns)
        }
    }

    private fun updateDisplayMode(displayMode: LibraryViewModel.DisplayMode) {
        val columns = when (displayMode) {
            LibraryViewModel.DisplayMode.LIST -> 1
            else -> viewModel.gridColumns.value
        }
        updateGridColumns(columns)
        updateAdapterDisplaySettings()
    }

    private fun updateAdapterDisplaySettings() {
        adapter.updateDisplaySettings(
            displayMode = viewModel.displayMode.value,
            showUnreadBadges = viewModel.showUnreadBadges.value,
            showContinueReadingButton = viewModel.showContinueReadingButton.value,
            showSourceIcon = viewModel.showSourceIcon.value
        )
    }

    private fun updateItemCountDisplay(showItemCount: Boolean) {
        if (showItemCount && !viewModel.isSearchMode.value) {
            val itemCount = viewModel.libraryNovels.value.size
            binding.itemCountBubble.text = itemCount.toString()
            binding.itemCountBubble.visibility = View.VISIBLE
        } else {
            binding.itemCountBubble.visibility = View.GONE
        }
    }

    private fun navigateToNovel(novel: Novel) {
        val intent = Intent(requireContext(), NovelDetailActivity::class.java).apply {
            putExtra(NovelDetailActivity.EXTRA_NOVEL, novel)
        }
        startActivity(intent)
    }

    private fun showFilterBottomSheet() {
        // Check if a bottom sheet is already showing
        if (parentFragmentManager.findFragmentByTag("library_options") != null) {
            return
        }
        
        val bottomSheet = LibraryOptionsBottomSheet()
        bottomSheet.show(parentFragmentManager, "library_options")
    }

    private fun showKeyboard() {
        val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.showSoftInput(binding.searchEditText, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchEditText.windowToken, 0)
    }

    private fun showError(message: String) {
        android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 