package com.example.yomu.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.yomu.databinding.TabLibraryDisplayBinding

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

        setupDisplayOptions()
    }

    private fun setupDisplayOptions() {
        // Set initial grid column count from the slider
        binding.sliderColumnsCount.value = 3f
        
        binding.switchShowBadges.setOnCheckedChangeListener { _, isChecked ->
            // TODO: Implement badge display toggle
        }

        binding.sliderColumnsCount.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                viewModel.setGridColumns(value.toInt())
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 