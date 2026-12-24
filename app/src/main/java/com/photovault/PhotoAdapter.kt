package com.photovault

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.photovault.data.Photo
import com.photovault.databinding.ItemPhotoBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhotoAdapter(
    private val onClick: (Photo, Int) -> Unit,
    private val onLongClick: (Photo) -> Unit,
    private val onSelectionChanged: (Int) -> Unit = {}
) : ListAdapter<Photo, PhotoAdapter.VH>(DIFF) {

    var selectionMode = false
        private set
    private val selectedIds = mutableSetOf<Long>()

    val selectedCount get() = selectedIds.size

    fun enterSelectionMode(photoId: Long) {
        selectionMode = true
        selectedIds.clear()
        selectedIds.add(photoId)
        notifyDataSetChanged()
        onSelectionChanged(selectedIds.size)
    }

    fun toggleSelection(photoId: Long) {
        if (!selectedIds.remove(photoId)) selectedIds.add(photoId)
        notifyDataSetChanged()
        onSelectionChanged(selectedIds.size)
    }

    fun selectAll() {
        currentList.forEach { selectedIds.add(it.id) }
        notifyDataSetChanged()
        onSelectionChanged(selectedIds.size)
    }

    fun clearSelection() {
        selectionMode = false
        selectedIds.clear()
        notifyDataSetChanged()
        onSelectionChanged(0)
    }

    /** Adds to selection without toggling — used for drag-select. */
    fun selectItem(photoId: Long, position: Int) {
        if (selectedIds.add(photoId)) {
            notifyItemChanged(position)
            onSelectionChanged(selectedIds.size)
        }
    }

    fun getSelectedPhotos(): List<Photo> = currentList.filter { it.id in selectedIds }

    inner class VH(private val binding: ItemPhotoBinding) :
        RecyclerView.ViewHolder(binding.root) {
        private val dateFmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

        fun bind(photo: Photo, position: Int) {
            val selected = photo.id in selectedIds
            binding.tvSequence.text = "#${photo.sequence}"
            binding.tvDate.text = dateFmt.format(Date(photo.takenAt))
            binding.ivPhoto.load(File(binding.root.context.filesDir, "photos/${photo.filename}")) {
                crossfade(true)
                placeholder(android.R.drawable.ic_menu_gallery)
                error(android.R.drawable.ic_menu_gallery)
            }
            binding.root.isChecked = selected
            binding.selectionOverlay.visibility = if (selected) View.VISIBLE else View.GONE

            binding.root.setOnClickListener {
                if (selectionMode) toggleSelection(photo.id)
                else onClick(photo, position)
            }
            binding.root.setOnLongClickListener {
                if (!selectionMode) {
                    onLongClick(photo)
                    enterSelectionMode(photo.id)
                } else {
                    toggleSelection(photo.id)
                }
                true
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemPhotoBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) =
        holder.bind(getItem(position), position)

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Photo>() {
            override fun areItemsTheSame(a: Photo, b: Photo) = a.id == b.id
            override fun areContentsTheSame(a: Photo, b: Photo) = a == b
        }
    }
}
