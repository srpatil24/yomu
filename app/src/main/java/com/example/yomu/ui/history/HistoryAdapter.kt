package com.example.yomu.ui.history

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.yomu.R
import com.example.yomu.databinding.ItemHistoryNovelBinding

class HistoryAdapter(
    private val onCoverClick: (HistoryItem) -> Unit,
    private val onTextClick: (HistoryItem) -> Unit,
    private val onDeleteClick: (HistoryItem) -> Unit
) : ListAdapter<HistoryItem, HistoryAdapter.HistoryVH>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryVH {
        val binding = ItemHistoryNovelBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HistoryVH(binding)
    }

    override fun onBindViewHolder(holder: HistoryVH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class HistoryVH(private val binding: ItemHistoryNovelBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.historyCover.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onCoverClick(getItem(pos))
            }

            val textClickListener = View.OnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onTextClick(getItem(pos))
            }
            binding.historyTitle.setOnClickListener(textClickListener)
            binding.historyChapter.setOnClickListener(textClickListener)

            binding.historyDelete.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onDeleteClick(getItem(pos))
            }
        }
        fun bind(item: HistoryItem) {
            binding.historyTitle.text = item.novel.title
            val displayNumber = if (item.lastChapter == 0) 1 else item.lastChapter
            binding.historyChapter.text = "Ch. $displayNumber"
            Glide.with(binding.historyCover)
                .load(item.novel.coverUrl)
                .placeholder(R.drawable.placeholder_novel_cover)
                .error(R.drawable.placeholder_novel_cover)
                .into(binding.historyCover)
        }
    }

    private class Diff : DiffUtil.ItemCallback<HistoryItem>() {
        override fun areItemsTheSame(oldItem: HistoryItem, newItem: HistoryItem) = oldItem.novel.id == newItem.novel.id
        override fun areContentsTheSame(oldItem: HistoryItem, newItem: HistoryItem) = oldItem == newItem
    }
} 