package com.pixora.app.domain.model

/**
 * Projection representing a local category along with its live product count.
 */
data class CategoryWithCount(
    val id: Long,
    val name: String,
    val productCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
