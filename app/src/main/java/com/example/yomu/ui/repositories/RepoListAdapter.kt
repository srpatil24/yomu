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
import android.widget.PopupMenu

class RepoListAdapter(
    private val onDeleteRepo: (TrackedRepo, Boolean) -> Unit
) : ListAdapter<TrackedRepo, RepoListAdapter.VH>(DIFF) {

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

        holder.binding.repoOptions.setOnClickListener { v ->
            val popup = PopupMenu(v.context, v)
            popup.menu.apply {
                add(0, 0, 0, "Info")
                add(0, 1, 1, "Delete")
            }
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    0 -> {
                        androidx.appcompat.app.AlertDialog.Builder(v.context)
                            .setTitle("Repository info")
                            .setMessage("URL: ${repo.url}\nLast sync: $date")
                            .setPositiveButton(android.R.string.ok, null)
                            .show()
                        true
                    }
                    1 -> {
                        val checkbox = android.widget.CheckBox(v.context).apply {
                            text = "Delete associated sources"
                        }
                        com.google.android.material.dialog.MaterialAlertDialogBuilder(v.context)
                            .setTitle("Delete repository?")
                            .setView(checkbox)
                            .setPositiveButton("Delete") { _, _ ->
                                onDeleteRepo(repo, checkbox.isChecked)
                            }
                            .setNegativeButton(android.R.string.cancel, null)
                            .show()
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }
} 