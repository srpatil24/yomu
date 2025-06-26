package com.example.yomu.ui.repositories

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.data.entities.TrackedRepo
import com.example.yomu.databinding.ItemRepoBinding
import java.text.DateFormat
import java.util.*

class RepoListAdapter : ListAdapter<TrackedRepo, RepoListAdapter.VH>(DIFF) {

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<TrackedRepo>() {
            override fun areItemsTheSame(oldItem: TrackedRepo, newItem: TrackedRepo): Boolean = oldItem.url == newItem.url
            override fun areContentsTheSame(oldItem: TrackedRepo, newItem: TrackedRepo): Boolean = oldItem == newItem
        }
    }

    inner class VH(val binding: ItemRepoBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemRepoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val repo = getItem(position)
        holder.binding.repoUrl.text = repo.url
        val date = if (repo.lastSynced == 0L) "Never" else DateFormat.getDateTimeInstance().format(Date(repo.lastSynced))
        holder.binding.repoSync.text = "Last sync: $date"
    }
} 