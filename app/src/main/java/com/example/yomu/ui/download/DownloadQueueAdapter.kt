package com.example.yomu.ui.download

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.R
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

            val iconRes = when (task.status) {
                com.example.yomu.data.entities.DownloadTask.STATUS_DOWNLOADING -> android.R.drawable.stat_sys_download
                com.example.yomu.data.entities.DownloadTask.STATUS_PAUSED -> R.drawable.ic_pause_24
                com.example.yomu.data.entities.DownloadTask.STATUS_FAILED -> android.R.drawable.stat_notify_error
                else -> android.R.drawable.stat_sys_download_done // queued or success (should disappear soon)
            }
            binding.statusIcon.setImageResource(iconRes)
        }
    }

    private class Diff : DiffUtil.ItemCallback<DownloadTask>() {
        override fun areItemsTheSame(oldItem: DownloadTask, newItem: DownloadTask) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: DownloadTask, newItem: DownloadTask) = oldItem == newItem
    }
} 