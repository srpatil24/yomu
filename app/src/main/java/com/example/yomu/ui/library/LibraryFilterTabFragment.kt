package com.example.yomu.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.yomu.databinding.TabLibraryFilterBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LibraryFilterTabFragment : Fragment() {

    private var _binding: TabLibraryFilterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels({ requireParentFragment() })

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

        setupFilterOptions()
    }

    private fun setupFilterOptions() {
        // Set up click listeners for filter checkboxes
        binding.filterDownloaded.setOnCheckedChangeListener { _, isChecked ->
            // TODO: Implement downloaded filter
        }

        binding.filterUnread.setOnCheckedChangeListener { _, isChecked ->
            // TODO: Implement unread filter
        }

        binding.filterStarted.setOnCheckedChangeListener { _, isChecked ->
            // TODO: Implement started filter
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 