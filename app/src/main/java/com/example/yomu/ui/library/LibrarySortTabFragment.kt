package com.example.yomu.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.yomu.R
import com.example.yomu.databinding.TabLibrarySortBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LibrarySortTabFragment : Fragment() {

    private var _binding: TabLibrarySortBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by activityViewModels()

    private var currentSortOption: LibraryViewModel.SortOption = LibraryViewModel.SortOption.ALPHABETICALLY
    private var isAscending: Boolean = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabLibrarySortBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSortOptions()
        observeSortStates()
        updateArrowVisibility()
    }

    private fun setupSortOptions() {
        binding.sortAlphabetically.setOnClickListener {
            handleSortClick(LibraryViewModel.SortOption.ALPHABETICALLY, binding.sortAlphabeticallyArrow)
        }

        binding.sortTotalChapters.setOnClickListener {
            handleSortClick(LibraryViewModel.SortOption.TOTAL_CHAPTERS, binding.sortTotalChaptersArrow)
        }

        binding.sortLastRead.setOnClickListener {
            handleSortClick(LibraryViewModel.SortOption.LAST_READ, binding.sortLastReadArrow)
        }

        binding.sortUnreadCount.setOnClickListener {
            handleSortClick(LibraryViewModel.SortOption.UNREAD_COUNT, binding.sortUnreadCountArrow)
        }

        binding.sortDateAdded.setOnClickListener {
            handleSortClick(LibraryViewModel.SortOption.DATE_ADDED, binding.sortDateAddedArrow)
        }
    }

    private fun handleSortClick(option: LibraryViewModel.SortOption, arrowView: ImageView) {
        if (currentSortOption == option) {
            // Same option clicked - toggle direction
            isAscending = !isAscending
        } else {
            // Different option clicked - switch to this option with descending direction
            currentSortOption = option
            isAscending = false
        }

        updateArrowVisibility()
        updateArrowDirection(arrowView)

        // Apply sorting logic
        viewModel.setSortOption(option)
        viewModel.setSortDirection(isAscending)
    }

    private fun updateArrowVisibility() {
        // Hide all arrows first
        binding.sortAlphabeticallyArrow.visibility = View.INVISIBLE
        binding.sortTotalChaptersArrow.visibility = View.INVISIBLE
        binding.sortLastReadArrow.visibility = View.INVISIBLE
        binding.sortUnreadCountArrow.visibility = View.INVISIBLE
        binding.sortDateAddedArrow.visibility = View.INVISIBLE

        // Show arrow for current sort option
        val currentArrow = when (currentSortOption) {
            LibraryViewModel.SortOption.ALPHABETICALLY -> binding.sortAlphabeticallyArrow
            LibraryViewModel.SortOption.TOTAL_CHAPTERS -> binding.sortTotalChaptersArrow
            LibraryViewModel.SortOption.LAST_READ -> binding.sortLastReadArrow
            LibraryViewModel.SortOption.UNREAD_COUNT -> binding.sortUnreadCountArrow
            LibraryViewModel.SortOption.DATE_ADDED -> binding.sortDateAddedArrow
        }
        currentArrow.visibility = View.VISIBLE
    }

    private fun updateArrowDirection(arrowView: ImageView) {
        val arrowResource = if (isAscending) {
            R.drawable.ic_keyboard_arrow_up_24
        } else {
            R.drawable.ic_keyboard_arrow_down_24
        }
        arrowView.setImageResource(arrowResource)
    }

    private fun observeSortStates() {
        lifecycleScope.launch {
            viewModel.sortOption.collectLatest { sortOption ->
                if (currentSortOption != sortOption) {
                    currentSortOption = sortOption
                    updateArrowVisibility()
                    updateCurrentArrowDirection()
                }
            }
        }

        lifecycleScope.launch {
            viewModel.sortAscending.collectLatest { ascending ->
                if (isAscending != ascending) {
                    isAscending = ascending
                    updateCurrentArrowDirection()
                }
            }
        }
    }

    private fun updateCurrentArrowDirection() {
        val currentArrow = when (currentSortOption) {
            LibraryViewModel.SortOption.ALPHABETICALLY -> binding.sortAlphabeticallyArrow
            LibraryViewModel.SortOption.TOTAL_CHAPTERS -> binding.sortTotalChaptersArrow
            LibraryViewModel.SortOption.LAST_READ -> binding.sortLastReadArrow
            LibraryViewModel.SortOption.UNREAD_COUNT -> binding.sortUnreadCountArrow
            LibraryViewModel.SortOption.DATE_ADDED -> binding.sortDateAddedArrow
        }
        updateArrowDirection(currentArrow)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 