package com.example.yomu.ui.sources.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.data.entities.ExtensionInfo
import com.example.yomu.databinding.ItemExtensionBinding

class ExtensionAdapter(
    private val onToggleEnabled: (ExtensionInfo) -> Unit,
    private val onExtensionClick: (ExtensionInfo) -> Unit
) : ListAdapter<ExtensionInfo, ExtensionAdapter.ExtensionViewHolder>(DiffCallback) {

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
        fun bind(info: ExtensionInfo) {
            binding.extensionName.text = info.name
            binding.extensionVersion.text = "v${'$'}{info.version}"
            binding.extensionAuthor.text = info.author
            binding.extensionSwitch.isChecked = info.isEnabled
            binding.extensionSwitch.setOnCheckedChangeListener { _, _ ->
                onToggleEnabled(info)
            }

            // Open search on click anywhere except the switch
            binding.root.setOnClickListener {
                onExtensionClick(info)
            }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<ExtensionInfo>() {
        override fun areItemsTheSame(oldItem: ExtensionInfo, newItem: ExtensionInfo): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: ExtensionInfo, newItem: ExtensionInfo): Boolean = oldItem == newItem
    }
} 