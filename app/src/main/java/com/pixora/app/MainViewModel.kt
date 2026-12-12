package com.pixora.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.data.repository.CartRepository
import com.pixora.app.data.repository.ProductRepository
import com.pixora.app.data.repository.ShareHistoryRepository
import com.pixora.app.data.repository.UserSettingsRepository
import com.pixora.app.domain.model.BusinessProfile
import com.pixora.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val isLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val profileSetupCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val soundEffectsEnabled: Boolean = true,
    val businessProfile: BusinessProfile = BusinessProfile(),
    val storageUsageLabel: String = "0 MB",
    val productCount: Int = 0,
    val cartCount: Int = 0,
)

class MainViewModel(
    private val userSettingsRepository: UserSettingsRepository,
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    private val shareHistoryRepository: ShareHistoryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                userSettingsRepository.prefsState,
                productRepository.productCount,
                cartRepository.cartCount,
            ) { prefs, productCount, cartCount ->
                Triple(prefs, productCount, cartCount)
            }.collect { (prefs, productCount, cartCount) ->
                // Emit loaded state immediately without blocking on disk storage directory traversal
                _uiState.update { current ->
                    current.copy(
                        isLoaded = true,
                        onboardingCompleted = prefs.onboardingCompleted,
                        profileSetupCompleted = prefs.profileSetupCompleted,
                        themeMode = prefs.themeMode,
                        soundEffectsEnabled = prefs.soundEffectsEnabled,
                        businessProfile = prefs.businessProfile,
                        productCount = productCount,
                        cartCount = cartCount,
                    )
                }
                refreshStorageUsage()
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            userSettingsRepository.completeOnboarding()
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            userSettingsRepository.updateThemeMode(themeMode)
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userSettingsRepository.updateSoundEffectsEnabled(enabled)
        }
    }

    fun clearShareHistory() {
        viewModelScope.launch {
            shareHistoryRepository.clearHistory()
        }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch {
            val label = userSettingsRepository.computeOfflineStorageLabel()
            _uiState.update { it.copy(storageUsageLabel = label) }
        }
    }

    companion object {
        fun factory(container: PixoraAppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        userSettingsRepository = container.userSettingsRepository,
                        productRepository = container.productRepository,
                        cartRepository = container.cartRepository,
                        shareHistoryRepository = container.shareHistoryRepository,
                    ) as T
                }
            }
    }
}
