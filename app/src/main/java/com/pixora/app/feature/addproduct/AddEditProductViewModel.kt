package com.pixora.app.feature.addproduct

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pixora.app.core.storage.ImageStorageManager
import com.pixora.app.data.repository.CategoryRepository
import com.pixora.app.data.repository.ProductRepository
import com.pixora.app.domain.model.CategoryOperationResult
import com.pixora.app.domain.model.CategoryWithCount
import com.pixora.app.domain.model.ProductOperationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class AddEditProductUiState(
    val isEditMode: Boolean = false,
    val isLoadingProduct: Boolean = false,
    val productNotFound: Boolean = false,
    val pickedImageUri: Uri? = null,
    val existingImageFile: File? = null,
    val imageError: String? = null,
    val name: String = "",
    val nameError: String? = null,
    val colorName: String = "",
    val colorNameError: String? = null,
    val selectedCategoryId: Long? = null,
    val categories: List<CategoryWithCount> = emptyList(),
    val isSaving: Boolean = false,
) {
    val hasSelectedImage: Boolean
        get() = pickedImageUri != null || existingImageFile != null

    val selectedCategoryName: String?
        get() = selectedCategoryId?.let { id ->
            categories.firstOrNull { it.id == id }?.name
        }
}

private data class ProductFormDraft(
    val isLoadingProduct: Boolean = false,
    val productNotFound: Boolean = false,
    val pickedImageUri: Uri? = null,
    val existingImageFile: File? = null,
    val imageError: String? = null,
    val name: String = "",
    val nameError: String? = null,
    val colorName: String = "",
    val colorNameError: String? = null,
    val selectedCategoryId: Long? = null,
    val isSaving: Boolean = false,
)

/**
 * Unified ViewModel for both Add Product (`productId == null`) and Edit Product (`productId != null`).
 * Enforces form validation, double-tap save guarding, inline category creation without form loss,
 * and atomic offline image + Room persistence via [ProductRepository].
 */
