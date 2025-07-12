package com.example.yomu.ui.settings.backup

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.yomu.R
import com.example.yomu.databinding.ActivityBackupBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class BackupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBackupBinding
    private var selectedBackupLocation: String = "Not set"
    private var selectedFrequency: String = "Off"

    private val backupLocationLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                // Get the path from the URI
                val path = getPathFromUri(uri)
                selectedBackupLocation = path ?: "Selected location"
                binding.backupLocationPath.text = selectedBackupLocation
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBackupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupClickListeners()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        // Title is already set in layout
    }

    private fun setupClickListeners() {
        // Backup location picker
        binding.backupLocationRow.setOnClickListener {
            openFolderPicker()
        }

        // Create backup button
        binding.createBackupButton.setOnClickListener {
            createBackup()
        }

        // Restore backup button
        binding.restoreBackupButton.setOnClickListener {
            restoreBackup()
        }

        // Automatic backup frequency
        binding.autoBackupRow.setOnClickListener {
            showFrequencyDialog()
        }
    }

    private fun openFolderPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        backupLocationLauncher.launch(intent)
    }

    private fun getPathFromUri(uri: Uri): String? {
        return try {
            // For document tree URIs, we can get the display name
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val displayNameIndex = cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (displayNameIndex != -1) {
                        cursor.getString(displayNameIndex)
                    } else {
                        uri.lastPathSegment
                    }
                } else {
                    uri.lastPathSegment
                }
            } ?: uri.lastPathSegment
        } catch (e: Exception) {
            uri.lastPathSegment
        }
    }

    private fun createBackup() {
        // TODO: Implement actual backup creation
        // For now, just show a success message
        com.google.android.material.snackbar.Snackbar.make(
            binding.root,
            "Backup created successfully",
            com.google.android.material.snackbar.Snackbar.LENGTH_SHORT
        ).show()
    }

    private fun restoreBackup() {
        // TODO: Implement actual backup restoration
        // For now, just show a success message
        com.google.android.material.snackbar.Snackbar.make(
            binding.root,
            "Backup restored successfully",
            com.google.android.material.snackbar.Snackbar.LENGTH_SHORT
        ).show()
    }

    private fun showFrequencyDialog() {
        val frequencies = arrayOf("Off", "Every 6 hours", "Every 12 hours", "Daily", "Every 2 days", "Weekly")
        val currentIndex = frequencies.indexOf(selectedFrequency)

        MaterialAlertDialogBuilder(this)
            .setTitle("Automatic Backup Frequency")
            .setSingleChoiceItems(frequencies, currentIndex) { dialog, which ->
                selectedFrequency = frequencies[which]
                binding.autoBackupFrequency.text = selectedFrequency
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