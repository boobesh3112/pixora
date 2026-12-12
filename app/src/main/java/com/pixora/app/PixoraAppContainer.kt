package com.pixora.app

import android.content.Context
import com.pixora.app.core.audio.SoundEffectManager
import com.pixora.app.core.backup.LocalBackupManager
import com.pixora.app.core.sharing.ImageShareManager
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.core.storage.LocalImageStorage
import com.pixora.app.core.storage.PixoraPreferences
import com.pixora.app.data.local.PixoraDatabase
import com.pixora.app.data.repository.CartRepository
import com.pixora.app.data.repository.CategoryRepository
import com.pixora.app.data.repository.ProductRepository
import com.pixora.app.data.repository.ShareHistoryRepository
import com.pixora.app.data.repository.UserSettingsRepository

/**
 * Simple manual constructor-injection container for PIXORA's 100% offline dependencies.
 */
class PixoraAppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: PixoraDatabase by lazy {
        PixoraDatabase.getInstance(appContext)
    }

    val preferences: PixoraPreferences by lazy {
        PixoraPreferences(appContext)
    }

    val soundEffectManager: SoundEffectManager by lazy {
        SoundEffectManager(
            context = appContext,
            soundEffectsEnabledFlow = preferences.soundEffectsEnabled,
        )
    }

    val localImageStorage: LocalImageStorage by lazy {
        LocalImageStorage(appContext)
    }

    val imageStorageManager: ImageStorageManager by lazy {
        ImageStorageManager(appContext)
    }

    val imageShareManager: ImageShareManager by lazy {
        ImageShareManager(
            context = appContext,
            imageStorageManager = imageStorageManager,
        )
    }

    val localBackupManager: LocalBackupManager by lazy {
        LocalBackupManager(
            context = appContext,
            database = database,
            preferences = preferences,
            imageStorageManager = imageStorageManager,
        )
    }

    val userSettingsRepository: UserSettingsRepository by lazy {
        UserSettingsRepository(
            preferences = preferences,
            localImageStorage = localImageStorage,
            imageStorageManager = imageStorageManager,
        )
    }

    val productRepository: ProductRepository by lazy {
        ProductRepository(
            productDao = database.productDao(),
            imageStorageManager = imageStorageManager,
        )
    }

    val categoryRepository: CategoryRepository by lazy {
        CategoryRepository(
            categoryDao = database.categoryDao(),
            productDao = database.productDao(),
        )
    }

    val cartRepository: CartRepository by lazy {
        CartRepository(
            cartDao = database.cartDao(),
        )
    }

    val shareHistoryRepository: ShareHistoryRepository by lazy {
        ShareHistoryRepository(
            shareHistoryDao = database.shareHistoryDao(),
        )
    }
}
