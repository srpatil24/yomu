package com.example.yomu.ui.sources

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.yomu.databinding.FragmentSourcesBinding
import com.example.yomu.di.ServiceLocator
import com.example.yomu.ui.sources.adapter.ExtensionAdapter
import com.example.yomu.data.entities.ExtensionInfo
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SourcesFragment : Fragment() {

    private var _binding: FragmentSourcesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SourcesViewModel by viewModels {
        SourcesViewModel.Factory(ServiceLocator.provideExtensionManager(requireContext()))
    }

    private lateinit var adapter: ExtensionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSourcesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = ExtensionAdapter(
            onToggleEnabled = { extension -> viewModel.toggleEnabled(extension) },
            onExtensionClick = { extension -> openSearch(extension) }
        )
        binding.sourcesRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.sourcesRecycler.adapter = adapter
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.extensions.collectLatest { list ->
                adapter.submitList(list)
                binding.sourcesEmpty.isVisible = list.isEmpty()
            }
        }
    }

    private fun openSearch(extension: ExtensionInfo) {
        val context = requireContext()
        val intent = Intent(context, com.example.yomu.ui.search.ExtensionSearchActivity::class.java).apply {
            putExtra(com.example.yomu.ui.search.ExtensionSearchActivity.EXTRA_EXTENSION_ID, extension.id)
        }
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 