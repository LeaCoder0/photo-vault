package com.photovault

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.photovault.data.AppDatabase
import com.photovault.data.Category
import kotlinx.coroutines.launch

class CategoryViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getDatabase(app).categoryDao()
    val categories = dao.getAllCategories()
    val categoriesWithCount = dao.getAllCategoriesWithCount()

    fun addCategory(name: String) = viewModelScope.launch {
        dao.insert(Category(name = name.trim()))
    }

    fun renameCategory(category: Category, newName: String) = viewModelScope.launch {
        dao.update(category.copy(name = newName.trim()))
    }

    fun deleteCategory(category: Category) = viewModelScope.launch {
        dao.delete(category)
    }
}
