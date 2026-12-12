package com.pixora.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local category record for organizing products offline.
 * Trimmed, case-insensitive uniqueness is enforced in [com.pixora.app.data.repository.CategoryRepository].
 */
@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["name"]),
    ],
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
)
