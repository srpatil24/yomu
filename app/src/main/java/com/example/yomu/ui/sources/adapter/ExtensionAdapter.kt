package com.example.yomu.ui.sources.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.data.entities.Extension
import com.example.yomu.databinding.ItemSourceBinding
import com.example.yomu.util.SourceIconUtil
import android.widget.PopupMenu

class ExtensionAdapter(
    private val onDeleteRequested: (Extension) -> Unit,
    private val onExtensionClick: (Extension) -> Unit
) : ListAdapter<Extension, ExtensionAdapter.ExtensionViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExtensionViewHolder {
        val binding = ItemSourceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ExtensionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ExtensionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ExtensionViewHolder(
        private val binding: ItemSourceBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(extension: Extension) {
            binding.sourceName.text = extension.name
            binding.sourceVersion.text = "v${extension.version}"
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

            // Root click opens search
            binding.root.setOnClickListener { onExtensionClick(extension) }

            // Settings button click opens popup
            binding.sourceSettings.setOnClickListener { v ->
                showOptions(v, extension)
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

    companion object DiffCallback : DiffUtil.ItemCallback<Extension>() {
        override fun areItemsTheSame(oldItem: Extension, newItem: Extension): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Extension, newItem: Extension): Boolean = oldItem == newItem
    }
} 