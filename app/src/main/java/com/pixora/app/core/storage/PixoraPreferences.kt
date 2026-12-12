package com.pixora.app.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pixora.app.domain.model.BusinessProfile
import com.pixora.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pixoraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pixora_preferences"
)

data class PixoraPrefsState(
    val onboardingCompleted: Boolean = false,
    val profileSetupCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val soundEffectsEnabled: Boolean = true,
    val businessProfile: BusinessProfile = BusinessProfile(),
    val lastBackupTimestamp: Long? = null,
    val lastBackupSizeBytes: Long? = null,
)

/**
 * 100% offline DataStore Preferences helper for PIXORA onboarding, theme mode, local business profile,
 * UI sound effects toggle, and non-sensitive last-backup metadata (passwords are never persisted).
 */
class PixoraPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PROFILE_SETUP_COMPLETED = booleanPreferencesKey("profile_setup_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
        val BUSINESS_LOGO_PATH = stringPreferencesKey("business_logo_path")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
        val LAST_BACKUP_SIZE_BYTES = longPreferencesKey("last_backup_size_bytes")
    }

    val stateFlow: Flow<PixoraPrefsState> = context.pixoraDataStore.data.map { prefs ->
        PixoraPrefsState(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            profileSetupCompleted = prefs[Keys.PROFILE_SETUP_COMPLETED] ?: false,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS_ENABLED] ?: true,
            businessProfile = BusinessProfile(
                ownerName = prefs[Keys.OWNER_NAME].orEmpty(),
                businessName = prefs[Keys.BUSINESS_NAME].orEmpty(),
                profilePhotoPath = prefs[Keys.PROFILE_PHOTO_PATH]?.takeIf { it.isNotBlank() },
                businessLogoPath = prefs[Keys.BUSINESS_LOGO_PATH]?.takeIf { it.isNotBlank() },
            ),
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TIMESTAMP],
            lastBackupSizeBytes = prefs[Keys.LAST_BACKUP_SIZE_BYTES],
        )
    }

    val soundEffectsEnabled: Flow<Boolean> = context.pixoraDataStore.data.map { prefs ->
        prefs[Keys.SOUND_EFFECTS_ENABLED] ?: true
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.pixoraDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setProfileSetupCompleted(completed: Boolean) {
        context.pixoraDataStore.edit { prefs ->
            prefs[Keys.PROFILE_SETUP_COMPLETED] = completed
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.pixoraDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.pixoraDataStore.edit { prefs ->
            prefs[Keys.SOUND_EFFECTS_ENABLED] = enabled
        }
    }

    suspend fun saveBusinessProfile(profile: BusinessProfile) {
        context.pixoraDataStore.edit { prefs ->
            prefs[Keys.OWNER_NAME] = profile.ownerName.trim()
            prefs[Keys.BUSINESS_NAME] = profile.businessName.trim()
            if (profile.profilePhotoPath.isNullOrBlank()) {
                prefs.remove(Keys.PROFILE_PHOTO_PATH)
            } else {
                prefs[Keys.PROFILE_PHOTO_PATH] = profile.profilePhotoPath
            }
            if (profile.businessLogoPath.isNullOrBlank()) {
                prefs.remove(Keys.BUSINESS_LOGO_PATH)
            } else {
                prefs[Keys.BUSINESS_LOGO_PATH] = profile.businessLogoPath
            }
            prefs[Keys.PROFILE_SETUP_COMPLETED] = true
        }
    }

    suspend fun recordLastBackupMetadata(timestampMillis: Long, sizeBytes: Long) {
        context.pixoraDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_TIMESTAMP] = timestampMillis
            prefs[Keys.LAST_BACKUP_SIZE_BYTES] = sizeBytes
        }
    }
}
