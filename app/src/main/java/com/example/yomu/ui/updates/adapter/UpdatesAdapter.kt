package com.example.yomu.ui.updates.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.yomu.R
import com.example.yomu.data.entities.UpdateEntry
import com.example.yomu.databinding.ItemUpdateDateHeaderBinding
import com.example.yomu.databinding.ItemUpdateEntryBinding

sealed class UpdatesItem {
    data class DateHeader(val date: String) : UpdatesItem()
    data class Update(val updateEntry: UpdateEntry) : UpdatesItem()
}

class UpdatesAdapter(
    private val onChapterClick: (UpdateEntry) -> Unit,
    private val onDownloadClick: (UpdateEntry) -> Unit
) : ListAdapter<UpdatesItem, RecyclerView.ViewHolder>(UpdatesDiffCallback()) {

    companion object {
        private const val TYPE_DATE_HEADER = 0
        private const val TYPE_UPDATE_ENTRY = 1
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is UpdatesItem.DateHeader -> TYPE_DATE_HEADER
            is UpdatesItem.Update -> TYPE_UPDATE_ENTRY
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            TYPE_DATE_HEADER -> {
                val binding = ItemUpdateDateHeaderBinding.inflate(
                    LayoutInflater.from(parent.context), parent, false
                )
                DateHeaderViewHolder(binding)
            }
            TYPE_UPDATE_ENTRY -> {
                val binding = ItemUpdateEntryBinding.inflate(
                    LayoutInflater.from(parent.context), parent, false
                )
                UpdateEntryViewHolder(binding)
            }
            else -> throw IllegalArgumentException("Unknown view type: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is UpdatesItem.DateHeader -> (holder as DateHeaderViewHolder).bind(item.date)
            is UpdatesItem.Update -> (holder as UpdateEntryViewHolder).bind(item.updateEntry)
        }
    }

    inner class DateHeaderViewHolder(
        private val binding: ItemUpdateDateHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(date: String) {
            binding.dateText.text = date
        }
    }

    inner class UpdateEntryViewHolder(
        private val binding: ItemUpdateEntryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(updateEntry: UpdateEntry) {
            binding.apply {
                novelTitle.text = updateEntry.novelTitle
                chapterTitle.text = "Chapter ${updateEntry.chapterNumber}: ${updateEntry.chapterTitle}"

                // Load cover image
                Glide.with(coverImage.context)
                    .load(updateEntry.novelCoverUrl)
                    .diskCacheStrategy(DiskCacheStrategy.DATA)
                    .placeholder(R.drawable.ic_library_books_24)
                    .error(R.drawable.ic_library_books_24)
                    .into(coverImage)

                // Set click listeners
                root.setOnClickListener {
                    onChapterClick(updateEntry)
                }

                downloadButton.setOnClickListener {
                    onDownloadClick(updateEntry)
                }
            }
        }
    }

    class UpdatesDiffCallback : DiffUtil.ItemCallback<UpdatesItem>() {
        override fun areItemsTheSame(oldItem: UpdatesItem, newItem: UpdatesItem): Boolean {
            return when {
                oldItem is UpdatesItem.DateHeader && newItem is UpdatesItem.DateHeader ->
                    oldItem.date == newItem.date
                oldItem is UpdatesItem.Update && newItem is UpdatesItem.Update ->
                    oldItem.updateEntry.id == newItem.updateEntry.id
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: UpdatesItem, newItem: UpdatesItem): Boolean {
            return oldItem == newItem
        }
    }
}

// Extension function to convert grouped updates to adapter items
fun Map<String, List<UpdateEntry>>.toAdapterItems(): List<UpdatesItem> {
    val items = mutableListOf<UpdatesItem>()
    
    this.forEach { (date, updates) ->
        // Add date header
        items.add(UpdatesItem.DateHeader(date))
        
        // Add update entries for this date
        updates.forEach { update ->
            items.add(UpdatesItem.Update(update))
        }
    }
    
    return items
} 