package com.pixora.app.feature.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.data.repository.CategoryRepository
import com.pixora.app.domain.model.CategoryOperationResult
import com.pixora.app.domain.model.CategoryWithCount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val searchQuery: String = "",
    val categories: List<CategoryWithCount> = emptyList(),
    val totalCategoryCount: Int = 0,
    val uncategorizedProductCount: Int = 0,
)

/**
 * Reactive ViewModel for Categories Management: observes live product counts per category
 * and uncategorized products, plus validated Add, Rename, and Delete operations.
 */
class CategoriesViewModel(
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")

    val uiState: StateFlow<CategoriesUiState> = combine(
        searchQueryFlow,
        categoryRepository.categoriesWithCount,
        categoryRepository.uncategorizedProductCount,
    ) { query, categories, uncategorizedCount ->
        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            categories
        } else {
            categories.filter { it.name.contains(trimmed, ignoreCase = true) }
        }
        CategoriesUiState(
            searchQuery = query,
            categories = filtered,
            totalCategoryCount = categories.size,
            uncategorizedProductCount = uncategorizedCount,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CategoriesUiState(),
    )

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun addCategory(
        rawName: String,
        onSuccess: (createdName: String) -> Unit,
        onValidationError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            when (val result = categoryRepository.addCategory(rawName)) {
                is CategoryOperationResult.Success -> onSuccess(rawName.trim())
                is CategoryOperationResult.EmptyName -> onValidationError(result.message)
                is CategoryOperationResult.DuplicateName -> onValidationError(result.message)
                is CategoryOperationResult.DatabaseError -> onValidationError(result.message)
                CategoryOperationResult.NotFound -> onValidationError("Could not create category.")
            }
        }
    }

    fun renameCategory(
        categoryId: Long,
        rawNewName: String,
        onSuccess: (renamedName: String) -> Unit,
        onValidationError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            when (val result = categoryRepository.renameCategory(categoryId, rawNewName)) {
                is CategoryOperationResult.Success -> onSuccess(rawNewName.trim())
                is CategoryOperationResult.EmptyName -> onValidationError(result.message)
                is CategoryOperationResult.DuplicateName -> onValidationError(result.message)
                is CategoryOperationResult.DatabaseError -> onValidationError(result.message)
                CategoryOperationResult.NotFound -> onValidationError("Category no longer exists.")
            }
        }
    }

    fun deleteCategory(
        categoryId: Long,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            when (val result = categoryRepository.deleteCategory(categoryId)) {
                is CategoryOperationResult.Success -> onSuccess()
                CategoryOperationResult.NotFound -> onSuccess()
                is CategoryOperationResult.DatabaseError -> onError(result.message)
                is CategoryOperationResult.EmptyName -> onError(result.message)
                is CategoryOperationResult.DuplicateName -> onError(result.message)
            }
        }
    }

    companion object {
        fun factory(
            categoryRepository: CategoryRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CategoriesViewModel(
                    categoryRepository = categoryRepository,
                ) as T
            }
        }
    }
}
