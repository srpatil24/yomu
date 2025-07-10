package com.example.yomu.ui.library.adapter

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.yomu.R
import com.example.yomu.data.entities.Novel
import com.example.yomu.databinding.ItemLibraryNovelBinding
import com.example.yomu.databinding.ItemLibraryNovelCompactBinding
import com.example.yomu.databinding.ItemLibraryNovelCoverOnlyBinding
import com.example.yomu.databinding.ItemLibraryNovelListBinding
import com.example.yomu.ui.library.LibraryViewModel
import com.example.yomu.ui.reader.ReaderActivity

class LibraryAdapter(
    private val onNovelClick: (Novel) -> Unit,
    private val onNovelLongClick: (Novel) -> Boolean
) : ListAdapter<Novel, RecyclerView.ViewHolder>(NovelDiffCallback()) {

    private var displayMode = LibraryViewModel.DisplayMode.COMFORTABLE_GRID
    private var showUnreadBadges = true
    private var showContinueReadingButton = false
    private var showSourceIcon = false

    companion object {
        private const val VIEW_TYPE_COMFORTABLE = 0
        private const val VIEW_TYPE_COMPACT = 1
        private const val VIEW_TYPE_COVER_ONLY = 2
        private const val VIEW_TYPE_LIST = 3
    }

    fun updateDisplaySettings(
        displayMode: LibraryViewModel.DisplayMode,
        showUnreadBadges: Boolean,
        showContinueReadingButton: Boolean,
        showSourceIcon: Boolean
    ) {
        this.displayMode = displayMode
        this.showUnreadBadges = showUnreadBadges
        this.showContinueReadingButton = showContinueReadingButton
        this.showSourceIcon = showSourceIcon
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return when (displayMode) {
            LibraryViewModel.DisplayMode.COMFORTABLE_GRID -> VIEW_TYPE_COMFORTABLE
            LibraryViewModel.DisplayMode.COMPACT_GRID -> VIEW_TYPE_COMPACT
            LibraryViewModel.DisplayMode.COVER_ONLY_GRID -> VIEW_TYPE_COVER_ONLY
            LibraryViewModel.DisplayMode.LIST -> VIEW_TYPE_LIST
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_COMFORTABLE -> {
                val binding = ItemLibraryNovelBinding.inflate(inflater, parent, false)
                ComfortableViewHolder(binding)
            }
            VIEW_TYPE_COMPACT -> {
                val binding = ItemLibraryNovelCompactBinding.inflate(inflater, parent, false)
                CompactViewHolder(binding)
            }
            VIEW_TYPE_COVER_ONLY -> {
                val binding = ItemLibraryNovelCoverOnlyBinding.inflate(inflater, parent, false)
                CoverOnlyViewHolder(binding)
            }
            VIEW_TYPE_LIST -> {
                val binding = ItemLibraryNovelListBinding.inflate(inflater, parent, false)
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
            is CoverOnlyViewHolder -> holder.bind(novel)
            is ListViewHolder -> holder.bind(novel)
        }
    }

    inner class ComfortableViewHolder(private val binding: ItemLibraryNovelBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onNovelClick(getItem(pos))
                }
            }
            binding.root.setOnLongClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onNovelLongClick(getItem(pos))
                } else false
            }
        }

        fun bind(novel: Novel) {
            binding.apply {
                novelTitle.text = novel.title
                novelAuthor.text = novel.author

                loadCoverImage(novelCover, novel.coverUrl)

                // Handle unread badge
                val unreadCount = calculateUnreadChapters(novel)
                if (showUnreadBadges && unreadCount > 0) {
                    unreadBadge.text = unreadCount.toString()
                    unreadBadge.visibility = View.VISIBLE
                } else {
                    unreadBadge.visibility = View.GONE
                }

                // Handle source icon
                if (showSourceIcon) {
                    sourceIcon.visibility = View.VISIBLE
                    loadSourceIcon(sourceIcon, novel.sourceId)
                } else {
                    sourceIcon.visibility = View.GONE
                }

                // Handle continue reading button
                if (showContinueReadingButton) {
                    continueReadingButton.visibility = View.VISIBLE
                    continueReadingButton.setOnClickListener {
                        openChapterForReading(novel, binding.root.context)
                    }
                } else {
                    continueReadingButton.visibility = View.GONE
                }
            }
        }
    }

    inner class CompactViewHolder(private val binding: ItemLibraryNovelCompactBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onNovelClick(getItem(pos))
                }
            }
            binding.root.setOnLongClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onNovelLongClick(getItem(pos))
                } else false
            }
        }

        fun bind(novel: Novel) {
            binding.apply {
                novelTitle.text = novel.title
                loadCoverImage(novelCover, novel.coverUrl)

                // Handle unread badge
                val unreadCount = calculateUnreadChapters(novel)
                if (showUnreadBadges && unreadCount > 0) {
                    unreadBadge.text = unreadCount.toString()
                    unreadBadge.visibility = View.VISIBLE
                } else {
                    unreadBadge.visibility = View.GONE
                }

                // Handle source icon
                if (showSourceIcon) {
                    sourceIcon.visibility = View.VISIBLE
                    loadSourceIcon(sourceIcon, novel.sourceId)
                } else {
                    sourceIcon.visibility = View.GONE
                }

                // Handle continue reading button
                if (showContinueReadingButton) {
                    continueReadingButton.visibility = View.VISIBLE
                    continueReadingButton.setOnClickListener {
                        openChapterForReading(novel, binding.root.context)
                    }
                } else {
                    continueReadingButton.visibility = View.GONE
                }
            }
        }
    }

    inner class CoverOnlyViewHolder(private val binding: ItemLibraryNovelCoverOnlyBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onNovelClick(getItem(pos))
                }
            }
            binding.root.setOnLongClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onNovelLongClick(getItem(pos))
                } else false
            }
        }

        fun bind(novel: Novel) {
            binding.apply {
                loadCoverImage(novelCover, novel.coverUrl)

                // Handle unread badge
                val unreadCount = calculateUnreadChapters(novel)
                if (showUnreadBadges && unreadCount > 0) {
                    unreadBadge.text = unreadCount.toString()
                    unreadBadge.visibility = View.VISIBLE
                } else {
                    unreadBadge.visibility = View.GONE
                }

                // Handle source icon
                if (showSourceIcon) {
                    sourceIcon.visibility = View.VISIBLE
                    loadSourceIcon(sourceIcon, novel.sourceId)
                } else {
                    sourceIcon.visibility = View.GONE
                }

                // Handle continue reading button
                if (showContinueReadingButton) {
                    continueReadingButton.visibility = View.VISIBLE
                    continueReadingButton.setOnClickListener {
                        openChapterForReading(novel, binding.root.context)
                    }
                } else {
                    continueReadingButton.visibility = View.GONE
                }
            }
        }
    }

    inner class ListViewHolder(private val binding: ItemLibraryNovelListBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onNovelClick(getItem(pos))
                }
            }
            binding.root.setOnLongClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    onNovelLongClick(getItem(pos))
                } else false
            }
        }

        fun bind(novel: Novel) {
            binding.apply {
                novelTitle.text = novel.title
                novelAuthor.text = novel.author
                loadCoverImage(novelCover, novel.coverUrl)

                // Handle unread badge
                val unreadCount = calculateUnreadChapters(novel)
                if (showUnreadBadges && unreadCount > 0) {
                    unreadBadge.text = unreadCount.toString()
                    unreadBadge.visibility = View.VISIBLE
                } else {
                    unreadBadge.visibility = View.GONE
                }

                // Handle source icon
                if (showSourceIcon) {
                    sourceIcon.visibility = View.VISIBLE
                    loadSourceIcon(sourceIcon, novel.sourceId)
                } else {
                    sourceIcon.visibility = View.GONE
                }

                // Handle continue reading button
                if (showContinueReadingButton) {
                    continueReadingButton.visibility = View.VISIBLE
                    continueReadingButton.setOnClickListener {
                        openChapterForReading(novel, binding.root.context)
                    }
                } else {
                    continueReadingButton.visibility = View.GONE
                }
            }
        }
    }

    private fun loadCoverImage(imageView: android.widget.ImageView, coverUrl: String) {
        Glide.with(imageView.context)
            .load(coverUrl.ifEmpty { null })
            .placeholder(R.drawable.placeholder_novel_cover)
            .error(R.drawable.placeholder_novel_cover)
            .transition(DrawableTransitionOptions.withCrossFade())
            .into(imageView)
    }

    private fun loadSourceIcon(imageView: android.widget.ImageView, sourceId: String) {
        // Try to load favicon from the source URL
        val faviconUrl = if (sourceId.isNotEmpty()) {
            "https://www.google.com/s2/favicons?sz=64&domain=${sourceId}"
        } else {
            null
        }
        
        Glide.with(imageView.context)
            .load(faviconUrl)
            .placeholder(R.drawable.placeholder_source_icon)
            .error(R.drawable.placeholder_source_icon)
            .transition(DrawableTransitionOptions.withCrossFade())
            .into(imageView)
    }

    private fun calculateUnreadChapters(novel: Novel): Int {
        val unreadCount = if (novel.totalChapters > 0) {
            maxOf(0, novel.totalChapters - novel.lastChapterRead)
        } else {
            0
        }
        
        // Debug logging to help identify issues
        android.util.Log.d("LibraryAdapter", 
            "Novel: ${novel.title}, Total: ${novel.totalChapters}, Read: ${novel.lastChapterRead}, Unread: $unreadCount")
        
        return unreadCount
    }

    private fun openChapterForReading(novel: Novel, context: android.content.Context) {
        // Navigate to novel detail instead of trying to open reader directly
        // The novel detail screen has the proper logic for determining which chapter to open
        val intent = Intent(context, com.example.yomu.ui.novel.NovelDetailActivity::class.java).apply {
            putExtra(com.example.yomu.ui.novel.NovelDetailActivity.EXTRA_NOVEL, novel)
            // Add a flag to indicate we want to start reading immediately
            putExtra("auto_start_reading", true)
        }
        context.startActivity(intent)
    }

    private class NovelDiffCallback : DiffUtil.ItemCallback<Novel>() {
        override fun areItemsTheSame(oldItem: Novel, newItem: Novel): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Novel, newItem: Novel): Boolean {
            return oldItem == newItem
        }
    }
} 