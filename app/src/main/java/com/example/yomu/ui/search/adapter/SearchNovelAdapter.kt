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
import com.example.yomu.databinding.ItemSearchNovelBinding
import com.example.yomu.databinding.ItemSearchNovelCompactBinding
import com.example.yomu.databinding.ItemSearchNovelListBinding

class SearchNovelAdapter(
    private val onNovelClick: (Novel) -> Unit
) : ListAdapter<Novel, RecyclerView.ViewHolder>(NovelDiffCallback()) {

    enum class DisplayMode {
        COMFORTABLE_GRID,
        COMPACT_GRID,
        LIST
    }

    private var displayMode = DisplayMode.COMFORTABLE_GRID

    companion object {
        private const val VIEW_TYPE_COMFORTABLE = 0
        private const val VIEW_TYPE_COMPACT = 1
        private const val VIEW_TYPE_LIST = 2
    }

    fun setDisplayMode(mode: DisplayMode) {
        displayMode = mode
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return when (displayMode) {
            DisplayMode.COMFORTABLE_GRID -> VIEW_TYPE_COMFORTABLE
            DisplayMode.COMPACT_GRID -> VIEW_TYPE_COMPACT
            DisplayMode.LIST -> VIEW_TYPE_LIST
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_COMFORTABLE -> {
                val binding = ItemSearchNovelBinding.inflate(inflater, parent, false)
                ComfortableViewHolder(binding)
            }
            VIEW_TYPE_COMPACT -> {
                val binding = ItemSearchNovelCompactBinding.inflate(inflater, parent, false)
                CompactViewHolder(binding)
            }
            VIEW_TYPE_LIST -> {
                val binding = ItemSearchNovelListBinding.inflate(inflater, parent, false)
                ListViewHolder(binding)
            }
            else -> throw IllegalArgumentException("Unknown view type: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val novel = getItem(position)
        when (holder) {
            is ComfortableViewHolder -> holder.bind(novel)
            is CompactViewHolder -> holder.bind(novel)
            is ListViewHolder -> holder.bind(novel)
        }
    }

    inner class ComfortableViewHolder(private val binding: ItemSearchNovelBinding) : RecyclerView.ViewHolder(binding.root) {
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

                Glide.with(novelCover.context)
                    .load(novel.coverUrl.ifEmpty { null })
                    .placeholder(R.drawable.placeholder_novel_cover)
                    .error(R.drawable.placeholder_novel_cover)
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .into(novelCover)
            }
        }
    }

    inner class CompactViewHolder(private val binding: ItemSearchNovelCompactBinding) : RecyclerView.ViewHolder(binding.root) {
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

                Glide.with(novelCover.context)
                    .load(novel.coverUrl.ifEmpty { null })
                    .placeholder(R.drawable.placeholder_novel_cover)
                    .error(R.drawable.placeholder_novel_cover)
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .into(novelCover)
            }
        }
    }

    inner class ListViewHolder(private val binding: ItemSearchNovelListBinding) : RecyclerView.ViewHolder(binding.root) {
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
            }
        }
    }

    private class NovelDiffCallback : DiffUtil.ItemCallback<Novel>() {
        override fun areItemsTheSame(oldItem: Novel, newItem: Novel): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Novel, newItem: Novel): Boolean = oldItem == newItem
    }
} 