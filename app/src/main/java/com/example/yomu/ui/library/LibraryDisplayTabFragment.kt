package com.example.yomu.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.yomu.databinding.TabLibraryDisplayBinding
import kotlinx.coroutines.launch

class LibraryDisplayTabFragment : Fragment() {

    private var _binding: TabLibraryDisplayBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabLibraryDisplayBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupDisplayModeRadioButtons()
        setupGridSizeSlider()
        setupOverlayOptions()
        setupTabOptions()
        observeViewModelState()
    }

    private fun setupDisplayModeRadioButtons() {
        binding.radioGroupDisplayMode.setOnCheckedChangeListener { _, checkedId ->
            val displayMode = when (checkedId) {
                binding.radioCompactGrid.id -> LibraryViewModel.DisplayMode.COMPACT_GRID
                binding.radioComfortableGrid.id -> LibraryViewModel.DisplayMode.COMFORTABLE_GRID
                binding.radioCoverOnlyGrid.id -> LibraryViewModel.DisplayMode.COVER_ONLY_GRID
                binding.radioList.id -> LibraryViewModel.DisplayMode.LIST
                else -> LibraryViewModel.DisplayMode.COMFORTABLE_GRID
            }
            viewModel.setDisplayMode(displayMode)
            updateGridSizeVisibility(displayMode)
        }
    }

    private fun setupGridSizeSlider() {
        binding.gridSizeSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                viewModel.setGridSizeSliderValue(value.toInt())
            }
        }
    }

    private fun setupOverlayOptions() {
        binding.checkboxUnreadChapters.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setShowUnreadBadges(isChecked)
        }

        binding.checkboxContinueReading.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setShowContinueReadingButton(isChecked)
        }

        binding.checkboxSource.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setShowSourceIcon(isChecked)
        }
    }

    private fun setupTabOptions() {
        binding.checkboxShowNumberOfItems.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setShowItemCount(isChecked)
        }
    }

    private fun observeViewModelState() {
        lifecycleScope.launch {
            viewModel.displayMode.collect { displayMode ->
                updateDisplayModeRadioButtons(displayMode)
                updateGridSizeVisibility(displayMode)
            }
        }

        lifecycleScope.launch {
            viewModel.showUnreadBadges.collect { show ->
                binding.checkboxUnreadChapters.isChecked = show
            }
        }

        lifecycleScope.launch {
            viewModel.showContinueReadingButton.collect { show ->
                binding.checkboxContinueReading.isChecked = show
            }
        }

        lifecycleScope.launch {
            viewModel.showSourceIcon.collect { show ->
                binding.checkboxSource.isChecked = show
            }
        }

        lifecycleScope.launch {
            viewModel.showItemCount.collect { show ->
                binding.checkboxShowNumberOfItems.isChecked = show
            }
        }

        lifecycleScope.launch {
            viewModel.gridSizeSliderValue.collect { sliderValue ->
                binding.gridSizeSlider.value = sliderValue.toFloat()
                binding.gridSizeLabel.text = viewModel.getGridSizeLabel()
            }
        }
    }

    private fun updateDisplayModeRadioButtons(displayMode: LibraryViewModel.DisplayMode) {
        val radioButtonId = when (displayMode) {
            LibraryViewModel.DisplayMode.COMPACT_GRID -> binding.radioCompactGrid.id
            LibraryViewModel.DisplayMode.COMFORTABLE_GRID -> binding.radioComfortableGrid.id
            LibraryViewModel.DisplayMode.COVER_ONLY_GRID -> binding.radioCoverOnlyGrid.id
            LibraryViewModel.DisplayMode.LIST -> binding.radioList.id
        }
        
        // Temporarily remove listener to avoid triggering when setting programmatically
        binding.radioGroupDisplayMode.setOnCheckedChangeListener(null)
        binding.radioGroupDisplayMode.check(radioButtonId)
        setupDisplayModeRadioButtons() // Re-add listener
    }

    private fun updateGridSizeVisibility(displayMode: LibraryViewModel.DisplayMode) {
        binding.gridSizeSection.visibility = if (displayMode == LibraryViewModel.DisplayMode.LIST) {
            View.GONE
        } else {
            View.VISIBLE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 