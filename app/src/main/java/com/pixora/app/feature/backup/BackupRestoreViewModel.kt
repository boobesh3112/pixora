package com.pixora.app.feature.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.core.backup.BackupError
import com.pixora.app.core.backup.BackupInspectionResult
import com.pixora.app.core.backup.BackupOperationResult
import com.pixora.app.core.backup.BackupProgress
import com.pixora.app.core.backup.BackupSummaryStats
import com.pixora.app.core.backup.LocalBackupManager
import com.pixora.app.core.backup.SelectedBackupFileInfo
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.core.storage.PixoraPreferences
import com.pixora.app.data.local.dao.CategoryDao
import com.pixora.app.data.local.dao.ProductDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Arrays
import java.util.Date
import java.util.Locale

sealed interface BackupModalState {
    data object None : BackupModalState
    data object CreatePassword : BackupModalState
    data class RestoreConfirm(
        val fileInfo: SelectedBackupFileInfo,
        val inlineError: BackupError? = null,
    ) : BackupModalState

    data class InProgress(
        val isRestore: Boolean,
        val progress: BackupProgress,
    ) : BackupModalState

    data class Success(
        val isRestore: Boolean,
        val stats: BackupSummaryStats,
    ) : BackupModalState
}

data class BackupRestoreUiState(
    val productCount: Int = 0,
    val categoryCount: Int = 0,
    val lastBackupFormattedDate: String? = null,
    val lastBackupFormattedSize: String? = null,
    val modalState: BackupModalState = BackupModalState.None,
)

class BackupRestoreViewModel(
    private val localBackupManager: LocalBackupManager,
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val preferences: PixoraPreferences,
) : ViewModel() {

    private val modalStateFlow = MutableStateFlow<BackupModalState>(BackupModalState.None)

    // Held transiently in memory ONLY between CreatePassword confirmation and SAF destination selection.
    // Always wiped immediately on use, cancel, or ViewModel clear; never persisted to disk.
    private var pendingExportPassword: CharArray? = null

    val uiState: StateFlow<BackupRestoreUiState> = combine(
        productDao.observeProductCount(),
        categoryDao.observeCategoryCount(),
        preferences.stateFlow,
        modalStateFlow,
    ) { productCount, categoryCount, prefs, modal ->
        val formattedDate = prefs.lastBackupTimestamp?.let(::formatBackupDate)
        val formattedSize = prefs.lastBackupSizeBytes?.let(ImageStorageManager::formatStorageBytes)

        BackupRestoreUiState(
            productCount = productCount,
            categoryCount = categoryCount,
            lastBackupFormattedDate = formattedDate,
            lastBackupFormattedSize = formattedSize,
            modalState = modal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackupRestoreUiState(),
    )

    fun defaultBackupFileName(): String = localBackupManager.buildDefaultBackupFileName()

    fun openCreatePasswordModal() {
        wipePendingExportPassword()
        modalStateFlow.value = BackupModalState.CreatePassword
    }

    fun dismissModal() {
        if (modalStateFlow.value is BackupModalState.InProgress) return
        wipePendingExportPassword()
        modalStateFlow.value = BackupModalState.None
    }

    /**
     * Stores the validated passphrase transiently in a [CharArray] and triggers the SAF
     * `CreateDocument` picker for `.pxb` export.
     */
    fun prepareExportWithPassword(
        password: CharArray,
        onLaunchCreateDocument: (suggestedFileName: String) -> Unit,
    ) {
        wipePendingExportPassword()
        pendingExportPassword = password.copyOf()
        Arrays.fill(password, '\u0000')
        modalStateFlow.value = BackupModalState.None
        onLaunchCreateDocument(defaultBackupFileName())
    }

    fun onExportDestinationPicked(
        uri: Uri?,
        onBackupCompleted: () -> Unit,
        onError: (BackupError) -> Unit,
    ) {
        val password = pendingExportPassword
        pendingExportPassword = null

        if (uri == null || password == null) {
            password?.let { Arrays.fill(it, '\u0000') }
            return
        }

        modalStateFlow.value = BackupModalState.InProgress(
            isRestore = false,
            progress = BackupProgress(0.05f, "Encrypting backup…"),
        )

        viewModelScope.launch {
            val result = localBackupManager.exportEncryptedBackup(
                destinationUri = uri,
                password = password,
                onProgress = { progress ->
                    modalStateFlow.value = BackupModalState.InProgress(
                        isRestore = false,
                        progress = progress,
                    )
                },
            )
            when (result) {
                is BackupOperationResult.Success -> {
                    modalStateFlow.value = BackupModalState.Success(
                        isRestore = false,
                        stats = result.stats,
                    )
                    onBackupCompleted()
                }
                is BackupOperationResult.Failure -> {
                    modalStateFlow.value = BackupModalState.None
                    onError(result.error)
                }
            }
        }
    }

    fun onRestoreFilePicked(
        uri: Uri?,
        onError: (BackupError) -> Unit,
    ) {
        if (uri == null) return
        viewModelScope.launch {
            when (val inspection = localBackupManager.inspectSelectedBackupFile(uri)) {
                is BackupInspectionResult.Valid -> {
                    modalStateFlow.value = BackupModalState.RestoreConfirm(
                        fileInfo = inspection.fileInfo,
                        inlineError = null,
                    )
                }
                is BackupInspectionResult.Invalid -> {
                    modalStateFlow.value = BackupModalState.None
                    onError(inspection.error)
                }
            }
        }
    }

    fun startRestoreWithPassword(
        fileInfo: SelectedBackupFileInfo,
        password: CharArray,
        onRestoreCompleted: () -> Unit,
        onError: (BackupError) -> Unit,
        onInlineError: (BackupError) -> Unit = {},
    ) {
        modalStateFlow.value = BackupModalState.InProgress(
            isRestore = true,
            progress = BackupProgress(0.08f, "Decrypting backup…"),
        )

        viewModelScope.launch {
            val result = localBackupManager.restoreEncryptedBackup(
                sourceUri = fileInfo.uri,
                password = password,
                onProgress = { progress ->
                    modalStateFlow.value = BackupModalState.InProgress(
                        isRestore = true,
                        progress = progress,
                    )
                },
            )

            when (result) {
                is BackupOperationResult.Success -> {
                    modalStateFlow.value = BackupModalState.Success(
                        isRestore = true,
                        stats = result.stats,
                    )
                    onRestoreCompleted()
                }
                is BackupOperationResult.Failure -> {
                    if (result.error == BackupError.WRONG_PASSWORD_OR_CORRUPTED) {
                        // Return to Restore Confirmation sheet with inline error so user can retry immediately
                        modalStateFlow.value = BackupModalState.RestoreConfirm(
                            fileInfo = fileInfo,
                            inlineError = result.error,
                        )
                        onInlineError(result.error)
                    } else {
                        modalStateFlow.value = BackupModalState.None
                        onError(result.error)
                    }
                }
            }
        }
    }

    private fun wipePendingExportPassword() {
        pendingExportPassword?.let { Arrays.fill(it, '\u0000') }
        pendingExportPassword = null
    }

    private fun formatBackupDate(epochMillis: Long): String {
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochMillis))
    }

    override fun onCleared() {
        super.onCleared()
        wipePendingExportPassword()
    }

    companion object {
        fun factory(
            localBackupManager: LocalBackupManager,
            productDao: ProductDao,
            categoryDao: CategoryDao,
            preferences: PixoraPreferences,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BackupRestoreViewModel(
                    localBackupManager = localBackupManager,
                    productDao = productDao,
                    categoryDao = categoryDao,
                    preferences = preferences,
                ) as T
            }
        }
    }
}
