package com.pixora.app.feature.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.data.local.entity.CartItemEntity
import com.pixora.app.data.repository.CartRepository
import com.pixora.app.domain.model.CartItemWithProduct
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class CartItemUiModel(
    val productId: Long,
    val name: String,
    val colorName: String,
    val categoryName: String?,
    val thumbnailFile: File?,
    val isSelected: Boolean,
    val addedAt: Long,
)

data class CartUiState(
    val items: List<CartItemUiModel> = emptyList(),
    val totalCartCount: Int = 0,
    val selectedCount: Int = 0,
) {
    val allSelected: Boolean
        get() = items.isNotEmpty() && selectedCount == items.size
}

/**
 * Reactive ViewModel for the PIXORA Share Cart.
 * Observes persistent Room `cart_items` joined with `products`, manages selection toggles,
 * bulk Select All / Deselect All, Clear Cart, and exact snapshot Undo restoration.
 */
class CartViewModel(
    private val cartRepository: CartRepository,
    private val imageStorageManager: ImageStorageManager,
) : ViewModel() {

    private var lastRemovedSnapshot: CartItemEntity? = null

    val uiState: StateFlow<CartUiState> = cartRepository.cartItems
        .map { entries ->
            val mapped = entries.map { entry -> entry.toUiModel() }
            CartUiState(
                items = mapped,
                totalCartCount = mapped.size,
                selectedCount = mapped.count { it.isSelected },
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = CartUiState(),
        )

    fun toggleItemSelection(productId: Long) {
        val current = uiState.value.items.firstOrNull { it.productId == productId } ?: return
        viewModelScope.launch {
            cartRepository.setItemSelected(
                productId = productId,
                isSelected = !current.isSelected,
            )
        }
    }

    fun selectAll() {
        viewModelScope.launch {
            cartRepository.selectAll()
        }
    }

    fun deselectAll() {
        viewModelScope.launch {
            cartRepository.deselectAll()
        }
    }

    fun toggleSelectAll() {
        if (uiState.value.allSelected) {
            deselectAll()
        } else {
            selectAll()
        }
    }

    /**
     * Removes a single product from Room and retains an in-memory snapshot so tapping
     * "Undo" on the floating toast immediately restores its exact selection state & timestamp.
     */
    fun removeItem(
        productId: Long,
        onRemoved: () -> Unit,
    ) {
        val existing = uiState.value.items.firstOrNull { it.productId == productId }
        if (existing != null) {
            lastRemovedSnapshot = CartItemEntity(
                productId = existing.productId,
                isSelected = existing.isSelected,
                addedAt = existing.addedAt,
            )
        }
        viewModelScope.launch {
            cartRepository.removeFromCart(productId)
            onRemoved()
        }
    }

    fun undoLastRemoval() {
        val snapshot = lastRemovedSnapshot ?: return
        lastRemovedSnapshot = null
        viewModelScope.launch {
            cartRepository.restoreCartItem(snapshot)
        }
    }

    fun clearCart(onCleared: () -> Unit) {
        lastRemovedSnapshot = null
        viewModelScope.launch {
            cartRepository.clearCart()
            onCleared()
        }
    }

    private fun CartItemWithProduct.toUiModel(): CartItemUiModel = CartItemUiModel(
        productId = product.id,
        name = product.name,
        colorName = product.colorName,
        categoryName = categoryName?.takeIf { it.isNotBlank() },
        thumbnailFile = runCatching {
            imageStorageManager.resolveFile(product.thumbnailPath)
        }.getOrNull(),
        isSelected = cartItem.isSelected,
        addedAt = cartItem.addedAt,
    )

    companion object {
        fun factory(
            cartRepository: CartRepository,
            imageStorageManager: ImageStorageManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CartViewModel(
                    cartRepository = cartRepository,
                    imageStorageManager = imageStorageManager,
                ) as T
            }
        }
    }
}
