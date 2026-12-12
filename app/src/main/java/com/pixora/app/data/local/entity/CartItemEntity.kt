package com.pixora.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Share Cart entry keyed by [productId] to prevent duplicates and cascade-delete when a product is removed.
 */
@Entity(
    tableName = "cart_items",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["addedAt"]),
    ],
)
data class CartItemEntity(
    @PrimaryKey
    val productId: Long,
    val isSelected: Boolean = true,
    val addedAt: Long,
)
