package com.example.yomu.ui.repositories

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import com.example.yomu.databinding.ActivityRepositoriesBinding
import com.example.yomu.extensions.ExtensionManager
import com.example.yomu.ui.sources.adapter.ExtensionAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RepositoriesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRepositoriesBinding

    @Inject
    lateinit var extensionManager: ExtensionManager

    private lateinit var adapter: ExtensionAdapter

    private val openJsonLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { handleJsonFile(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRepositoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecycler()
        setupButtons()
        observeExtensions()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupRecycler() {
        adapter = ExtensionAdapter(
            onToggleEnabled = { ext -> lifecycleScope.launch { extensionManager.toggleExtensionStatus(ext.id, !ext.isActive) } },
            onExtensionClick = { /* no-op for now */ }
        )
        binding.repoRecycler.layoutManager = LinearLayoutManager(this)
        binding.repoRecycler.adapter = adapter

        // Swipe to delete extension
        val touchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(recyclerView: androidx.recyclerview.widget.RecyclerView, viewHolder: androidx.recyclerview.widget.RecyclerView.ViewHolder, target: androidx.recyclerview.widget.RecyclerView.ViewHolder): Boolean = false

            override fun onSwiped(viewHolder: androidx.recyclerview.widget.RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                val ext = adapter.currentList.getOrNull(position)
                if (ext != null) {
                    lifecycleScope.launch {
                        extensionManager.uninstallExtension(ext.id)
                        Toast.makeText(this@RepositoriesActivity, "Extension removed", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
        touchHelper.attachToRecyclerView(binding.repoRecycler)
    }

    private fun setupButtons() {
        binding.addRepoButton.setOnClickListener {
            Toast.makeText(this, "Add repo not implemented yet", Toast.LENGTH_SHORT).show()
        }
        binding.addFileButton.setOnClickListener {
            // Launch file picker for JSON
            openJsonLauncher.launch(arrayOf("application/json", "text/plain"))
        }
    }

    private fun observeExtensions() {
        lifecycleScope.launch {
            extensionManager.getExtensionInfo().collectLatest { list ->
                adapter.submitList(list)
                binding.repoEmpty.isVisible = list.isEmpty()
            }
        }
    }

    private fun handleJsonFile(uri: Uri) {
        lifecycleScope.launch {
            try {
                val jsonContent = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (jsonContent.isNullOrBlank()) {
                    Toast.makeText(this@RepositoriesActivity, "Failed to read file", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val result = extensionManager.installExtension(jsonContent.trim())
                if (result.isSuccess) {
                    Toast.makeText(this@RepositoriesActivity, "Extension installed", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@RepositoriesActivity, result.exceptionOrNull()?.message ?: "Install failed", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@RepositoriesActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
} 