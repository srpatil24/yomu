package com.example.yomu.ui.sources.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.data.entities.Extension
import com.example.yomu.databinding.ItemSourceBinding
import com.example.yomu.databinding.ItemSourceSectionBinding
import com.example.yomu.ui.sources.models.SourceItem
import com.example.yomu.util.SourceIconUtil
import android.widget.PopupMenu

class ExtensionAdapter(
    private val onDeleteRequested: (Extension) -> Unit,
    private val onExtensionClick: (Extension) -> Unit,
    private val onPinToggle: (Extension, Boolean) -> Unit
) : ListAdapter<SourceItem, RecyclerView.ViewHolder>(DiffCallback) {

    companion object {
        private const val TYPE_SECTION = 0
        private const val TYPE_SOURCE = 1

        val DiffCallback = object : DiffUtil.ItemCallback<SourceItem>() {
            override fun areItemsTheSame(oldItem: SourceItem, newItem: SourceItem): Boolean {
                return when {
                    oldItem is SourceItem.SectionHeader && newItem is SourceItem.SectionHeader ->
                        oldItem.title == newItem.title
                    oldItem is SourceItem.SourceEntry && newItem is SourceItem.SourceEntry ->
                        oldItem.extension.id == newItem.extension.id
                    else -> false
                }
            }

            override fun areContentsTheSame(oldItem: SourceItem, newItem: SourceItem): Boolean {
                return oldItem == newItem
            }
        }
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is SourceItem.SectionHeader -> TYPE_SECTION
            is SourceItem.SourceEntry -> TYPE_SOURCE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            TYPE_SECTION -> {
                val binding = ItemSourceSectionBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
                SectionViewHolder(binding)
            }
            TYPE_SOURCE -> {
                val binding = ItemSourceBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
                SourceViewHolder(binding)
            }
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is SourceItem.SectionHeader -> (holder as SectionViewHolder).bind(item)
            is SourceItem.SourceEntry -> (holder as SourceViewHolder).bind(item)
        }
    }

    inner class SectionViewHolder(
        private val binding: ItemSourceSectionBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(section: SourceItem.SectionHeader) {
            binding.sectionTitle.text = section.title
        }
    }

    inner class SourceViewHolder(
        private val binding: ItemSourceBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(sourceEntry: SourceItem.SourceEntry) {
            val extension = sourceEntry.extension
            val isPinned = sourceEntry.isPinned

            binding.sourceName.text = extension.name
            binding.sourceLanguage.text = getLanguageName(extension.lang)

            // Load source icon
            val dummyNovel = com.example.yomu.data.entities.Novel(
                id = "tmp_${extension.id}",
                title = extension.name,
                author = "",
                sourceId = extension.id,
                url = extension.sourceUrl,
                description = "",
                coverUrl = ""
            )
            SourceIconUtil.loadSourceIcon(binding.sourceIcon, dummyNovel)

            // Update pin button appearance
            updatePinButton(isPinned)

            // Root click opens search
            binding.root.setOnClickListener { onExtensionClick(extension) }

            // Pin button click
            binding.sourcePinButton.setOnClickListener {
                onPinToggle(extension, !isPinned)
            }

            // Settings button click opens popup
            binding.sourceSettings.setOnClickListener { v ->
                showOptions(v, extension)
            }
        }

        private fun updatePinButton(isPinned: Boolean) {
            if (isPinned) {
                binding.sourcePinButton.setImageResource(com.example.yomu.R.drawable.ic_keep_24)
                binding.sourcePinButton.imageTintList = androidx.core.content.ContextCompat.getColorStateList(
                    binding.root.context, 
                    com.example.yomu.R.color.pin_active
                )
            } else {
                binding.sourcePinButton.setImageResource(com.example.yomu.R.drawable.ic_keep_outline_24)
                binding.sourcePinButton.imageTintList = androidx.core.content.ContextCompat.getColorStateList(
                    binding.root.context, 
                    com.example.yomu.R.color.pin_inactive
                )
            }
        }

        private fun getLanguageName(langCode: String): String {
            return when (langCode.lowercase()) {
                "en" -> "English"
                "jp", "ja" -> "Japanese"
                "cn", "zh" -> "Chinese"
                "kr", "ko" -> "Korean"
                "es" -> "Spanish"
                "fr" -> "French"
                "de" -> "German"
                "it" -> "Italian"
                "pt" -> "Portuguese"
                "ru" -> "Russian"
                else -> langCode.uppercase()
            }
        }

        private fun showOptions(anchor: android.view.View, extension: Extension) {
            val context = anchor.context
            val popup = PopupMenu(context, anchor)
            popup.menu.apply {
                add(0, 0, 0, "Info")
                add(0, 1, 1, "Delete")
            }
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    0 -> {
                        val info = "URL: ${extension.sourceUrl}\nLanguage: ${getLanguageName(extension.lang)}\nVersion: ${extension.version}"
                        androidx.appcompat.app.AlertDialog.Builder(context)
                            .setTitle(extension.name)
                            .setMessage(info)
                            .setPositiveButton(android.R.string.ok, null)
                            .show()
                        true
                    }
                    1 -> {
                        onDeleteRequested(extension)
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }
} 