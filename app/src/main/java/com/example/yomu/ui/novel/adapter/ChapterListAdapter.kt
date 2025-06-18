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
    private val onChapterDownloadClick: (Chapter) -> Unit
) : ListAdapter<Chapter, ChapterListAdapter.ChapterViewHolder>(ChapterDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChapterViewHolder {
        val binding = ItemChapterBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ChapterViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChapterViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ChapterViewHolder(
        private val binding: ItemChapterBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onChapterClick(getItem(position))
                }
            }
        }

        fun bind(chapter: Chapter) {
            binding.apply {
                chapterTitle.text = chapter.title
                chapterDownloadIcon.setImageResource(
                    if (chapter.isDownloaded) R.drawable.ic_downloaded_24 else R.drawable.ic_download_24
                )

                chapterDownloadIcon.setOnClickListener {
                    // toggle icon locally for now
                    val newDownloaded = !chapter.isDownloaded
                    val updated = chapter.copy(isDownloaded = newDownloaded)
                    submitList(currentList.toMutableList().apply { set(bindingAdapterPosition, updated) })
                }
            }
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
} 