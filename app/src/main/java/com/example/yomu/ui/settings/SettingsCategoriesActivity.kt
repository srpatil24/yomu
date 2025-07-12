package com.example.yomu.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.yomu.R
import com.example.yomu.databinding.ActivitySettingsCategoriesBinding
import com.example.yomu.databinding.ItemSettingsCategoryBinding

class SettingsCategoriesActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsCategoriesBinding
    private lateinit var adapter: SettingsCategoriesAdapter

    data class SettingsCategory(
        val icon: Int,
        val title: String,
        val description: String,
        val onClick: () -> Unit
    )

    private val settingsCategories = listOf(
        SettingsCategory(
            R.drawable.ic_palette_24,
            "Appearance",
            "Customize themes, fonts, and visual settings"
        ) {
            // Launch appearance settings
            startActivity(Intent(this, com.example.yomu.ui.settings.appearance.AppearanceActivity::class.java))
        },
        SettingsCategory(
            R.drawable.ic_library_books_24,
            "Library",
            "Manage library display and organization"
        ) {
            // TODO: Launch library settings
            launchPlaceholder("Library")
        },
        SettingsCategory(
            R.drawable.ic_menu_book_24,
            "Reader",
            "Configure reading experience and TTS"
        ) {
            // TODO: Launch reader settings
            launchPlaceholder("Reader")
        },
        SettingsCategory(
            R.drawable.ic_download_24,
            "Downloads",
            "Manage download settings and storage"
        ) {
            // Launch download settings
            startActivity(Intent(this, com.example.yomu.ui.settings.downloads.DownloadsSettingsActivity::class.java))
        },
        SettingsCategory(
            R.drawable.ic_explore_24,
            "Browse",
            "Configure source browsing and search"
        ) {
            // TODO: Launch browse settings
            launchPlaceholder("Browse")
        },
        SettingsCategory(
            R.drawable.ic_security_24,
            "Security and Privacy",
            "Manage privacy settings and data protection"
        ) {
            // TODO: Launch security settings
            launchPlaceholder("Security and Privacy")
        },
        SettingsCategory(
            R.drawable.ic_settings_24,
            "Advanced",
            "Advanced configuration and developer options"
        ) {
            // TODO: Launch advanced settings
            launchPlaceholder("Advanced")
        },
        SettingsCategory(
            R.drawable.ic_info_24,
            "About",
            "App information, version, and credits"
        ) {
            // TODO: Launch about page
            launchPlaceholder("About")
        }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsCategoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        // Title is already set in layout
    }

    private fun setupRecyclerView() {
        adapter = SettingsCategoriesAdapter(settingsCategories) { category ->
            category.onClick()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun launchPlaceholder(title: String) {
        startActivity(Intent(this, SettingsPlaceholderActivity::class.java).apply {
            putExtra(SettingsPlaceholderActivity.EXTRA_TITLE, title)
        })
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