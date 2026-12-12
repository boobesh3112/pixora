package com.pixora.app.feature.productdetails

import com.pixora.app.core.navigation.PixoraRoutes

/** Navigation contract for the Product Details feature module. */
object ProductDetailsRoute {
    const val pattern: String = PixoraRoutes.PRODUCT_DETAILS
    const val argProductId: String = "productId"

    fun create(productId: Long): String = "product_details/$productId"
}
