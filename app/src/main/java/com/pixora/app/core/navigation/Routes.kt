package com.pixora.app.core.navigation

/**
 * Centralized navigation route identifiers for PIXORA.
 * Keeps route naming strictly aligned with screen destinations across Phase 1 and upcoming phases.
 */
object PixoraRoutes {
    // Phase 1 Active Flow & Main Shell
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val PROFILE_SETUP = "profile_setup"
    const val PROFILE_EDIT = "profile_edit"
    const val HOME = "home"
    const val CATEGORIES = "categories"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"

    // Reserved Feature Module Routes (Phases 2–4)
    const val PRODUCT_DETAILS = "product_details/{productId}"
    const val ADD_PRODUCT = "add_product"
    const val EDIT_PRODUCT = "edit_product/{productId}"
    const val CART = "cart"
    const val READY_TO_SHARE = "ready_to_share"
    const val SHARE_HISTORY = "share_history"
    const val BACKUP_RESTORE = "backup_restore"
    const val STORAGE_MANAGER = "storage_manager"

    val bottomNavRoutes: Set<String> = setOf(
        HOME,
        CATEGORIES,
        FAVORITES,
        SETTINGS,
    )
}
