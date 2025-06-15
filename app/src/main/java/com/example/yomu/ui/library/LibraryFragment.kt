package com.example.yomu.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.yomu.databinding.FragmentLibraryBinding
import com.example.yomu.di.ServiceLocator
import com.example.yomu.ui.library.adapter.LibraryAdapter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels {
        LibraryViewModel.Factory(
            ServiceLocator.provideNovelRepository(requireContext())
        )
    }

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

        setupRecyclerView()
        setupSwipeRefresh()
        observeViewModel()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ensure example extensions are available so search & scrape can work without manual install.
        // This runs in a background coroutine so it won't block UI.
        lifecycleScope.launch {
            try {
                ServiceLocator.provideExtensionManager(requireContext()).createExampleExtensions()
            } catch (e: Exception) {
                // Ignored – examples might already exist
            }
        }
    }

    private fun setupRecyclerView() {
        // Show grid with 3 columns in portrait, 5 in landscape – simple approach
        val spanCount = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT) 3 else 5
        adapter = LibraryAdapter(
            onNovelClick = { novel ->
                // TODO: Launch NovelDetailActivity – for now just show a toast so user sees interaction works
                android.widget.Toast.makeText(requireContext(), novel.title, android.widget.Toast.LENGTH_SHORT).show()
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
            viewModel.novels.collectLatest { novels ->
                adapter.submitList(novels)
                binding.emptyView.isVisible = novels.isEmpty()
            }
        }

        lifecycleScope.launch {
            viewModel.isLoading.collectLatest { isLoading ->
                binding.swipeRefresh.isRefreshing = isLoading
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 