class AddEditProductViewModel(
    private val productId: Long?,
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val imageStorageManager: ImageStorageManager,
) : ViewModel() {

    private val isEditMode: Boolean = productId != null && productId > 0L

    private val draft = MutableStateFlow(
        ProductFormDraft(isLoadingProduct = isEditMode),
    )

    val uiState: StateFlow<AddEditProductUiState> = combine(
        draft,
        categoryRepository.categoriesWithCount,
    ) { form, categories ->
        // Keep category selection consistent if the referenced category no longer exists.
        val validCategoryId = form.selectedCategoryId?.takeIf { id ->
            categories.any { it.id == id }
        }
        AddEditProductUiState(
            isEditMode = isEditMode,
            isLoadingProduct = form.isLoadingProduct,
            productNotFound = form.productNotFound,
            pickedImageUri = form.pickedImageUri,
            existingImageFile = form.existingImageFile,
            imageError = form.imageError,
            name = form.name,
            nameError = form.nameError,
            colorName = form.colorName,
            colorNameError = form.colorNameError,
            selectedCategoryId = validCategoryId,
            categories = categories,
            isSaving = form.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AddEditProductUiState(
            isEditMode = isEditMode,
            isLoadingProduct = isEditMode,
        ),
    )

    init {
        if (isEditMode && productId != null) {
            loadExistingProduct(productId)
        }
    }

    private fun loadExistingProduct(id: Long) {
        viewModelScope.launch {
            val existing = runCatching {
                productRepository.observeProduct(id).first()
            }.getOrNull()

            if (existing == null) {
                draft.update {
                    it.copy(
                        isLoadingProduct = false,
                        productNotFound = true,
                    )
                }
            } else {
                val resolvedImage = runCatching {
                    imageStorageManager.resolveFile(existing.product.imagePath)
                }.getOrNull()?.takeIf { it.exists() }

                draft.update {
                    it.copy(
                        isLoadingProduct = false,
                        productNotFound = false,
                        existingImageFile = resolvedImage,
                        name = existing.product.name,
                        colorName = existing.product.colorName,
                        selectedCategoryId = existing.product.categoryId,
                    )
                }
            }
        }
    }

    fun onImagePicked(uri: Uri) {
        draft.update {
            it.copy(
                pickedImageUri = uri,
                imageError = null,
            )
        }
    }

    fun onRemoveImage() {
        draft.update {
            it.copy(
                pickedImageUri = null,
                existingImageFile = null,
                imageError = null,
            )
        }
    }

    fun onNameChange(value: String) {
        draft.update {
            it.copy(
                name = value,
                nameError = null,
            )
        }
    }

    fun onColorNameChange(value: String) {
        draft.update {
            it.copy(
                colorName = value,
                colorNameError = null,
            )
        }
    }

    fun onCategorySelected(categoryId: Long?) {
        draft.update { it.copy(selectedCategoryId = categoryId) }
    }

    /**
     * Creates a category inline from the Add/Edit Product form and auto-selects it
     * without clearing or resetting any other form fields.
     */
    fun createCategoryInline(
        rawName: String,
        onSuccess: (createdName: String) -> Unit,
        onValidationError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            when (val result = categoryRepository.addCategory(rawName)) {
                is CategoryOperationResult.Success -> {
                    draft.update { it.copy(selectedCategoryId = result.categoryId) }
                    onSuccess(rawName.trim())
                }
                is CategoryOperationResult.EmptyName -> onValidationError(result.message)
                is CategoryOperationResult.DuplicateName -> onValidationError(result.message)
                is CategoryOperationResult.DatabaseError -> onValidationError(result.message)
                CategoryOperationResult.NotFound -> onValidationError("Could not create category.")
            }
        }
    }

    fun saveProduct(
        imageRequiredMessage: String,
        nameRequiredMessage: String,
        colorRequiredMessage: String,
        onSaved: (wasEditMode: Boolean) -> Unit,
        onError: (String) -> Unit,
        onValidationError: () -> Unit = {},
    ) {
        val current = draft.value
        // Double-tap guard: never permit concurrent inserts or updates.
        if (current.isSaving || current.isLoadingProduct) return

        val trimmedName = current.name.trim()
        val trimmedColor = current.colorName.trim()
        val hasImage = current.pickedImageUri != null || current.existingImageFile != null

        val imageErr = if (!hasImage) imageRequiredMessage else null
        val nameErr = if (trimmedName.isEmpty()) nameRequiredMessage else null
        val colorErr = if (trimmedColor.isEmpty()) colorRequiredMessage else null

        if (imageErr != null || nameErr != null || colorErr != null) {
            draft.update {
                it.copy(
                    imageError = imageErr,
                    nameError = nameErr,
                    colorNameError = colorErr,
                )
            }
            onValidationError()
            return
        }

        val resolvedCategoryId = uiState.value.selectedCategoryId
        draft.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val result: ProductOperationResult = if (isEditMode && productId != null) {
                productRepository.updateProduct(
                    productId = productId,
                    name = trimmedName,
                    colorName = trimmedColor,
                    categoryId = resolvedCategoryId,
                    newImageUri = current.pickedImageUri,
                )
            } else {
                val sourceUri = current.pickedImageUri
                if (sourceUri == null) {
                    ProductOperationResult.ValidationError(imageRequiredMessage)
                } else {
                    productRepository.addProduct(
                        name = trimmedName,
                        colorName = trimmedColor,
                        categoryId = resolvedCategoryId,
                        sourceImageUri = sourceUri,
                    )
                }
            }

            when (result) {
                is ProductOperationResult.Success -> {
                    onSaved(isEditMode)
                }
                is ProductOperationResult.ValidationError -> {
                    draft.update { it.copy(isSaving = false) }
                    onError(result.message)
                }
                is ProductOperationResult.StorageError -> {
                    draft.update {
                        it.copy(
                            isSaving = false,
                            imageError = result.message,
                        )
                    }
                    onError(result.message)
                }
                is ProductOperationResult.DatabaseError -> {
                    draft.update { it.copy(isSaving = false) }
                    onError(result.message)
                }
                ProductOperationResult.NotFound -> {
                    draft.update {
                        it.copy(
                            isSaving = false,
                            productNotFound = true,
                        )
                    }
                    onError("This product is no longer in your catalogue.")
                }
            }
        }
    }

    companion object {
        fun factory(
            productId: Long?,
            productRepository: ProductRepository,
            categoryRepository: CategoryRepository,
            imageStorageManager: ImageStorageManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AddEditProductViewModel(
                    productId = productId,
                    productRepository = productRepository,
                    categoryRepository = categoryRepository,
                    imageStorageManager = imageStorageManager,
                ) as T
            }
        }
    }
}
