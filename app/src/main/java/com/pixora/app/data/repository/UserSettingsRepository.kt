package com.pixora.app.data.repository

import android.net.Uri
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.core.storage.LocalImageStorage
import com.pixora.app.core.storage.PixoraPreferences
import com.pixora.app.core.storage.PixoraPrefsState
import com.pixora.app.domain.model.BusinessProfile
import com.pixora.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

class UserSettingsRepository(
    private val preferences: PixoraPreferences,
    private val localImageStorage: LocalImageStorage,
    private val imageStorageManager: ImageStorageManager,
) {
    val prefsState: Flow<PixoraPrefsState> = preferences.stateFlow

    val soundEffectsEnabled: Flow<Boolean> = preferences.soundEffectsEnabled

    suspend fun completeOnboarding() {
        preferences.setOnboardingCompleted(true)
    }

    suspend fun skipProfileSetup() {
        preferences.setProfileSetupCompleted(true)
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        preferences.setThemeMode(themeMode)
    }

    suspend fun updateSoundEffectsEnabled(enabled: Boolean) {
        preferences.setSoundEffectsEnabled(enabled)
    }

    suspend fun saveBusinessProfile(profile: BusinessProfile) {
        preferences.saveBusinessProfile(profile)
    }

    suspend fun importProfilePhoto(uri: Uri, previousPath: String?): Result<String> =
        localImageStorage.saveProfileAsset(uri = uri, prefix = "profile_photo", previousPath = previousPath)

    suspend fun importBusinessLogo(uri: Uri, previousPath: String?): Result<String> =
        localImageStorage.saveProfileAsset(uri = uri, prefix = "business_logo", previousPath = previousPath)

    suspend fun computeOfflineStorageLabel(): String =
        imageStorageManager.getFormattedStorageUsage()
}
