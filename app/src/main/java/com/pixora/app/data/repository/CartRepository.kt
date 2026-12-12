package com.pixora.app.data.repository

import com.pixora.app.data.local.dao.CartDao
import com.pixora.app.data.local.entity.CartItemEntity
import com.pixora.app.domain.model.CartItemWithProduct
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Reactive offline repository for the PIXORA Share Cart.
 */
class CartRepository(
    private val cartDao: CartDao,
) {
    val cartItems: Flow<List<CartItemWithProduct>> = cartDao.observeCartItemsWithProduct()

    val cartCount: Flow<Int> = cartDao.observeCartCount()

    val selectedCount: Flow<Int> = cartDao.observeSelectedCartCount()

    val cartProductIds: Flow<Set<Long>> = cartDao.observeCartProductIds().map { it.toSet() }

    /**
     * Idempotent add: inserts the product if not yet present without creating duplicates.
     */
    suspend fun addToCart(productId: Long) {
        cartDao.insertOrIgnore(
            CartItemEntity(
                productId = productId,
                isSelected = true,
                addedAt = System.currentTimeMillis(),
            ),
        )
    }

    /**
     * Restores a previously removed cart snapshot (preserving `isSelected` and `addedAt`).
     */
    suspend fun restoreCartItem(item: CartItemEntity) {
        cartDao.insertOrIgnore(item)
    }

    /**
     * Toggles a product in the share cart. Returns `true` if added, `false` if removed.
     */
    suspend fun toggleInCart(productId: Long): Boolean {
        return if (cartDao.isInCart(productId)) {
            cartDao.deleteByProductId(productId)
            false
        } else {
            addToCart(productId)
            true
        }
    }

    suspend fun removeFromCart(productId: Long) {
        cartDao.deleteByProductId(productId)
    }

    suspend fun setItemSelected(productId: Long, isSelected: Boolean) {
        cartDao.setSelected(productId, isSelected)
    }

    suspend fun selectAll() {
        cartDao.setAllSelected(true)
    }

    suspend fun deselectAll() {
        cartDao.setAllSelected(false)
    }

    suspend fun clearCart() {
        cartDao.clearCart()
    }
}
