package com.pixora.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.pixora.app.data.local.entity.CategoryEntity
import com.pixora.app.domain.model.CategoryWithCount
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Query(
        """
        SELECT c.id, c.name, COUNT(p.id) AS productCount, c.createdAt, c.updatedAt
        FROM categories c
        LEFT JOIN products p ON p.categoryId = c.id
        GROUP BY c.id
        ORDER BY c.name COLLATE NOCASE ASC
        """,
    )
    fun observeCategoriesWithCount(): Flow<List<CategoryWithCount>>

    @Query("SELECT * FROM categories WHERE id = :categoryId LIMIT 1")
    suspend fun getCategoryById(categoryId: Long): CategoryEntity?

    @Query("SELECT * FROM categories WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByNormalizedName(name: String): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    fun observeCategoryCount(): Flow<Int>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity): Int

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: Long): Int

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories(): Int
}
