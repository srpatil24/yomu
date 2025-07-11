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
import com.example.yomu.data.entities.Novel
import com.example.yomu.data.entities.UpdateEntry
import com.example.yomu.databinding.FragmentUpdatesBinding
import com.example.yomu.ui.novel.NovelDetailActivity
import com.example.yomu.ui.reader.ReaderActivity
import com.example.yomu.ui.updates.adapter.UpdatesAdapter
import com.example.yomu.ui.updates.adapter.toAdapterItems
import com.example.yomu.util.AppModeManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class UpdatesFragment : Fragment() {

    private var _binding: FragmentUpdatesBinding? = null
    private val binding get() = _binding ?: throw IllegalStateException("Fragment binding cannot be accessed before onCreateView() or after onDestroyView()")

    private val viewModel: UpdatesViewModel by viewModels()
    private lateinit var adapter: UpdatesAdapter

    @Inject
    lateinit var appModeManager: AppModeManager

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
            onCoverClick = { updateEntry ->
                navigateToNovelDetail(updateEntry)
            },
            onTextClick = { updateEntry ->
                navigateToChapter(updateEntry)
            },
            onDownloadClick = { updateEntry ->
                downloadChapter(updateEntry)
            },
            onDeleteDownloadClick = { updateEntry ->
                deleteChapterDownload(updateEntry)
            },
            isChapterDownloaded = { chapterId ->
                viewModel.isChapterDownloaded(chapterId)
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
        viewLifecycleOwner.lifecycleScope.launch {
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

    private fun navigateToNovelDetail(updateEntry: UpdateEntry) {
        try {
            // Create a minimal Novel object from the UpdateEntry for navigation
            val novel = Novel(
                id = updateEntry.novelId,
                title = updateEntry.novelTitle,
                author = updateEntry.novelAuthor,
                coverUrl = updateEntry.novelCoverUrl,
                sourceId = "", // This will be filled from database in NovelDetailActivity
                url = ""       // This will be filled from database in NovelDetailActivity
            )
            
            val intent = Intent(requireContext(), NovelDetailActivity::class.java).apply {
                putExtra(NovelDetailActivity.EXTRA_NOVEL, novel)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Error opening novel details", Toast.LENGTH_SHORT).show()
        }
    }

    private fun navigateToChapter(updateEntry: UpdateEntry) {
        try {
            // Check if in offline mode and chapter is not downloaded
            lifecycleScope.launch {
                val isDownloaded = viewModel.isChapterDownloaded(updateEntry.chapterId)
                if (!appModeManager.isNetworkAllowed() && !isDownloaded) {
                    Toast.makeText(requireContext(), "Chapter not downloaded. Cannot open in offline mode.", Toast.LENGTH_LONG).show()
                    return@launch
                }
                
                val intent = Intent(requireContext(), ReaderActivity::class.java).apply {
                    putExtra(ReaderActivity.EXTRA_NOVEL_ID, updateEntry.novelId)
                    putExtra(ReaderActivity.EXTRA_CHAPTER_ID, updateEntry.chapterId)
                }
                startActivity(intent)
            }
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Error opening chapter", Toast.LENGTH_SHORT).show()
        }
    }

    private fun downloadChapter(updateEntry: UpdateEntry) {
        // Show download progress immediately
        adapter.setDownloadInProgress(updateEntry.chapterId, true)
        
        // Start download
        viewModel.downloadChapter(updateEntry.chapterId)
        
        // Hide progress after a delay (could be improved with actual download status)
        viewLifecycleOwner.lifecycleScope.launch {
            kotlinx.coroutines.delay(3000) // 3 seconds
            adapter.setDownloadInProgress(updateEntry.chapterId, false)
        }
    }

    private fun deleteChapterDownload(updateEntry: UpdateEntry) {
        viewModel.deleteChapterDownload(updateEntry.chapterId)
        
        Toast.makeText(
            requireContext(),
            "Deleted: ${updateEntry.chapterTitle}",
            Toast.LENGTH_SHORT
        ).show()
        
        // Refresh the adapter to update the icon
        viewLifecycleOwner.lifecycleScope.launch {
            kotlinx.coroutines.delay(500) // Small delay to ensure database is updated
            adapter.notifyDataSetChanged()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 