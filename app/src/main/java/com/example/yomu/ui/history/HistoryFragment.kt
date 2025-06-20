package com.example.yomu.ui.history

import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.yomu.R
import com.example.yomu.databinding.FragmentHistoryBinding
import com.example.yomu.ui.novel.NovelDetailActivity
import com.example.yomu.repository.NovelRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HistoryViewModel by viewModels()

    private lateinit var adapter: HistoryAdapter

    @Inject
    lateinit var novelRepository: NovelRepository

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        // Fragment contributes its own options menu (Clear history action)
        setHasOptionsMenu(true)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = HistoryAdapter(
            onCoverClick = { item ->
                // Open novel details when cover clicked
                val intent = Intent(requireContext(), NovelDetailActivity::class.java).apply {
                    putExtra(NovelDetailActivity.EXTRA_NOVEL, item.novel)
                }
                startActivity(intent)
            },
            onTextClick = { item ->
                // Open last read chapter when text area clicked
                viewLifecycleOwner.lifecycleScope.launch {
                    val history = novelRepository.getLastReadingSession(item.novel.id)
                    val chapterId = history?.chapterId ?: kotlin.run {
                        // fallback first chapter
                        val chapter = novelRepository.getChapterByNumber(item.novel.id, 1)
                        chapter?.id
                    }
                    if (chapterId != null) {
                        val intent = Intent(requireContext(), com.example.yomu.ui.reader.ReaderActivity::class.java).apply {
                            putExtra(com.example.yomu.ui.reader.ReaderActivity.EXTRA_NOVEL_ID, item.novel.id)
                            putExtra(com.example.yomu.ui.reader.ReaderActivity.EXTRA_CHAPTER_ID, chapterId)
                        }
                        startActivity(intent)
                    }
                }
            },
            onDeleteClick = { item ->
                viewModel.deleteEntry(item.novel.id)
            }
        )
        binding.historyRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.historyRecycler.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.items.collectLatest { list ->
                adapter.submitList(list)
                binding.historyEmpty.isVisible = list.isEmpty()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_history, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when(item.itemId) {
            R.id.action_clear_history -> { viewModel.clearAll(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 