package com.example.yomu.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.example.yomu.R
import com.example.yomu.databinding.FragmentSettingsBinding
import com.example.yomu.ui.settings.appearance.AppearanceActivity
import com.example.yomu.databinding.ItemSettingsCategoryBinding
import com.example.yomu.databinding.ItemSettingsToggleBinding
import com.example.yomu.util.AppModeManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var appModeManager: AppModeManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup toggle options
        setupToggle(binding.toggleOfflineMode, R.drawable.portable_wifi_off_24px, "Offline mode", "Uses only downloads") { isEnabled ->
            appModeManager.setOfflineMode(isEnabled)
        }

        setupToggle(binding.toggleIncognitoMode, R.drawable.domino_mask_24px, "Incognito mode", "Pause history") { isEnabled ->
            appModeManager.setIncognitoMode(isEnabled)
        }

        // Setup category rows
        setupRow(binding.categoryDownloads, R.drawable.ic_download_24, "Download Queue") {
            startActivity(Intent(requireContext(), com.example.yomu.ui.download.DownloadQueueActivity::class.java))
        }

        setupRow(binding.categoryRepositories, R.drawable.ic_explore_24, getString(R.string.title_repositories)) {
            startActivity(Intent(requireContext(), com.example.yomu.ui.repositories.RepositoriesActivity::class.java))
        }

        setupRow(binding.categoryBackup, R.drawable.archive_24px, getString(R.string.backup)) {
            startActivity(Intent(requireContext(), com.example.yomu.ui.settings.backup.BackupActivity::class.java))
        }

        setupRow(binding.categoryAnalytics, R.drawable.area_chart_24px, getString(R.string.analytics)) {
            launchPlaceholder(getString(R.string.analytics))
        }

        setupRow(binding.categoryCategories, R.drawable.ic_library_books_24, getString(R.string.categories)) {
            startActivity(Intent(requireContext(), com.example.yomu.ui.settings.categories.CategoriesActivity::class.java))
        }

        setupRow(binding.categoryAdvanced, R.drawable.ic_settings_24, "Settings") {
            startActivity(Intent(requireContext(), com.example.yomu.ui.settings.SettingsCategoriesActivity::class.java))
        }

        setupRow(binding.categoryAbout, R.drawable.ic_share_24, getString(R.string.about)) {
            launchPlaceholder(getString(R.string.about))
        }

        // Observe mode changes to update UI
        observeModeChanges()
    }

    private fun observeModeChanges() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    appModeManager.isOfflineMode.collect { isOffline ->
                        binding.toggleOfflineMode.toggle.isChecked = isOffline
                    }
                }
                
                launch {
                    appModeManager.isIncognitoMode.collect { isIncognito ->
                        binding.toggleIncognitoMode.toggle.isChecked = isIncognito
                    }
                }
            }
        }
    }

    private fun setupToggle(binding: ItemSettingsToggleBinding, iconRes: Int, title: String, description: String, onToggle: (Boolean) -> Unit) {
        binding.icon.setImageResource(iconRes)
        binding.title.text = title
        binding.description.text = description
        binding.toggle.setOnCheckedChangeListener { button, isChecked ->
            if (button.isPressed) {
                onToggle(isChecked)
            }
        }
    }

    private fun setupRow(binding: ItemSettingsCategoryBinding, iconRes: Int, title: String, onClick: () -> Unit) {
        binding.icon.setImageResource(iconRes)
        binding.title.text = title
        binding.description.visibility = View.GONE // Hide description for regular rows
        binding.root.setOnClickListener { onClick() }
    }

    private fun setupRow(binding: ItemSettingsCategoryBinding, iconRes: Int, title: String, description: String, onClick: () -> Unit) {
        binding.icon.setImageResource(iconRes)
        binding.title.text = title
        binding.description.text = description
        binding.description.visibility = View.VISIBLE
        binding.root.setOnClickListener { onClick() }
    }

    private fun launchPlaceholder(title: String) {
        startActivity(Intent(requireContext(), SettingsPlaceholderActivity::class.java).apply {
            putExtra(SettingsPlaceholderActivity.EXTRA_TITLE, title)
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 