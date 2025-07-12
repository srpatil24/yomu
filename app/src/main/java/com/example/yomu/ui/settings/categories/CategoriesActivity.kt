package com.example.yomu.ui.settings.categories

import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.yomu.R
import com.example.yomu.databinding.ActivityCategoriesBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText

class CategoriesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCategoriesBinding
    private lateinit var adapter: CategoriesAdapter
    private val categories = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupSortButton()
        setupAddButton()
        loadCategories()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        // Title is already set in layout
    }

    private fun setupRecyclerView() {
        adapter = CategoriesAdapter(categories) { category ->
            // TODO: Handle category selection
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun setupSortButton() {
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_sort -> {
                    showSortDialog()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupAddButton() {
        binding.fabAdd.setOnClickListener {
            showAddCategoryDialog()
        }
    }

    private fun showSortDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Sort Categories")
            .setMessage("Would you like to sort the categories alphabetically?")
            .setPositiveButton("OK") { dialog, _ ->
                sortCategoriesAlphabetically()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun showAddCategoryDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_category, null)
        val editText = dialogView.findViewById<TextInputEditText>(R.id.editTextCategoryName)
        val addButton = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.buttonAdd)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Add Category")
            .setView(dialogView)
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        // Disable add button initially
        addButton.isEnabled = false

        editText.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                addButton.isEnabled = !s.isNullOrBlank()
            }
        })

        addButton.setOnClickListener {
            val categoryName = editText.text.toString().trim()
            if (categoryName.isNotEmpty()) {
                addCategory(categoryName)
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun sortCategoriesAlphabetically() {
        categories.sort()
        adapter.notifyDataSetChanged()
    }

    private fun addCategory(name: String) {
        categories.add(name)
        adapter.notifyItemInserted(categories.size - 1)
        // TODO: Save to database
    }

    private fun loadCategories() {
        // TODO: Load from database - for now, start with empty list
        // categories.addAll(listOf("Favorites", "Currently Reading", "Completed", "On Hold", "Dropped"))
        adapter.notifyDataSetChanged()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
} 