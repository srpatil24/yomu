package com.example.yomu.ui.sources.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.data.entities.Extension
import com.example.yomu.databinding.ItemExtensionBinding
import com.bumptech.glide.Glide
import com.example.yomu.util.SourceIconUtil
import com.example.yomu.R
import android.widget.PopupMenu

class ExtensionAdapter(
    private val onDeleteRequested: (Extension) -> Unit,
    private val onExtensionClick: (Extension) -> Unit
) : ListAdapter<Extension, ExtensionAdapter.ExtensionViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExtensionViewHolder {
        val binding = ItemExtensionBinding.inflate(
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
        private val binding: ItemExtensionBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(extension: Extension) {
            binding.extensionName.text = extension.name
            binding.extensionVersion.text = "v${extension.version}"

            // Load (and cache) favicon locally for offline support
            val dummyNovel = com.example.yomu.data.entities.Novel(
                id = "tmp_${extension.id}",
                title = extension.name,
                author = "",
                sourceId = extension.id,
                url = extension.sourceUrl,
                description = "",
                coverUrl = ""
            )
            SourceIconUtil.loadSourceIcon(binding.extensionIcon, dummyNovel)

            // Root click opens search
            binding.root.setOnClickListener { onExtensionClick(extension) }

            // Gear icon click opens popup
            binding.extensionOptions.setOnClickListener { v ->
                showOptions(v, extension)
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
                        val info = "URL: ${extension.sourceUrl}"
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