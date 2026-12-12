package com.pixora.app.domain.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.pixora.app.data.local.entity.ProductEntity

/**
 * Projection combining a [ProductEntity] with its optional resolved [categoryName]
 * (null when uncategorized / "No Category").
 */
data class ProductWithCategory(
    @Embedded
    val product: ProductEntity,
    @ColumnInfo(name = "categoryName")
    val categoryName: String?,
)
