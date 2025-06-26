package com.example.yomu.ui.repositories

import android.os.Bundle
import android.text.InputType
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.yomu.databinding.ActivityRepositoriesBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import androidx.activity.viewModels

@AndroidEntryPoint
class RepositoriesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRepositoriesBinding

    private val viewModel: RepositoriesViewModel by viewModels()
    private lateinit var adapter: RepoListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRepositoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecycler()
        setupButtons()
        observeViewModel()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupRecycler() {
        adapter = RepoListAdapter()
        binding.repoRecycler.layoutManager = LinearLayoutManager(this)
        binding.repoRecycler.adapter = adapter
    }

    private fun setupButtons() {
        binding.addRepoButton.setOnClickListener {
            showAddRepoDialog()
        }

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshAll {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.repos.collectLatest { repos ->
                adapter.submitList(repos)
                binding.repoEmpty.isVisible = repos.isEmpty()
            }
        }

        lifecycleScope.launch {
            viewModel.isLoading.collectLatest { binding.swipeRefresh.isRefreshing = it }
        }
    }

    private fun showAddRepoDialog() {
        val input = TextInputEditText(this).apply {
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            hint = "https://github.com/user/repo"
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Add GitHub Repository")
            .setView(input)
            .setPositiveButton("Add") { d, _ ->
                val url = input.text?.toString()?.trim() ?: ""
                val regex = Regex("https://github.com/[^/]+/[^/]+/?")
                if (!regex.matches(url)) {
                    Toast.makeText(this, "Invalid GitHub repo URL", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                viewModel.addRepo(url, false,
                    onError = { msg -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show() },
                    onConflicts = { conflicts, retry ->
                        MaterialAlertDialogBuilder(this)
                            .setTitle("Conflict – overwrite?")
                            .setMessage("${conflicts.size} existing sources conflict. Overwrite?")
                            .setPositiveButton("Overwrite") { _, _ -> retry() }
                            .setNegativeButton("Cancel", null)
                            .show()
                    },
                    onSuccess = { Toast.makeText(this, "Repo added", Toast.LENGTH_SHORT).show() }
                )
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
} 