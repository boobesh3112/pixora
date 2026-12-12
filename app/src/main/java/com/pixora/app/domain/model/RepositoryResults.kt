package com.pixora.app.domain.model

sealed interface ProductOperationResult {
    data class Success(val productId: Long) : ProductOperationResult
    data class ValidationError(val message: String) : ProductOperationResult
    data class StorageError(val message: String) : ProductOperationResult
    data class DatabaseError(val message: String) : ProductOperationResult
    data object NotFound : ProductOperationResult
}

sealed interface CategoryOperationResult {
    data class Success(val categoryId: Long) : CategoryOperationResult
    data class EmptyName(val message: String = "Category name cannot be empty.") : CategoryOperationResult
    data class DuplicateName(val message: String) : CategoryOperationResult
    data object NotFound : CategoryOperationResult
    data class DatabaseError(val message: String) : CategoryOperationResult
}
