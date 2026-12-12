package com.pixora.app.domain.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.pixora.app.data.local.entity.CartItemEntity
import com.pixora.app.data.local.entity.ProductEntity

/**
 * Projection joining a [CartItemEntity] with its [ProductEntity] and optional [categoryName].
 */
data class CartItemWithProduct(
    @Embedded
    val cartItem: CartItemEntity,
    @Embedded(prefix = "product_")
    val product: ProductEntity,
    @ColumnInfo(name = "categoryName")
    val categoryName: String?,
)
