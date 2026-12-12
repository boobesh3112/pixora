package com.pixora.app.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.data.repository.CartRepository
import com.pixora.app.data.repository.ProductRepository
import com.pixora.app.feature.catalogue.CatalogueProductUiModel
import com.pixora.app.feature.catalogue.toCatalogueUiModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val products: List<CatalogueProductUiModel> = emptyList(),
)

/**
 * Reactive ViewModel for the Favorites screen.
 * Observes Room products where `isFavorite == true` alongside live cart membership.
 */
class FavoritesViewModel(
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    private val imageStorageManager: ImageStorageManager,
) : ViewModel() {

    val uiState: StateFlow<FavoritesUiState> = combine(
        productRepository.favoriteProducts,
        cartRepository.cartProductIds,
    ) { favorites, cartIds ->
        FavoritesUiState(
            products = favorites.map { item ->
                item.toCatalogueUiModel(
                    resolveFile = imageStorageManager::resolveFile,
                    isInCart = item.product.id in cartIds,
                )
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState(),
    )

    fun onToggleFavorite(
        productId: Long,
        onRemovedFromFavorites: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            productRepository.toggleFavorite(productId)
            onRemovedFromFavorites(productId)
        }
    }

    fun restoreFavorite(productId: Long) {
        viewModelScope.launch {
            productRepository.toggleFavorite(productId)
        }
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

    companion object {
        fun factory(
            productRepository: ProductRepository,
            cartRepository: CartRepository,
            imageStorageManager: ImageStorageManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FavoritesViewModel(
                    productRepository = productRepository,
                    cartRepository = cartRepository,
                    imageStorageManager = imageStorageManager,
                ) as T
            }
        }
    }
}
