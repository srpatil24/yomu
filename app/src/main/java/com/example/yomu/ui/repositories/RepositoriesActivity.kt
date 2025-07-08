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
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import android.view.LayoutInflater
import android.view.View
import com.example.yomu.R
import com.example.yomu.extensions.ExtensionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import com.google.android.material.button.MaterialButton
import android.content.Intent
import android.widget.CheckBox
import com.example.yomu.repository.NovelRepository

@AndroidEntryPoint
class RepositoriesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRepositoriesBinding

    private val viewModel: RepositoriesViewModel by viewModels()
    @Inject lateinit var novelRepository: NovelRepository

    private lateinit var adapter: RepoListAdapter

    @Inject
    lateinit var extensionManager: ExtensionManager

    private lateinit var openJsonLauncher: androidx.activity.result.ActivityResultLauncher<Array<String>>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRepositoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecycler()
        setupFab()
        setupFileChooser()
        observeViewModel()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.toolbar.setOnMenuItemClickListener {
            if (it.itemId == R.id.action_info) {
                showInfoDialog(); true
            } else false
        }
    }

    private fun setupRecycler() {
        adapter = RepoListAdapter(onDeleteRepo = { repo, deleteSources -> confirmRepoDelete(repo, deleteSources) })
        binding.repoRecycler.layoutManager = LinearLayoutManager(this)
        binding.repoRecycler.adapter = adapter
    }

    private fun setupFab() {
        binding.addFab.setOnClickListener { showAddDialog() }

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshAll {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setupFileChooser() {
        openJsonLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            lifecycleScope.launch {
                try {
                    val json = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    } ?: ""
                    val result = extensionManager.installExtension(json.trim())
                    if (result.isSuccess) {
                        Toast.makeText(this@RepositoriesActivity, "Extension imported", Toast.LENGTH_SHORT).show()
                        val id = result.getOrNull()!!.id
                        viewModel.addLocalExtension(id)
                    } else {
                        Toast.makeText(this@RepositoriesActivity, result.exceptionOrNull()?.message ?: "Error", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@RepositoriesActivity, e.message ?: "Error", Toast.LENGTH_LONG).show()
                }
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

    private fun showAddDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_repository, null)

        val nameInput = dialogView.findViewById<TextInputEditText>(R.id.nameInput)
        val urlInput = dialogView.findViewById<TextInputEditText>(R.id.urlInput)
        val importBtn = dialogView.findViewById<MaterialButton>(R.id.importJsonBtn)

        val alert = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .create()

        dialogView.findViewById<MaterialButton>(R.id.cancelBtn).setOnClickListener { alert.dismiss() }
        dialogView.findViewById<MaterialButton>(R.id.okBtn).setOnClickListener {
            val name = nameInput.text?.toString()?.trim() ?: ""
            val url = urlInput.text?.toString()?.trim() ?: ""
            val regex = Regex("https://github.com/[^/]+/[^/]+/?")
            if (name.isEmpty()) {
                Toast.makeText(this, "Name required", Toast.LENGTH_LONG).show(); return@setOnClickListener
            }
            if (!regex.matches(url)) {
                Toast.makeText(this, "Invalid GitHub repo URL", Toast.LENGTH_LONG).show(); return@setOnClickListener
            }
            viewModel.addRepo(url, false,
                onError = { msg -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show() },
                onConflicts = { conflicts, retry ->
                    MaterialAlertDialogBuilder(this)
                        .setTitle(getString(R.string.dialog_conflict_title))
                        .setMessage("${conflicts.size} ${getString(R.string.dialog_conflict_message)}")
                        .setPositiveButton("Overwrite") { _, _ -> retry() }
                        .setNegativeButton("Cancel", null)
                        .show()
                },
                onSuccess = { Toast.makeText(this, "Repo added", Toast.LENGTH_SHORT).show() }
            )
            alert.dismiss()
        }

        importBtn.setOnClickListener {
            openJsonLauncher.launch(arrayOf("application/json"))
            alert.dismiss()
        }

        alert.show()
    }

    private fun confirmRepoDelete(repo: com.example.yomu.data.entities.TrackedRepo, deleteSources: Boolean) {
        val checkbox = android.widget.CheckBox(this).apply {
            text = "Delete library entries"
            isChecked = false
        }
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Delete repository?")
            .setView(checkbox)
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteRepo(repo, deleteSources, checkbox.isChecked, novelRepository, extensionManager)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showInfoDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.repositories_info)
            .setMessage(R.string.dialog_privacy_info)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }
} 