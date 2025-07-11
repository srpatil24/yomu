package com.example.yomu.ui.updates.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.yomu.R
import com.example.yomu.data.entities.UpdateEntry
import com.example.yomu.databinding.ItemUpdateDateHeaderBinding
import com.example.yomu.databinding.ItemUpdateEntryBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

sealed class UpdatesListItem {
    data class DateHeader(val date: String) : UpdatesListItem()
    data class UpdateEntryItem(val updateEntry: UpdateEntry) : UpdatesListItem()
}

class UpdatesAdapter(
    private val onCoverClick: (UpdateEntry) -> Unit,
    private val onTextClick: (UpdateEntry) -> Unit,
    private val onDownloadClick: (UpdateEntry) -> Unit,
    private val onDeleteDownloadClick: (UpdateEntry) -> Unit,
    private val isChapterDownloaded: suspend (String) -> Boolean
) : ListAdapter<UpdatesListItem, RecyclerView.ViewHolder>(UpdatesDiffCallback()) {

    // Track chapters currently being downloaded
    private val downloadingChapters = mutableSetOf<String>()

    companion object {
        const val TYPE_DATE_HEADER = 0
        const val TYPE_UPDATE_ENTRY = 1
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is UpdatesListItem.DateHeader -> TYPE_DATE_HEADER
            is UpdatesListItem.UpdateEntryItem -> TYPE_UPDATE_ENTRY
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
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is DateHeaderViewHolder -> {
                val item = getItem(position) as UpdatesListItem.DateHeader
                holder.bind(item.date)
            }
            is UpdateEntryViewHolder -> {
                val item = getItem(position) as UpdatesListItem.UpdateEntryItem
                holder.bind(item.updateEntry)
            }
        }
    }

    fun setDownloadInProgress(chapterId: String, inProgress: Boolean) {
        if (inProgress) {
            downloadingChapters.add(chapterId)
        } else {
            downloadingChapters.remove(chapterId)
        }
        // Refresh the specific item if it's visible
        for (i in 0 until itemCount) {
            val item = getItem(i)
            if (item is UpdatesListItem.UpdateEntryItem && item.updateEntry.chapterId == chapterId) {
                notifyItemChanged(i)
                break
            }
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
                chapterTitle.text = updateEntry.chapterTitle

                // Load cover image
                Glide.with(coverImage.context)
                    .load(updateEntry.novelCoverUrl)
                    .placeholder(R.drawable.ic_library_books_24)
                    .error(R.drawable.ic_library_books_24)
                    .into(coverImage)

                // Set up cover click
                coverContainer.setOnClickListener {
                    onCoverClick(updateEntry)
                }

                // Set up text click
                textContainer.setOnClickListener {
                    onTextClick(updateEntry)
                }

                // Check download status and set up download button
                setupDownloadButton(updateEntry)
            }
        }

        private fun setupDownloadButton(updateEntry: UpdateEntry) {
            binding.apply {
                val isDownloading = downloadingChapters.contains(updateEntry.chapterId)
                
                if (isDownloading) {
                    // Show progress indicator
                    downloadProgress.visibility = View.VISIBLE
                    downloadButton.visibility = View.GONE
                } else {
                    // Check if chapter is downloaded
                    CoroutineScope(Dispatchers.Main).launch {
                        val isDownloaded = isChapterDownloaded(updateEntry.chapterId)
                        
                        downloadProgress.visibility = View.GONE
                        downloadButton.visibility = View.VISIBLE
                        
                        if (isDownloaded) {
                            // Show download done icon for downloaded chapters
                            downloadButton.setImageResource(R.drawable.ic_download_done_24)
                            downloadButton.setOnClickListener {
                                onDeleteDownloadClick(updateEntry)
                            }
                        } else {
                            // Show download icon for non-downloaded chapters
                            downloadButton.setImageResource(R.drawable.ic_download_24)
                            downloadButton.setOnClickListener {
                                onDownloadClick(updateEntry)
                            }
                        }
                    }
                }
            }
        }
    }

    class UpdatesDiffCallback : DiffUtil.ItemCallback<UpdatesListItem>() {
        override fun areItemsTheSame(oldItem: UpdatesListItem, newItem: UpdatesListItem): Boolean {
            return when {
                oldItem is UpdatesListItem.DateHeader && newItem is UpdatesListItem.DateHeader ->
                    oldItem.date == newItem.date
                oldItem is UpdatesListItem.UpdateEntryItem && newItem is UpdatesListItem.UpdateEntryItem ->
                    oldItem.updateEntry.id == newItem.updateEntry.id
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: UpdatesListItem, newItem: UpdatesListItem): Boolean {
            return oldItem == newItem
        }
    }
}

// Extension function to convert grouped updates to adapter items
fun Map<String, List<UpdateEntry>>.toAdapterItems(): List<UpdatesListItem> {
    val items = mutableListOf<UpdatesListItem>()
    
    this.forEach { (date, updates) ->
        // Add date header
        items.add(UpdatesListItem.DateHeader(date))
        
        // Add update entries for this date
        updates.forEach { update ->
            items.add(UpdatesListItem.UpdateEntryItem(update))
        }
    }
    
    return items
} 