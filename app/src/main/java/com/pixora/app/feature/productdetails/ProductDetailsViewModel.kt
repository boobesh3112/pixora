package com.pixora.app.feature.productdetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.data.repository.CartRepository
import com.pixora.app.data.repository.ProductRepository
import com.pixora.app.domain.model.ProductOperationResult
import com.pixora.app.domain.model.ProductWithCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface ProductDetailsUiState {
    data object Loading : ProductDetailsUiState
    data object NotFound : ProductDetailsUiState
    data class Success(
        val item: ProductWithCategory,
        val fullImageFile: File?,
        val isInCart: Boolean,
        val isDeleting: Boolean,
    ) : ProductDetailsUiState
}

/**
 * Reactive ViewModel for Product Details: observes full-resolution product record,
 * live cart membership, favorite toggle, and atomic Room + storage deletion.
 */
class ProductDetailsViewModel(
    private val productId: Long,
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    private val imageStorageManager: ImageStorageManager,
) : ViewModel() {

    private val isDeleting = MutableStateFlow(false)

    val uiState: StateFlow<ProductDetailsUiState> = combine(
        productRepository.observeProduct(productId),
        cartRepository.cartProductIds,
        isDeleting,
    ) { productWithCategory, cartIds, deleting ->
        if (productWithCategory == null) {
            ProductDetailsUiState.NotFound
        } else {
            val fullFile = runCatching {
                imageStorageManager.resolveFile(productWithCategory.product.imagePath)
            }.getOrNull()

            ProductDetailsUiState.Success(
                item = productWithCategory,
                fullImageFile = fullFile,
                isInCart = productWithCategory.product.id in cartIds,
                isDeleting = deleting,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProductDetailsUiState.Loading,
    )

    fun toggleFavorite() {
        viewModelScope.launch {
            productRepository.toggleFavorite(productId)
        }
    }

    fun toggleCart(
        onAddedToCart: () -> Unit,
        onRemovedFromCart: () -> Unit,
    ) {
        viewModelScope.launch {
            val added = cartRepository.toggleInCart(productId)
            if (added) {
                onAddedToCart()
            } else {
                onRemovedFromCart()
            }
        }
    }

    fun addToCart() {
        viewModelScope.launch {
            cartRepository.addToCart(productId)
        }
    }

    fun deleteProduct(
        onDeleted: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (isDeleting.value) return
        viewModelScope.launch {
            isDeleting.value = true
            when (val result = productRepository.deleteProduct(productId)) {
                is ProductOperationResult.Success -> {
                    onDeleted()
                }
                is ProductOperationResult.NotFound -> {
                    onDeleted()
                }
                is ProductOperationResult.DatabaseError -> {
                    isDeleting.value = false
                    onError(result.message)
                }
                is ProductOperationResult.StorageError -> {
                    isDeleting.value = false
                    onError(result.message)
                }
                is ProductOperationResult.ValidationError -> {
                    isDeleting.value = false
                    onError(result.message)
                }
            }
        }
    }

    companion object {
        fun factory(
            productId: Long,
            productRepository: ProductRepository,
            cartRepository: CartRepository,
            imageStorageManager: ImageStorageManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProductDetailsViewModel(
                    productId = productId,
                    productRepository = productRepository,
                    cartRepository = cartRepository,
                    imageStorageManager = imageStorageManager,
                ) as T
            }
        }
    }
}
