package com.example.yomu.ui.settings

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.yomu.databinding.ItemSettingsCategoryBinding

class SettingsCategoriesAdapter(
    private val categories: List<SettingsCategoriesActivity.SettingsCategory>,
    private val onCategoryClick: (SettingsCategoriesActivity.SettingsCategory) -> Unit
) : RecyclerView.Adapter<SettingsCategoriesAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemSettingsCategoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSettingsCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val category = categories[position]
        holder.binding.icon.setImageResource(category.icon)
        holder.binding.title.text = category.title
        holder.binding.description.text = category.description
        holder.binding.root.setOnClickListener {
            onCategoryClick(category)
        }
    }

    override fun getItemCount() = categories.size
} 