package com.example.yomu.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.yomu.R
import com.example.yomu.databinding.TabLibrarySortBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LibrarySortTabFragment : Fragment() {

    private var _binding: TabLibrarySortBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels({ requireParentFragment() })

    private var currentSortOption: SortOption = SortOption.ALPHABETICALLY
    private var isAscending: Boolean = true

    private enum class SortOption {
        ALPHABETICALLY,
        TOTAL_CHAPTERS,
        LAST_READ,
        UNREAD_COUNT
    }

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
        updateArrowVisibility()
    }

    private fun setupSortOptions() {
        binding.sortAlphabetically.setOnClickListener {
            handleSortClick(SortOption.ALPHABETICALLY, binding.sortAlphabeticallyArrow)
        }

        binding.sortTotalChapters.setOnClickListener {
            handleSortClick(SortOption.TOTAL_CHAPTERS, binding.sortTotalChaptersArrow)
        }

        binding.sortLastRead.setOnClickListener {
            handleSortClick(SortOption.LAST_READ, binding.sortLastReadArrow)
        }

        binding.sortUnreadCount.setOnClickListener {
            handleSortClick(SortOption.UNREAD_COUNT, binding.sortUnreadCountArrow)
        }
    }

    private fun handleSortClick(option: SortOption, arrowView: ImageView) {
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

        // TODO: Apply sorting logic
        applySorting(option, isAscending)
    }

    private fun updateArrowVisibility() {
        // Hide all arrows first
        binding.sortAlphabeticallyArrow.visibility = View.INVISIBLE
        binding.sortTotalChaptersArrow.visibility = View.INVISIBLE
        binding.sortLastReadArrow.visibility = View.INVISIBLE
        binding.sortUnreadCountArrow.visibility = View.INVISIBLE

        // Show arrow for current sort option
        val currentArrow = when (currentSortOption) {
            SortOption.ALPHABETICALLY -> binding.sortAlphabeticallyArrow
            SortOption.TOTAL_CHAPTERS -> binding.sortTotalChaptersArrow
            SortOption.LAST_READ -> binding.sortLastReadArrow
            SortOption.UNREAD_COUNT -> binding.sortUnreadCountArrow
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

    private fun applySorting(option: SortOption, ascending: Boolean) {
        // TODO: Implement actual sorting logic
        // This will be handled by the ViewModel
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 