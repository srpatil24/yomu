package com.example.yomu.ui.settings.downloads

import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import com.example.yomu.R
import com.example.yomu.databinding.ActivityDownloadsSettingsBinding
import com.example.yomu.databinding.ItemDownloadsSettingsToggleBinding
import com.example.yomu.databinding.ItemDownloadsSettingsOptionBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class DownloadsSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDownloadsSettingsBinding
    private var currentAutoDownloadOption: String = "Current"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDownloadsSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupToggleSettings()
        setupOptionSettings()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        // Title is already set in layout
    }

    private fun setupToggleSettings() {
        // Only on Wi-Fi toggle
        setupToggle(
            binding.toggleOnlyWifi,
            "Only on Wi-Fi",
            "Download only when connected to Wi-Fi",
            false
        ) { isEnabled ->
            // TODO: Save preference
        }

        // Download new chapters toggle
        setupToggle(
            binding.toggleDownloadNewChapters,
            "Download new chapters",
            "Automatically download new chapters",
            false
        ) { isEnabled ->
            // TODO: Save preference
        }

        // Download Library toggle
        setupToggle(
            binding.toggleDownloadLibrary,
            "Download Library",
            "Download all library chapters",
            false
        ) { isEnabled ->
            // TODO: Save preference
        }

        // After manually marked as read toggle
        setupToggle(
            binding.toggleDeleteAfterRead,
            "After manually marked as read",
            "Delete chapters after marking as read",
            false
        ) { isEnabled ->
            // TODO: Save preference
        }

        // After reading automatically delete toggle
        setupToggle(
            binding.toggleAutoDelete,
            "After reading automatically delete",
            "Automatically delete chapters after reading",
            false
        ) { isEnabled ->
            // TODO: Save preference
        }
    }

    private fun setupOptionSettings() {
        // Auto download while reading option
        setupOption(
            binding.optionAutoDownloadWhileReading,
            "Auto download while reading",
            currentAutoDownloadOption
        ) {
            showAutoDownloadDialog()
        }
    }

    private fun setupToggle(
        binding: ItemDownloadsSettingsToggleBinding,
        title: String,
        description: String,
        defaultValue: Boolean,
        onToggle: (Boolean) -> Unit
    ) {
        binding.title.text = title
        binding.description.text = description
        binding.toggle.isChecked = defaultValue
        binding.toggle.setOnCheckedChangeListener { _, isChecked ->
            onToggle(isChecked)
        }
    }

    private fun setupOption(
        binding: ItemDownloadsSettingsOptionBinding,
        title: String,
        currentValue: String,
        onClick: () -> Unit
    ) {
        binding.title.text = title
        binding.currentValue.text = currentValue
        binding.root.setOnClickListener { onClick() }
    }

    private fun showAutoDownloadDialog() {
        val options = arrayOf(
            "Disabled",
            "Current",
            "Next 2 chapters",
            "Next 3 chapters",
            "Next 5 chapters",
            "Next 10 chapters"
        )
        
        val currentIndex = options.indexOf(currentAutoDownloadOption)

        MaterialAlertDialogBuilder(this)
            .setTitle("Auto download while reading")
            .setSingleChoiceItems(options, currentIndex) { dialog, which ->
                currentAutoDownloadOption = options[which]
                binding.optionAutoDownloadWhileReading.currentValue.text = currentAutoDownloadOption
                // TODO: Save preference
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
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
