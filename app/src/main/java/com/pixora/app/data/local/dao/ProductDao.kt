package com.pixora.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pixora.app.data.local.entity.ProductEntity
import com.pixora.app.domain.model.ProductWithCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Query(
        """
        SELECT p.*, c.name AS categoryName
        FROM products p
        LEFT JOIN categories c ON p.categoryId = c.id
        ORDER BY p.createdAt DESC, p.id DESC
        """,
    )
    fun observeAllProductsWithCategory(): Flow<List<ProductWithCategory>>

    @Query(
        """
        SELECT p.*, c.name AS categoryName
        FROM products p
        LEFT JOIN categories c ON p.categoryId = c.id
        WHERE p.categoryId = :categoryId
        ORDER BY p.createdAt DESC, p.id DESC
        """,
    )
    fun observeProductsByCategory(categoryId: Long): Flow<List<ProductWithCategory>>

    @Query(
        """
        SELECT p.*, NULL AS categoryName
        FROM products p
        WHERE p.categoryId IS NULL
        ORDER BY p.createdAt DESC, p.id DESC
        """,
    )
    fun observeUncategorizedProducts(): Flow<List<ProductWithCategory>>

    @Query(
        """
        SELECT p.*, c.name AS categoryName
        FROM products p
        LEFT JOIN categories c ON p.categoryId = c.id
        WHERE p.isFavorite = 1
        ORDER BY p.updatedAt DESC, p.id DESC
        """,
    )
    fun observeFavoriteProducts(): Flow<List<ProductWithCategory>>

    @Query(
        """
        SELECT p.*, c.name AS categoryName
        FROM products p
        LEFT JOIN categories c ON p.categoryId = c.id
        WHERE LOWER(p.name) LIKE '%' || LOWER(:query) || '%'
           OR LOWER(p.colorName) LIKE '%' || LOWER(:query) || '%'
        ORDER BY p.createdAt DESC, p.id DESC
        """,
    )
    fun searchProducts(query: String): Flow<List<ProductWithCategory>>

    @Query(
        """
        SELECT p.*, c.name AS categoryName
        FROM products p
        LEFT JOIN categories c ON p.categoryId = c.id
        WHERE p.id = :productId
        LIMIT 1
        """,
    )
    fun observeProductById(productId: Long): Flow<ProductWithCategory?>

    @Query("SELECT * FROM products WHERE id = :productId LIMIT 1")
    suspend fun getProductById(productId: Long): ProductEntity?

    @Query("SELECT COUNT(*) FROM products")
    fun observeProductCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM products WHERE categoryId IS NULL")
    fun observeUncategorizedCount(): Flow<Int>

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllProducts(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity): Int

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: Long): Int

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts(): Int

    @Query("UPDATE products SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun updateFavorite(productId: Long, isFavorite: Boolean, updatedAt: Long): Int
}
