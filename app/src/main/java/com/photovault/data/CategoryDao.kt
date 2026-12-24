package com.photovault.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class CategoryWithCount(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val photoCount: Int
)

@Dao
interface CategoryDao {
    @Query("""
        SELECT c.id, c.name, c.createdAt, COUNT(p.id) AS photoCount
        FROM categories c
        LEFT JOIN photos p ON p.categoryId = c.id
        GROUP BY c.id
        ORDER BY c.name ASC
    """)
    fun getAllCategoriesWithCount(): Flow<List<CategoryWithCount>>

    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Insert
    suspend fun insert(category: Category): Long

    @Update
    suspend fun update(category: Category)

    @Delete
    suspend fun delete(category: Category)

    @Query("SELECT * FROM categories ORDER BY name ASC")
    suspend fun getAllCategoriesOnce(): List<Category>

    @Query("SELECT COUNT(*) FROM photos WHERE categoryId = :categoryId")
    fun photoCount(categoryId: Long): Flow<Int>
}
