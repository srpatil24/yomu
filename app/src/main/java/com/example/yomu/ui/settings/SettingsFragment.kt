package com.example.yomu.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.yomu.R
import com.example.yomu.databinding.FragmentSettingsBinding
import com.example.yomu.ui.settings.appearance.AppearanceActivity
import com.example.yomu.databinding.ItemSettingsCategoryBinding

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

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

        setupRow(binding.categoryDownloads, R.drawable.ic_download_24, "Download Queue") {
            startActivity(Intent(requireContext(), com.example.yomu.ui.download.DownloadQueueActivity::class.java))
        }

        setupRow(binding.categoryBackup, R.drawable.ic_download_done_24, getString(R.string.backup)) {
            launchPlaceholder(getString(R.string.backup))
        }

        setupRow(binding.categoryRepositories, R.drawable.ic_explore_24, getString(R.string.title_repositories)) {
            startActivity(Intent(requireContext(), com.example.yomu.ui.repositories.RepositoriesActivity::class.java))
        }

        setupRow(binding.categoryCategories, R.drawable.ic_library_books_24, getString(R.string.categories)) {
            launchPlaceholder(getString(R.string.categories))
        }

        setupRow(binding.categoryStyles, R.drawable.ic_filter_list_24, getString(R.string.styles)) {
            launchPlaceholder(getString(R.string.styles))
        }

        setupRow(binding.categoryAnalytics, R.drawable.ic_dashboard_black_24dp, getString(R.string.analytics)) {
            launchPlaceholder(getString(R.string.analytics))
        }

        setupRow(binding.categoryAppearance, R.drawable.ic_text_increase, getString(R.string.appearance)) {
            startActivity(Intent(requireContext(), AppearanceActivity::class.java))
        }

        setupRow(binding.categoryAdvanced, R.drawable.ic_settings_24, getString(R.string.advanced)) {
            launchPlaceholder(getString(R.string.advanced))
        }

        setupRow(binding.categoryAbout, R.drawable.ic_share_24, getString(R.string.about)) {
            launchPlaceholder(getString(R.string.about))
        }
    }

    private fun setupRow(binding: ItemSettingsCategoryBinding, iconRes: Int, title: String, onClick: () -> Unit) {
        binding.icon.setImageResource(iconRes)
        binding.title.text = title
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