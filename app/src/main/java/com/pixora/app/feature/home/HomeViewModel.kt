package com.pixora.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.data.repository.CartRepository
import com.pixora.app.data.repository.CategoryRepository
import com.pixora.app.data.repository.ProductRepository
import com.pixora.app.domain.model.CategoryWithCount
import com.pixora.app.feature.catalogue.CatalogueProductUiModel
import com.pixora.app.feature.catalogue.toCatalogueUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeCategoryFilter {
    data object All : HomeCategoryFilter
    data object Uncategorized : HomeCategoryFilter
    data class Category(val id: Long, val name: String) : HomeCategoryFilter
}

data class HomeUiState(
    val searchQuery: String = "",
    val selectedFilter: HomeCategoryFilter = HomeCategoryFilter.All,
    val categories: List<CategoryWithCount> = emptyList(),
    val hasUncategorizedProducts: Boolean = false,
    val totalProductCount: Int = 0,
    val products: List<CatalogueProductUiModel> = emptyList(),
    val hasActiveFilters: Boolean = false,
)

class HomeViewModel(
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val cartRepository: CartRepository,
    private val imageStorageManager: ImageStorageManager,
) : ViewModel() {

    private val searchQueryFlow = MutableStateFlow("")
    private val selectedFilterFlow = MutableStateFlow<HomeCategoryFilter>(HomeCategoryFilter.All)

    private val filterInputsFlow = combine(searchQueryFlow, selectedFilterFlow) { query, filter ->
        query to filter
    }

    private val catalogueDataFlow = combine(
        productRepository.allProducts,
        categoryRepository.categoriesWithCount,
        categoryRepository.uncategorizedProductCount,
        cartRepository.cartProductIds,
    ) { products, categories, uncategorizedCount, cartIds ->
        CatalogueSnapshot(
            products = products,
            categories = categories,
            uncategorizedCount = uncategorizedCount,
            cartIds = cartIds,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        filterInputsFlow,
        catalogueDataFlow,
    ) { (query, requestedFilter), snapshot ->
        val hasUncategorized = snapshot.uncategorizedCount > 0
        val effectiveFilter = when (requestedFilter) {
            is HomeCategoryFilter.All -> HomeCategoryFilter.All
            is HomeCategoryFilter.Uncategorized -> {
                if (hasUncategorized) HomeCategoryFilter.Uncategorized else HomeCategoryFilter.All
            }
            is HomeCategoryFilter.Category -> {
                val liveCategory = snapshot.categories.firstOrNull { it.id == requestedFilter.id }
                if (liveCategory != null) {
                    HomeCategoryFilter.Category(liveCategory.id, liveCategory.name)
                } else {
                    HomeCategoryFilter.All
                }
            }
        }

        val trimmedQuery = query.trim()
        val filteredProducts = snapshot.products
            .asSequence()
            .filter { entry ->
                when (effectiveFilter) {
                    is HomeCategoryFilter.All -> true
                    is HomeCategoryFilter.Uncategorized -> entry.product.categoryId == null
                    is HomeCategoryFilter.Category -> entry.product.categoryId == effectiveFilter.id
                }
            }
            .filter { entry ->
                trimmedQuery.isEmpty() ||
                    entry.product.name.contains(trimmedQuery, ignoreCase = true) ||
                    entry.product.colorName.contains(trimmedQuery, ignoreCase = true)
            }
            .map { entry ->
                entry.toCatalogueUiModel(
                    resolveFile = imageStorageManager::resolveFile,
                    isInCart = entry.product.id in snapshot.cartIds,
                )
            }
            .toList()

        HomeUiState(
            searchQuery = query,
            selectedFilter = effectiveFilter,
            categories = snapshot.categories,
            hasUncategorizedProducts = hasUncategorized,
            totalProductCount = snapshot.products.size,
            products = filteredProducts,
            hasActiveFilters = trimmedQuery.isNotEmpty() || effectiveFilter != HomeCategoryFilter.All,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(),
    )

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun onSelectFilter(filter: HomeCategoryFilter) {
        selectedFilterFlow.value = filter
    }

    fun resetFilters() {
        searchQueryFlow.value = ""
        selectedFilterFlow.value = HomeCategoryFilter.All
    }

    fun onToggleCart(
        productId: Long,
        onAddedToCart: () -> Unit,
        onRemovedFromCart: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val added = cartRepository.toggleInCart(productId)
            if (added) {
                onAddedToCart()
            } else {
                onRemovedFromCart(productId)
            }
        }
    }

    fun addToCart(productId: Long) {
        viewModelScope.launch {
            cartRepository.addToCart(productId)
        }
    }

    private data class CatalogueSnapshot(
        val products: List<com.pixora.app.domain.model.ProductWithCategory>,
        val categories: List<CategoryWithCount>,
        val uncategorizedCount: Int,
        val cartIds: Set<Long>,
    )

    companion object {
        fun factory(
            productRepository: ProductRepository,
            categoryRepository: CategoryRepository,
            cartRepository: CartRepository,
            imageStorageManager: ImageStorageManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(
                    productRepository = productRepository,
                    categoryRepository = categoryRepository,
                    cartRepository = cartRepository,
                    imageStorageManager = imageStorageManager,
                ) as T
            }
        }
    }
}
