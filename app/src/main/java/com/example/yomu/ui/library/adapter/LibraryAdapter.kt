package com.example.yomu.ui.library.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.yomu.R
import com.example.yomu.data.entities.Novel
import com.example.yomu.databinding.ItemLibraryNovelBinding

class LibraryAdapter(
    private val onNovelClick: (Novel) -> Unit,
    private val onNovelLongClick: (Novel) -> Boolean
) : ListAdapter<Novel, LibraryAdapter.LibraryViewHolder>(NovelDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LibraryViewHolder {
        val binding = ItemLibraryNovelBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LibraryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LibraryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class LibraryViewHolder(
        private val binding: ItemLibraryNovelBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onNovelClick(getItem(position))
                }
            }
            
            binding.root.setOnLongClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onNovelLongClick(getItem(position))
                } else {
                    false
                }
            }
        }

        fun bind(novel: Novel) {
            binding.apply {
                // Set novel title
                novelTitle.text = novel.title
                novelAuthor.text = novel.author

                // Load cover image
                Glide.with(novelCover.context)
                    .load(novel.coverUrl)
                    .placeholder(R.drawable.placeholder_novel_cover)
                    .error(R.drawable.placeholder_novel_cover)
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .into(novelCover)

                // Set reading progress
                if (novel.totalChapters > 0) {
                    val progress = (novel.lastChapterRead.toFloat() / novel.totalChapters.toFloat() * 100).toInt()
                    readingProgress.progress = progress
                    readingProgress.visibility = android.view.View.VISIBLE
                    
                    // Show chapter progress text
                    chapterProgress.text = itemView.context.getString(
                        R.string.chapter_progress_format,
                        novel.lastChapterRead,
                        novel.totalChapters
                    )
                    chapterProgress.visibility = android.view.View.VISIBLE
                } else {
                    readingProgress.visibility = android.view.View.GONE
                    chapterProgress.visibility = android.view.View.GONE
                }

                // Show unread indicator
                unreadIndicator.visibility = if (novel.lastChapterRead == 0) {
                    android.view.View.VISIBLE
                } else {
                    android.view.View.GONE
                }

                // Show download indicator if chapters are downloaded
                // TODO: Check if novel has downloaded chapters
                downloadIndicator.visibility = android.view.View.GONE
            }
        }
    }

    class NovelDiffCallback : DiffUtil.ItemCallback<Novel>() {
        override fun areItemsTheSame(oldItem: Novel, newItem: Novel): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Novel, newItem: Novel): Boolean {
            return oldItem == newItem
        }
    }
} 