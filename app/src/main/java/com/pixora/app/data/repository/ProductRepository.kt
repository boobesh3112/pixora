package com.pixora.app.data.repository

import android.net.Uri
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.data.local.dao.ProductDao
import com.pixora.app.data.local.entity.ProductEntity
import com.pixora.app.domain.model.ProductOperationResult
import com.pixora.app.domain.model.ProductWithCategory
import com.pixora.app.domain.model.StorageResult
import com.pixora.app.domain.model.StoredImagePair
import kotlinx.coroutines.flow.Flow

/**
 * Reactive offline repository for products, guaranteeing atomic consistency between
 * Room records and app-managed internal image/thumbnail files.
 */
class ProductRepository(
    private val productDao: ProductDao,
    private val imageStorageManager: ImageStorageManager,
) {
    val allProducts: Flow<List<ProductWithCategory>> = productDao.observeAllProductsWithCategory()

    val favoriteProducts: Flow<List<ProductWithCategory>> = productDao.observeFavoriteProducts()

    val productCount: Flow<Int> = productDao.observeProductCount()

    val uncategorizedCount: Flow<Int> = productDao.observeUncategorizedCount()

    fun observeProductsByCategory(categoryId: Long?): Flow<List<ProductWithCategory>> =
        if (categoryId == null) {
            productDao.observeUncategorizedProducts()
        } else {
            productDao.observeProductsByCategory(categoryId)
        }

    fun searchProducts(query: String): Flow<List<ProductWithCategory>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) {
            allProducts
        } else {
            productDao.searchProducts(trimmed)
        }
    }

    fun observeProduct(productId: Long): Flow<ProductWithCategory?> =
        productDao.observeProductById(productId)

    suspend fun addProduct(
        name: String,
        colorName: String,
        categoryId: Long?,
        sourceImageUri: Uri,
    ): ProductOperationResult {
        val cleanName = name.trim()
        val cleanColor = colorName.trim()
        if (cleanName.isEmpty()) {
            return ProductOperationResult.ValidationError("Product name is required.")
        }
        if (cleanColor.isEmpty()) {
            return ProductOperationResult.ValidationError("Colour name is required.")
        }

        val imagePair = when (val result = imageStorageManager.importProductImage(sourceImageUri)) {
            is StorageResult.Success -> result.data
            is StorageResult.Error -> return ProductOperationResult.StorageError(result.userMessage)
        }

        val now = System.currentTimeMillis()
        val entity = ProductEntity(
            name = cleanName,
            colorName = cleanColor,
            categoryId = categoryId,
            imagePath = imagePair.imagePath,
            thumbnailPath = imagePair.thumbnailPath,
            createdAt = now,
            updatedAt = now,
            isFavorite = false,
        )

        return try {
            val insertedId = productDao.insertProduct(entity)
            ProductOperationResult.Success(insertedId)
        } catch (_: Exception) {
            // Atomic rollback: remove newly copied files if Room insert fails.
            imageStorageManager.deleteProductFiles(imagePair.imagePath, imagePair.thumbnailPath)
            ProductOperationResult.DatabaseError("Could not save product. Please try again.")
        }
    }

    suspend fun updateProduct(
        productId: Long,
        name: String,
        colorName: String,
        categoryId: Long?,
        newImageUri: Uri? = null,
    ): ProductOperationResult {
        val cleanName = name.trim()
        val cleanColor = colorName.trim()
        if (cleanName.isEmpty()) {
            return ProductOperationResult.ValidationError("Product name is required.")
        }
        if (cleanColor.isEmpty()) {
            return ProductOperationResult.ValidationError("Colour name is required.")
        }

        val existing = productDao.getProductById(productId)
            ?: return ProductOperationResult.NotFound

        var replacementPair: StoredImagePair? = null
        if (newImageUri != null) {
            replacementPair = when (val result = imageStorageManager.importProductImage(newImageUri)) {
                is StorageResult.Success -> result.data
                is StorageResult.Error -> return ProductOperationResult.StorageError(result.userMessage)
            }
        }

        val updatedEntity = existing.copy(
            name = cleanName,
            colorName = cleanColor,
            categoryId = categoryId,
            imagePath = replacementPair?.imagePath ?: existing.imagePath,
            thumbnailPath = replacementPair?.thumbnailPath ?: existing.thumbnailPath,
            updatedAt = System.currentTimeMillis(),
        )

        return try {
            val rows = productDao.updateProduct(updatedEntity)
            if (rows <= 0) {
                replacementPair?.let {
                    imageStorageManager.deleteProductFiles(it.imagePath, it.thumbnailPath)
                }
                return ProductOperationResult.NotFound
            }
            // Safe cleanup of replaced image & thumbnail only after DB update succeeds.
            if (replacementPair != null) {
                imageStorageManager.deleteProductFiles(existing.imagePath, existing.thumbnailPath)
            }
            ProductOperationResult.Success(productId)
        } catch (_: Exception) {
            // Atomic rollback: remove newly copied files if DB update fails.
            replacementPair?.let {
                imageStorageManager.deleteProductFiles(it.imagePath, it.thumbnailPath)
            }
            ProductOperationResult.DatabaseError("Could not update product. Please try again.")
        }
    }

    suspend fun deleteProduct(productId: Long): ProductOperationResult {
        val existing = productDao.getProductById(productId)
            ?: return ProductOperationResult.NotFound

        return try {
            productDao.deleteProductById(productId)
            imageStorageManager.deleteProductFiles(existing.imagePath, existing.thumbnailPath)
            ProductOperationResult.Success(productId)
        } catch (_: Exception) {
            ProductOperationResult.DatabaseError("Could not delete product. Please try again.")
        }
    }

    suspend fun toggleFavorite(productId: Long): ProductOperationResult {
        val existing = productDao.getProductById(productId)
            ?: return ProductOperationResult.NotFound

        return try {
            productDao.updateFavorite(
                productId = productId,
                isFavorite = !existing.isFavorite,
                updatedAt = System.currentTimeMillis(),
            )
            ProductOperationResult.Success(productId)
        } catch (_: Exception) {
            ProductOperationResult.DatabaseError("Could not update favorite status.")
        }
    }
}
