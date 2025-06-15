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
            
            binding.downloadButton.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onChapterDownloadClick(getItem(position))
                }
            }
        }

        fun bind(chapter: Chapter) {
            binding.apply {
                // Set chapter title and number
                chapterNumber.text = itemView.context.getString(
                    R.string.chapter_number_format,
                    chapter.chapterNumber
                )
                chapterTitle.text = chapter.title

                // Show download status
                if (chapter.isDownloaded) {
                    downloadButton.setImageResource(R.drawable.ic_downloaded_24)
                    downloadButton.isEnabled = false
                    downloadButton.alpha = 0.6f
                    
                    // Show word count if available
                    if (chapter.wordCount > 0) {
                        chapterMeta.text = itemView.context.getString(
                            R.string.chapter_word_count,
                            chapter.wordCount
                        )
                        chapterMeta.visibility = android.view.View.VISIBLE
                    } else {
                        chapterMeta.visibility = android.view.View.GONE
                    }
                } else {
                    downloadButton.setImageResource(R.drawable.ic_download_24)
                    downloadButton.isEnabled = true
                    downloadButton.alpha = 1.0f
                    chapterMeta.visibility = android.view.View.GONE
                }

                // Show reading progress indicator
                if (chapter.scrollPosition > 0) {
                    readIndicator.visibility = android.view.View.VISIBLE
                } else {
                    readIndicator.visibility = android.view.View.GONE
                }

                // Show upload date if available
                if (chapter.dateUploaded > 0) {
                    val dateFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                    val dateStr = dateFormat.format(java.util.Date(chapter.dateUploaded))
                    
                    if (chapter.wordCount > 0) {
                        chapterMeta.text = "${chapterMeta.text} • $dateStr"
                    } else {
                        chapterMeta.text = dateStr
                        chapterMeta.visibility = android.view.View.VISIBLE
                    }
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