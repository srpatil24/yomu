package com.example.yomu.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.yomu.databinding.TabLibraryDisplayBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LibraryDisplayTabFragment : Fragment() {

    private var _binding: TabLibraryDisplayBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels({ requireParentFragment() })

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

        // Display options setup can be implemented here in the future
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 