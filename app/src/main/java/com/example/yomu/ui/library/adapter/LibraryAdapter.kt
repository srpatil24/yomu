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
import com.example.yomu.repository.NovelRepository
import com.example.yomu.ui.library.LibraryViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.yomu.util.SourceIconUtil
import com.example.yomu.ui.reader.ReaderActivity

class LibraryAdapter(
    private val novelRepository: NovelRepository,
    private val scope: CoroutineScope,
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

                // Handle unread badge (may require async fetch)
                displayUnreadBadge(this@ComfortableViewHolder, novel, unreadBadge)

                // Handle source icon
                if (showSourceIcon) {
                    sourceIcon.visibility = View.VISIBLE
                    SourceIconUtil.loadSourceIcon(sourceIcon, novel)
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
                displayUnreadBadge(this@CompactViewHolder, novel, unreadBadge)

                // Handle source icon
                if (showSourceIcon) {
                    sourceIcon.visibility = View.VISIBLE
                    SourceIconUtil.loadSourceIcon(sourceIcon, novel)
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
                displayUnreadBadge(this@CoverOnlyViewHolder, novel, unreadBadge)

                // Handle source icon
                if (showSourceIcon) {
                    sourceIcon.visibility = View.VISIBLE
                    SourceIconUtil.loadSourceIcon(sourceIcon, novel)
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
                displayUnreadBadge(this@ListViewHolder, novel, unreadBadge)

                // Handle source icon
                if (showSourceIcon) {
                    sourceIcon.visibility = View.VISIBLE
                    SourceIconUtil.loadSourceIcon(sourceIcon, novel)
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

    // Simple synchronous calculation based on cached fields
    private fun calculateUnreadChaptersQuick(novel: Novel): Int {
        return if (novel.totalChapters > 0) {
            kotlin.math.max(0, novel.totalChapters - novel.lastChapterRead)
        } else 0
    }

    private val unreadCache = mutableMapOf<String, Int>()

    private fun displayUnreadBadge(
        viewHolder: RecyclerView.ViewHolder,
        novel: Novel,
        badgeView: android.widget.TextView
    ) {
        var unreadCount = calculateUnreadChaptersQuick(novel)

        if (unreadCount == 0) {
            // Check cache first
            val cached = unreadCache[novel.id]
            if (cached != null) {
                unreadCount = cached
            } else {
                // Fetch asynchronously
                scope.launch {
                    val count = novelRepository.getUnreadChapterCount(novel.id)
                    unreadCache[novel.id] = count
                    withContext(Dispatchers.Main) {
                        // Ensure the same item position still represents this novel
                        val pos = viewHolder.bindingAdapterPosition
                        if (pos != RecyclerView.NO_POSITION && getItem(pos).id == novel.id) {
                            if (showUnreadBadges && count > 0) {
                                badgeView.text = count.toString()
                                badgeView.visibility = View.VISIBLE
                            } else {
                                badgeView.visibility = View.GONE
                            }
                        }
                    }
                }
            }
        }

        // Initial immediate update using calculated/un-cached value
        if (showUnreadBadges && unreadCount > 0) {
            badgeView.text = unreadCount.toString()
            badgeView.visibility = View.VISIBLE
        } else {
            badgeView.visibility = View.GONE
        }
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