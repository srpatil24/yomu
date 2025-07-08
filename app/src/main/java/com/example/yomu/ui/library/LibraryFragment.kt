package com.example.yomu.ui.library

import android.content.Intent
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

        setupRecyclerView()
        setupSwipeRefresh()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        // Show grid with 3 columns in portrait, 5 in landscape – simple approach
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
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 