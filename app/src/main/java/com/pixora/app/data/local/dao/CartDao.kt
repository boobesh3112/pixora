package com.pixora.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pixora.app.data.local.entity.CartItemEntity
import com.pixora.app.domain.model.CartItemWithProduct
import kotlinx.coroutines.flow.Flow

@Dao
interface CartDao {

    @Query(
        """
        SELECT
            ci.productId,
            ci.isSelected,
            ci.addedAt,
            p.id AS product_id,
            p.name AS product_name,
            p.colorName AS product_colorName,
            p.categoryId AS product_categoryId,
            p.imagePath AS product_imagePath,
            p.thumbnailPath AS product_thumbnailPath,
            p.createdAt AS product_createdAt,
            p.updatedAt AS product_updatedAt,
            p.isFavorite AS product_isFavorite,
            c.name AS categoryName
        FROM cart_items ci
        INNER JOIN products p ON ci.productId = p.id
        LEFT JOIN categories c ON p.categoryId = c.id
        ORDER BY ci.addedAt DESC
        """,
    )
    fun observeCartItemsWithProduct(): Flow<List<CartItemWithProduct>>

    @Query("SELECT COUNT(*) FROM cart_items")
    fun observeCartCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM cart_items WHERE isSelected = 1")
    fun observeSelectedCartCount(): Flow<Int>

    @Query("SELECT productId FROM cart_items")
    fun observeCartProductIds(): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM cart_items WHERE productId = :productId)")
    suspend fun isInCart(productId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOrIgnore(item: CartItemEntity): Long

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    suspend fun deleteByProductId(productId: Long): Int

    @Query("UPDATE cart_items SET isSelected = :isSelected WHERE productId = :productId")
    suspend fun setSelected(productId: Long, isSelected: Boolean): Int

    @Query("UPDATE cart_items SET isSelected = :isSelected")
    suspend fun setAllSelected(isSelected: Boolean): Int

    @Query("DELETE FROM cart_items")
    suspend fun clearCart(): Int
}
