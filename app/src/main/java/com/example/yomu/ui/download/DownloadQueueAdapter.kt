package com.example.yomu.ui.download

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.data.entities.DownloadTask
import com.example.yomu.databinding.ItemDownloadTaskBinding

class DownloadQueueAdapter : ListAdapter<DownloadTask, DownloadQueueAdapter.TaskVH>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskVH {
        val binding = ItemDownloadTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskVH(binding)
    }

    override fun onBindViewHolder(holder: TaskVH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TaskVH(private val binding: ItemDownloadTaskBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(task: DownloadTask) {
            binding.title.text = task.novelTitle
            binding.subtitle.text = task.novelAuthor
            binding.chapterNumber.text = "Ch. ${task.chapterNumber}"
        }
    }

    private class Diff : DiffUtil.ItemCallback<DownloadTask>() {
        override fun areItemsTheSame(oldItem: DownloadTask, newItem: DownloadTask) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: DownloadTask, newItem: DownloadTask) = oldItem == newItem
    }
} 