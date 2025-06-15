package com.example.yomu.ui.search.adapter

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

class SearchNovelAdapter(
    private val onNovelClick: (Novel) -> Unit
) : ListAdapter<Novel, SearchNovelAdapter.SearchViewHolder>(NovelDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SearchViewHolder {
        val binding = ItemLibraryNovelBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SearchViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SearchViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SearchViewHolder(private val binding: ItemLibraryNovelBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onNovelClick(getItem(pos))
                }
            }
        }

        fun bind(novel: Novel) {
            binding.apply {
                novelTitle.text = novel.title
                novelAuthor.text = novel.author

                Glide.with(novelCover.context)
                    .load(novel.coverUrl.ifEmpty { null })
                    .placeholder(R.drawable.placeholder_novel_cover)
                    .error(R.drawable.placeholder_novel_cover)
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .into(novelCover)

                // Hide reading progress & indicators for search results
                readingProgress.visibility = android.view.View.GONE
                chapterProgress.visibility = android.view.View.GONE
                unreadIndicator.visibility = android.view.View.GONE
                downloadIndicator.visibility = android.view.View.GONE
            }
        }
    }

    private class NovelDiffCallback : DiffUtil.ItemCallback<Novel>() {
        override fun areItemsTheSame(oldItem: Novel, newItem: Novel): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Novel, newItem: Novel): Boolean = oldItem == newItem
    }
} 