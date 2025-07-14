package com.example.yomu.ui.novel.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.R
import com.example.yomu.data.entities.Chapter
import com.example.yomu.databinding.ItemChapterBinding

class ChapterListAdapter(
    private val onChapterClick: (Chapter) -> Unit,
    private val onDownloadToggle: (Chapter) -> Unit,
    private val onSelectionChanged: (Int) -> Unit,
    var downloadsEnabled: Boolean = false,
    var queuedChapterIds: Set<String> = emptySet()
) : ListAdapter<Chapter, ChapterListAdapter.ChapterViewHolder>(ChapterDiffCallback()) {

    private val selectedIds = mutableSetOf<String>()
    var selectionMode: Boolean = false
        private set

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChapterViewHolder {
        return try {
            val binding = ItemChapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            ChapterViewHolder(binding)
        } catch (e: OutOfMemoryError) {
            // Emergency fallback for memory issues
            System.gc()
            val binding = ItemChapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            ChapterViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: ChapterViewHolder, position: Int) {
        try {
            holder.bind(getItem(position))
        } catch (e: OutOfMemoryError) {
            // Handle binding memory errors gracefully
            System.gc()
            holder.bind(getItem(position))
        }
    }
    
    override fun onViewRecycled(holder: ChapterViewHolder) {
        super.onViewRecycled(holder)
        // Clear heavy references to prevent memory leaks
        holder.clearBindings()
    }
    
    override fun getItemViewType(position: Int): Int {
        // Use stable item view type to improve recycling
        return 0
    }

    inner class ChapterViewHolder(
        private val binding: ItemChapterBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener

                val chapter = getItem(pos)
                if (selectionMode) {
                    toggleSelection(chapter)
                } else {
                    onChapterClick(chapter)
                }
            }

            binding.root.setOnLongClickListener {
                val pos = bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnLongClickListener true
                val chapter = getItem(pos)
                if (!selectionMode) enterSelection()
                toggleSelection(chapter)
                true
            }
        }

        fun bind(chapter: Chapter) {
            binding.apply {
                chapterTitle.text = chapter.title
                
                // Hide chapter dates for better performance
                chapterDate.visibility = android.view.View.GONE
                
                chapterDownloadIcon.visibility = if (selectionMode) android.view.View.GONE else android.view.View.VISIBLE
                val iconRes = when {
                    chapter.isDownloaded -> R.drawable.ic_downloaded_24
                    chapter.id in queuedChapterIds -> android.R.drawable.stat_sys_download
                    else -> R.drawable.ic_download_24
                }
                chapterDownloadIcon.setImageResource(iconRes)
                chapterDownloadIcon.setOnClickListener {
                    onDownloadToggle(chapter)
                }
                // selection background
                val bg = if (chapter.id in selectedIds) R.color.selectionHighlight else android.R.color.transparent
                root.setBackgroundResource(bg)

                // Dim read chapters (text + icon) for clarity
                val alpha = if (chapter.isRead) 0.4f else 1f
                chapterTitle.alpha = alpha
                chapterDate.alpha = alpha
                chapterDownloadIcon.alpha = alpha
                root.alpha = 1f
            }
        }
        
        fun clearBindings() {
            // Clear any heavy references or listeners to prevent memory leaks
            binding.apply {
                chapterTitle.text = null
                root.setOnClickListener(null)
                root.setOnLongClickListener(null)
                chapterDownloadIcon.setOnClickListener(null)
            }
        }

        private fun toggleSelection(chapter: Chapter) {
            if (chapter.id in selectedIds) selectedIds.remove(chapter.id) else selectedIds.add(chapter.id)
            notifyItemChanged(bindingAdapterPosition)
            if (selectedIds.isEmpty()) exitSelection() else onSelectionChanged(selectedIds.size)
        }
    }

    class ChapterDiffCallback : DiffUtil.ItemCallback<Chapter>() {
        override fun areItemsTheSame(oldItem: Chapter, newItem: Chapter): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Chapter, newItem: Chapter): Boolean {
            return oldItem == newItem
        }
    }

    fun clearSelection() {
        val ids = selectedIds.toList()
        selectedIds.clear()
        ids.forEach { id ->
            val idx = currentList.indexOfFirst { it.id == id }
            if (idx != -1) notifyItemChanged(idx)
        }
        exitSelection()
    }

    private fun enterSelection() {
        selectionMode = true
        notifyDataSetChanged()
    }

    private fun exitSelection() {
        selectionMode = false
        onSelectionChanged(0)
        notifyDataSetChanged()
    }

    fun selectAll() {
        selectedIds.clear()
        selectedIds += currentList.map { it.id }
        notifyDataSetChanged()
        onSelectionChanged(selectedIds.size)
    }

    fun inverseSelection() {
        val newSet = currentList.map { it.id }.filter { it !in selectedIds }
        selectedIds.clear(); selectedIds.addAll(newSet)
        notifyDataSetChanged()
        if (selectedIds.isEmpty()) exitSelection() else onSelectionChanged(selectedIds.size)
    }

    fun getSelectedChapterIds(): List<String> = selectedIds.toList()

} 