package com.pixora.app.feature.sharing

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.core.sharing.ImageShareManager
import com.pixora.app.core.sharing.ShareDispatchResult
import com.pixora.app.core.sharing.ShareErrorReason
import com.pixora.app.core.sharing.VerifiedImagesResult
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.data.local.entity.ProductEntity
import com.pixora.app.data.repository.CartRepository
import com.pixora.app.data.repository.ShareHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class ReadyToShareItemUi(
    val product: ProductEntity,
    val thumbnailFile: File?,
)

data class ReadyToShareUiState(
    val isLoading: Boolean = true,
    val selectedItems: List<ReadyToShareItemUi> = emptyList(),
    val customerName: String = "",
    val customerPhone: String = "",
    val isPreparingShare: Boolean = false,
) {
    val selectedCount: Int get() = selectedItems.size
    val canShare: Boolean get() = selectedItems.isNotEmpty() && !isPreparingShare
}

class ReadyToShareViewModel(
    private val cartRepository: CartRepository,
    private val shareHistoryRepository: ShareHistoryRepository,
    private val imageStorageManager: ImageStorageManager,
    private val imageShareManager: ImageShareManager,
) : ViewModel() {

    private val customerNameFlow = MutableStateFlow("")
    private val customerPhoneFlow = MutableStateFlow("")
    private val isPreparingShareFlow = MutableStateFlow(false)

    val uiState: StateFlow<ReadyToShareUiState> = combine(
        cartRepository.cartItems,
        customerNameFlow,
        customerPhoneFlow,
        isPreparingShareFlow,
    ) { cartItems, customerName, customerPhone, isPreparing ->
        val selectedUiItems = cartItems
            .filter { it.cartItem.isSelected }
            .map { cartItem ->
                val resolvedThumb = resolvePreviewFile(
                    thumbnailPath = cartItem.product.thumbnailPath,
                    imagePath = cartItem.product.imagePath,
                )
                ReadyToShareItemUi(
                    product = cartItem.product,
                    thumbnailFile = resolvedThumb,
                )
            }

        ReadyToShareUiState(
            isLoading = false,
            selectedItems = selectedUiItems,
            customerName = customerName,
            customerPhone = customerPhone,
            isPreparingShare = isPreparing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReadyToShareUiState(),
    )

    fun onCustomerNameChanged(value: String) {
        customerNameFlow.value = value
    }

    fun onCustomerPhoneChanged(value: String) {
        customerPhoneFlow.value = value
    }

    /**
     * Verifies all selected full-resolution image files on IO, logs a local "Share Initiated"
     * entry in Room, constructs a secure FileProvider ACTION_SEND_MULTIPLE chooser intent,
     * and dispatches it via [onLaunchChooser].
     *
     * Never clears the shopping cart automatically.
     */
    fun shareSelectedProducts(
        chooserTitle: String,
        onLaunchChooser: (Intent) -> Unit,
        onError: (ShareErrorReason) -> Unit,
    ) {
        if (isPreparingShareFlow.value) return
        val currentProducts = uiState.value.selectedItems.map { it.product }
        if (currentProducts.isEmpty()) {
            onError(ShareErrorReason.EMPTY_SELECTION)
            return
        }

        isPreparingShareFlow.value = true
        viewModelScope.launch {
            try {
                when (val verification = imageShareManager.verifySelectedImages(currentProducts)) {
                    is VerifiedImagesResult.Error -> {
                        onError(verification.reason)
                    }
                    is VerifiedImagesResult.Verified -> {
                        val historyId = shareHistoryRepository.recordShareInitiated(
                            sharedProductIds = verification.products.map { it.id },
                            sharedProductNames = verification.products.map { it.name },
                            customerName = customerNameFlow.value,
                            customerPhone = customerPhoneFlow.value,
                            destinationLabel = ShareHistoryRepository.DEFAULT_DESTINATION,
                        )

                        when (
                            val dispatch = imageShareManager.buildMultiImageChooserIntent(
                                verifiedFiles = verification.files,
                                historyId = historyId,
                                chooserTitle = chooserTitle,
                            )
                        ) {
                            is ShareDispatchResult.Error -> {
                                onError(dispatch.reason)
                            }
                            is ShareDispatchResult.Ready -> {
                                onLaunchChooser(dispatch.chooserIntent)
                            }
                        }
                    }
                }
            } finally {
                isPreparingShareFlow.value = false
            }
        }
    }

    private fun resolvePreviewFile(thumbnailPath: String, imagePath: String): File? {
        val thumb = thumbnailPath.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { imageStorageManager.resolveFile(path) }.getOrNull()
        }
        if (thumb != null && thumb.exists()) return thumb
        return imagePath.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { imageStorageManager.resolveFile(path) }.getOrNull()
        }?.takeIf { it.exists() }
    }

    companion object {
        fun factory(
            cartRepository: CartRepository,
            shareHistoryRepository: ShareHistoryRepository,
            imageStorageManager: ImageStorageManager,
            imageShareManager: ImageShareManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ReadyToShareViewModel(
                    cartRepository = cartRepository,
                    shareHistoryRepository = shareHistoryRepository,
                    imageStorageManager = imageStorageManager,
                    imageShareManager = imageShareManager,
                ) as T
            }
        }
    }
}
