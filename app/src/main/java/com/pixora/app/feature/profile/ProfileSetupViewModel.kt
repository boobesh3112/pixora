package com.pixora.app.feature.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.data.repository.UserSettingsRepository
import com.pixora.app.domain.model.BusinessProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileSetupUiState(
    val ownerName: String = "",
    val businessName: String = "",
    val profilePhotoPath: String? = null,
    val businessLogoPath: String? = null,
    val isSaving: Boolean = false,
)

class ProfileSetupViewModel(
    private val repository: UserSettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileSetupUiState())
    val uiState: StateFlow<ProfileSetupUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.prefsState.first().businessProfile
            _uiState.update {
                it.copy(
                    ownerName = saved.ownerName,
                    businessName = saved.businessName,
                    profilePhotoPath = saved.profilePhotoPath,
                    businessLogoPath = saved.businessLogoPath,
                )
            }
        }
    }

    fun onOwnerNameChange(value: String) {
        _uiState.update { it.copy(ownerName = value) }
    }

    fun onBusinessNameChange(value: String) {
        _uiState.update { it.copy(businessName = value) }
    }

    fun onProfilePhotoPicked(
        uri: Uri,
        onSuccess: () -> Unit,
        onError: () -> Unit,
    ) {
        viewModelScope.launch {
            val previousPath = _uiState.value.profilePhotoPath
            repository.importProfilePhoto(uri, previousPath)
                .onSuccess { localPath ->
                    _uiState.update { it.copy(profilePhotoPath = localPath) }
                    onSuccess()
                }
                .onFailure {
                    onError()
                }
        }
    }

    fun onBusinessLogoPicked(
        uri: Uri,
        onSuccess: () -> Unit,
        onError: () -> Unit,
    ) {
        viewModelScope.launch {
            val previousPath = _uiState.value.businessLogoPath
            repository.importBusinessLogo(uri, previousPath)
                .onSuccess { localPath ->
                    _uiState.update { it.copy(businessLogoPath = localPath) }
                    onSuccess()
                }
                .onFailure {
                    onError()
                }
        }
    }

    fun onRemoveProfilePhoto() {
        _uiState.update { it.copy(profilePhotoPath = null) }
    }

    fun onRemoveBusinessLogo() {
        _uiState.update { it.copy(businessLogoPath = null) }
    }

    fun saveProfile(onSaved: () -> Unit) {
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val current = _uiState.value
            repository.saveBusinessProfile(
                BusinessProfile(
                    ownerName = current.ownerName.trim(),
                    businessName = current.businessName.trim(),
                    profilePhotoPath = current.profilePhotoPath,
                    businessLogoPath = current.businessLogoPath,
                )
            )
            _uiState.update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    fun skipProfile(onSkipped: () -> Unit) {
        viewModelScope.launch {
            repository.skipProfileSetup()
            onSkipped()
        }
    }

    companion object {
        fun factory(repository: UserSettingsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ProfileSetupViewModel(repository) as T
                }
            }
    }
}
