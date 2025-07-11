package com.example.yomu.ui.updates

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.yomu.data.entities.UpdateEntry
import com.example.yomu.databinding.FragmentUpdatesBinding
import com.example.yomu.ui.reader.ReaderActivity
import com.example.yomu.ui.updates.adapter.UpdatesAdapter
import com.example.yomu.ui.updates.adapter.toAdapterItems
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class UpdatesFragment : Fragment() {

    private var _binding: FragmentUpdatesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: UpdatesViewModel by viewModels()
    private lateinit var adapter: UpdatesAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUpdatesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        setupClickListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = UpdatesAdapter(
            onChapterClick = { updateEntry ->
                navigateToChapter(updateEntry)
            },
            onDownloadClick = { updateEntry ->
                viewModel.downloadChapter(updateEntry.chapterId)
                Toast.makeText(
                    requireContext(),
                    "Downloading: ${updateEntry.chapterTitle}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
        
        binding.updatesRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.updatesRecycler.adapter = adapter
    }

    private fun setupClickListeners() {
        binding.btnUpdate.setOnClickListener {
            viewModel.refreshLibrary()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observe updates list
                launch {
                    viewModel.groupedUpdates.collect { groupedUpdates ->
                        val adapterItems = groupedUpdates.toAdapterItems()
                        adapter.submitList(adapterItems)
                        
                        // Show/hide empty state
                        binding.emptyView.isVisible = adapterItems.isEmpty()
                        binding.updatesRecycler.isVisible = adapterItems.isNotEmpty()
                    }
                }

                // Observe last update text
                launch {
                    viewModel.lastUpdateText.collect { text ->
                        binding.lastUpdateText.text = text
                    }
                }

                // Observe refresh state
                launch {
                    viewModel.isRefreshing.collect { isRefreshing ->
                        binding.progressIndicator.isVisible = isRefreshing
                        binding.btnUpdate.isEnabled = !isRefreshing
                        
                        // Disable update button and show loading state
                        binding.btnUpdate.alpha = if (isRefreshing) 0.5f else 1.0f
                    }
                }

                // Observe errors
                launch {
                    viewModel.error.collect { error ->
                        if (error != null) {
                            Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                            viewModel.clearError()
                        }
                    }
                }
            }
        }
    }

    private fun navigateToChapter(updateEntry: UpdateEntry) {
        val intent = Intent(requireContext(), ReaderActivity::class.java).apply {
            putExtra("novel_id", updateEntry.novelId)
            putExtra("chapter_id", updateEntry.chapterId)
        }
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 