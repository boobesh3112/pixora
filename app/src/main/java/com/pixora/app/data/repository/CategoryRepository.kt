package com.pixora.app.data.repository

import com.pixora.app.data.local.dao.CategoryDao
import com.pixora.app.data.local.dao.ProductDao
import com.pixora.app.data.local.entity.CategoryEntity
import com.pixora.app.domain.model.CategoryOperationResult
import com.pixora.app.domain.model.CategoryWithCount
import kotlinx.coroutines.flow.Flow

/**
 * Reactive offline repository for categories.
 * Enforces trimmed, case-insensitive uniqueness and preserves products as uncategorized on deletion.
 */
class CategoryRepository(
    private val categoryDao: CategoryDao,
    productDao: ProductDao,
) {
    val categoriesWithCount: Flow<List<CategoryWithCount>> = categoryDao.observeCategoriesWithCount()

    val uncategorizedProductCount: Flow<Int> = productDao.observeUncategorizedCount()

    suspend fun addCategory(rawName: String): CategoryOperationResult {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) {
            return CategoryOperationResult.EmptyName()
        }

        val duplicate = categoryDao.findByNormalizedName(trimmed)
        if (duplicate != null) {
            return CategoryOperationResult.DuplicateName(
                "A category named \"${duplicate.name}\" already exists.",
            )
        }

        val now = System.currentTimeMillis()
        return try {
            val id = categoryDao.insertCategory(
                CategoryEntity(
                    name = trimmed,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            CategoryOperationResult.Success(id)
        } catch (_: Exception) {
            CategoryOperationResult.DatabaseError("Could not create category. Please try again.")
        }
    }

    suspend fun renameCategory(categoryId: Long, rawNewName: String): CategoryOperationResult {
        val trimmed = rawNewName.trim()
        if (trimmed.isEmpty()) {
            return CategoryOperationResult.EmptyName()
        }

        val existing = categoryDao.getCategoryById(categoryId)
            ?: return CategoryOperationResult.NotFound

        val duplicate = categoryDao.findByNormalizedName(trimmed)
        if (duplicate != null && duplicate.id != categoryId) {
            return CategoryOperationResult.DuplicateName(
                "A category named \"${duplicate.name}\" already exists.",
            )
        }

        return try {
            categoryDao.updateCategory(
                existing.copy(
                    name = trimmed,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            CategoryOperationResult.Success(categoryId)
        } catch (_: Exception) {
            CategoryOperationResult.DatabaseError("Could not rename category. Please try again.")
        }
    }

    /**
     * Deletes a category while preserving all its products (Room ForeignKey SET_NULL resets
     * their `categoryId` to `null` / "No Category").
     */
    suspend fun deleteCategory(categoryId: Long): CategoryOperationResult {
        val existing = categoryDao.getCategoryById(categoryId)
            ?: return CategoryOperationResult.NotFound

        return try {
            categoryDao.deleteCategoryById(existing.id)
            CategoryOperationResult.Success(existing.id)
        } catch (_: Exception) {
            CategoryOperationResult.DatabaseError("Could not delete category. Please try again.")
        }
    }
}
