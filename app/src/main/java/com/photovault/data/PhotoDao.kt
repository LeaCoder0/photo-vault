package com.photovault.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos WHERE categoryId = :categoryId")
    fun getPhotosForCategory(categoryId: Long): Flow<List<Photo>>

    @Query("SELECT COALESCE(MAX(sequence), 0) FROM photos WHERE categoryId = :categoryId")
    suspend fun getMaxSequence(categoryId: Long): Int

    @Insert
    suspend fun insert(photo: Photo): Long

    @Delete
    suspend fun delete(photo: Photo)

    @Query("DELETE FROM photos WHERE categoryId = :categoryId")
    suspend fun deleteAllInCategory(categoryId: Long)
}
