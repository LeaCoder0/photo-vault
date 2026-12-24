package com.photovault.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "photos",
    foreignKeys = [ForeignKey(
        entity = Category::class,
        parentColumns = ["id"],
        childColumns = ["categoryId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("categoryId")]
)
data class Photo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val filename: String,
    val sequence: Int,
    val takenAt: Long = System.currentTimeMillis()
)
