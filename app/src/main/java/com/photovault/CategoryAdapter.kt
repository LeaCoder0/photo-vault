package com.photovault

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.photovault.data.Category
import com.photovault.data.CategoryWithCount
import com.photovault.databinding.ItemCategoryBinding

class CategoryAdapter(
    private val onClick: (Category) -> Unit,
    private val onLongClick: (Category) -> Unit
) : ListAdapter<CategoryWithCount, CategoryAdapter.VH>(DIFF) {

    inner class VH(private val binding: ItemCategoryBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CategoryWithCount) {
            binding.tvName.text = item.name
            binding.tvCount.text = if (item.photoCount == 1) "1 photo" else "${item.photoCount} photos"
            val cat = Category(id = item.id, name = item.name, createdAt = item.createdAt)
            binding.root.setOnClickListener { onClick(cat) }
            binding.root.setOnLongClickListener { onLongClick(cat); true }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) =
        holder.bind(getItem(position))

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<CategoryWithCount>() {
            override fun areItemsTheSame(a: CategoryWithCount, b: CategoryWithCount) = a.id == b.id
            override fun areContentsTheSame(a: CategoryWithCount, b: CategoryWithCount) = a == b
        }
    }
}
