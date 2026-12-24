package com.photovault

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.photovault.data.AppDatabase
import com.photovault.data.Photo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class SortOrder(val label: String) {
    DATE_DESC("Date (newest first)"),
    DATE_ASC("Date (oldest first)"),
    SEQUENCE_ASC("Sequence (1 → N)"),
    SEQUENCE_DESC("Sequence (N → 1)")
}

class PhotoViewModel(app: Application) : AndroidViewModel(app) {
    private val photoDao = AppDatabase.getDatabase(app).photoDao()
    private val prefs = app.getSharedPreferences("vault_prefs", Context.MODE_PRIVATE)

    val sortOrder = MutableStateFlow(
        SortOrder.valueOf(
            prefs.getString("sort_order", SortOrder.DATE_DESC.name) ?: SortOrder.DATE_DESC.name
        )
    )

    fun getPhotos(categoryId: Long) = sortOrder.flatMapLatest { order ->
        photoDao.getPhotosForCategory(categoryId).map { photos ->
            when (order) {
                SortOrder.DATE_DESC     -> photos.sortedByDescending { it.takenAt }
                SortOrder.DATE_ASC      -> photos.sortedBy { it.takenAt }
                SortOrder.SEQUENCE_ASC  -> photos.sortedBy { it.sequence }
                SortOrder.SEQUENCE_DESC -> photos.sortedByDescending { it.sequence }
            }
        }
    }

    fun setSortOrder(order: SortOrder) {
        sortOrder.value = order
        prefs.edit().putString("sort_order", order.name).apply()
    }

    suspend fun nextSequence(categoryId: Long): Int =
        photoDao.getMaxSequence(categoryId) + 1

    fun addPhoto(categoryId: Long, filename: String, sequence: Int,
                 takenAt: Long = System.currentTimeMillis()) =
        viewModelScope.launch {
            photoDao.insert(Photo(categoryId = categoryId, filename = filename,
                sequence = sequence, takenAt = takenAt))
        }

    fun deletePhoto(photo: Photo, onDeleted: () -> Unit) = viewModelScope.launch {
        photoDao.delete(photo)
        onDeleted()
    }
}
