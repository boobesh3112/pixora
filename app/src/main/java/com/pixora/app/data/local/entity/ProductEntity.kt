package com.pixora.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Core offline product record storing relative paths into app-managed internal storage.
 * Deleting a category automatically resets [categoryId] to null ("No Category") without deleting products.
 */
@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["isFavorite"]),
        Index(value = ["createdAt"]),
    ],
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val colorName: String,
    val categoryId: Long? = null,
    val imagePath: String,
    val thumbnailPath: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isFavorite: Boolean = false,
)
