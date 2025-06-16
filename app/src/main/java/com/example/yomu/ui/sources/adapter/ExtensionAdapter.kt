package com.example.yomu.ui.sources.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.data.entities.Extension
import com.example.yomu.databinding.ItemExtensionBinding

class ExtensionAdapter(
    private val onToggleEnabled: (Extension) -> Unit,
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
            binding.extensionSwitch.isChecked = extension.isActive
            binding.extensionSwitch.setOnCheckedChangeListener { _, _ ->
                onToggleEnabled(extension)
            }

            // Open search on click anywhere except the switch
            binding.root.setOnClickListener {
                onExtensionClick(extension)
            }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<Extension>() {
        override fun areItemsTheSame(oldItem: Extension, newItem: Extension): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Extension, newItem: Extension): Boolean = oldItem == newItem
    }
} 