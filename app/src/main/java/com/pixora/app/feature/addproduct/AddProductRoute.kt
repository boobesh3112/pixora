package com.pixora.app.feature.addproduct

import com.pixora.app.core.navigation.PixoraRoutes

/** Navigation contract for the Add / Edit Product feature module. */
object AddProductRoute {
    const val addPattern: String = PixoraRoutes.ADD_PRODUCT
    const val editPattern: String = PixoraRoutes.EDIT_PRODUCT
    const val argProductId: String = "productId"

    fun edit(productId: Long): String = "edit_product/$productId"
}
