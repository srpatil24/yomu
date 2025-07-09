package com.example.yomu.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.yomu.databinding.TabLibraryFilterBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LibraryFilterTabFragment : Fragment() {

    private var _binding: TabLibraryFilterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabLibraryFilterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupFilterListeners()
        observeFilterStates()
    }

    private fun setupFilterListeners() {
        binding.checkboxDownloaded.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setDownloadedFilter(isChecked)
        }

        binding.checkboxUnread.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setUnreadFilter(isChecked)
        }

        binding.checkboxStarted.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setStartedFilter(isChecked)
        }
    }

    private fun observeFilterStates() {
        lifecycleScope.launch {
            viewModel.showDownloaded.collectLatest { isChecked ->
                if (binding.checkboxDownloaded.isChecked != isChecked) {
                    binding.checkboxDownloaded.isChecked = isChecked
                }
            }
        }

        lifecycleScope.launch {
            viewModel.showUnread.collectLatest { isChecked ->
                if (binding.checkboxUnread.isChecked != isChecked) {
                    binding.checkboxUnread.isChecked = isChecked
                }
            }
        }

        lifecycleScope.launch {
            viewModel.showStarted.collectLatest { isChecked ->
                if (binding.checkboxStarted.isChecked != isChecked) {
                    binding.checkboxStarted.isChecked = isChecked
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 