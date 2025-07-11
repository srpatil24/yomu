package com.example.yomu.ui.sources

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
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
import com.example.yomu.databinding.FragmentSourcesBinding
import dagger.hilt.android.AndroidEntryPoint
import com.example.yomu.ui.sources.adapter.ExtensionAdapter
import com.example.yomu.data.entities.Extension
import com.example.yomu.util.AppModeManager
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SourcesFragment : Fragment() {

    private var _binding: FragmentSourcesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SourcesViewModel by viewModels()

    private lateinit var adapter: ExtensionAdapter
    private var isSearchMode = false

    @Inject
    lateinit var appModeManager: AppModeManager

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

        setupToolbars()
        setupRecyclerView()
        setupSwipeRefresh()
        observeViewModel()
    }

    private fun setupToolbars() {
        // Search button click
        binding.btnSearch.setOnClickListener {
            enterSearchMode()
        }

        // Global search button click (placeholder for now)
        binding.btnGlobalSearch.setOnClickListener {
            Toast.makeText(requireContext(), "Global search coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Search toolbar back button
        binding.searchToolbar.setNavigationOnClickListener {
            exitSearchMode()
        }

        setupSearchEditText()
    }

    private fun setupSearchEditText() {
        // Real-time search as user types
        binding.searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                viewModel.searchSources(query)
            }
        })

        // Also handle Enter key
        binding.searchEditText.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN) {
                binding.searchEditText.clearFocus()
                // Hide keyboard
                val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.hideSoftInputFromWindow(binding.searchEditText.windowToken, 0)
                true
            } else {
                false
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = ExtensionAdapter(
            onDeleteRequested = { extension -> confirmDeleteExtension(extension) },
            onExtensionClick = { extension -> openSearch(extension) },
            onPinToggle = { extension, isPinned -> viewModel.togglePin(extension, isPinned) }
        )
        binding.sourcesRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.sourcesRecycler.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshSources()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.extensions.collect { list ->
                        adapter.submitList(list)
                        binding.emptyView.isVisible = list.isEmpty()
                    }
                }
                launch {
                    viewModel.isLoading.collect { loading ->
                        binding.swipeRefresh.isRefreshing = loading
                    }
                }
            }
        }
    }

    private fun enterSearchMode() {
        isSearchMode = true
        binding.toolbar.visibility = View.GONE
        binding.searchToolbar.visibility = View.VISIBLE
        
        // Request focus and show keyboard
        binding.searchEditText.requestFocus()
        binding.searchEditText.postDelayed({
            val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.showSoftInput(binding.searchEditText, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
        }, 100)
    }

    private fun exitSearchMode() {
        isSearchMode = false
        binding.toolbar.visibility = View.VISIBLE
        binding.searchToolbar.visibility = View.GONE
        binding.searchEditText.text.clear()
        binding.searchEditText.clearFocus()
        
        // Hide keyboard
        val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchEditText.windowToken, 0)
        
        // Clear search and show all sources
        viewModel.searchSources("")
    }

    private fun openSearch(extension: Extension) {
        // Check if in offline mode
        if (!appModeManager.isNetworkAllowed()) {
            Toast.makeText(requireContext(), "Source search is not available in offline mode", Toast.LENGTH_LONG).show()
            return
        }
        
        val context = requireContext()
        val intent = Intent(context, com.example.yomu.ui.search.ExtensionSearchActivity::class.java).apply {
            putExtra(com.example.yomu.ui.search.ExtensionSearchActivity.EXTRA_EXTENSION_ID, extension.id)
        }
        startActivity(intent)
    }

    private fun confirmDeleteExtension(extension: Extension) {
        val checkbox = android.widget.CheckBox(requireContext()).apply {
            text = "Delete library entries linked to this source"
        }
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete ${extension.name}?")
            .setMessage("This will remove the extension. Optionally delete novels that belong to it.")
            .setView(checkbox)
            .setPositiveButton("Delete") { _, _ ->
                val deleteLib = checkbox.isChecked
                viewModel.deleteExtension(extension.id, deleteLib) { success, error ->
                    if (success) {
                        Toast.makeText(requireContext(), "Deleted", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), error ?: "Failed", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 