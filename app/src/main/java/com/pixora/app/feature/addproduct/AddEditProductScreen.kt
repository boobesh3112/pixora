package com.pixora.app.feature.addproduct

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pixora.app.R
import com.pixora.app.core.audio.LocalSoundEffectManager
import com.pixora.app.core.components.PixoraDeleteWarningDialog
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.components.PixoraSubScreenTopBar
import com.pixora.app.core.design.PixoraBrandBlue
import com.pixora.app.core.design.PixoraBrandViolet
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.domain.model.CategoryWithCount
import com.pixora.app.feature.categories.CategoryNameDialog
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    viewModel: AddEditProductViewModel,
    onNavigateBack: () -> Unit,
    onProductSaved: (wasEditMode: Boolean) -> Unit,
    onShowSuccessToast: (String) -> Unit,
    onShowErrorToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val soundEffects = LocalSoundEffectManager.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryError by remember { mutableStateOf<String?>(null) }
    var isCreatingCategory by remember { mutableStateOf(false) }
    var showPhotoRecoverySheet by remember { mutableStateOf(false) }
    var showRemoveImageWarning by remember { mutableStateOf(false) }

    val imageRequiredMsg = stringResource(R.string.add_product_error_image_required)
    val nameRequiredMsg = stringResource(R.string.add_product_error_name_required)
    val colorRequiredMsg = stringResource(R.string.add_product_error_color_required)
    val noCategoryLabel = stringResource(R.string.categories_no_category)

    // Primary zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onImagePicked(uri)
        }
    }

    // Automatic zero-permission fallback for older devices without system Photo Picker
    val fallbackGetContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            viewModel.onImagePicked(uri)
        }
    }

    fun launchProductImagePicker() {
        val isPickerAvailable = runCatching {
            ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)
        }.getOrDefault(false)

        if (isPickerAvailable) {
            val launched = runCatching {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            }
            if (launched.isSuccess) return
        }

        // Fallback to standard GetContent("image/*") — still requires zero storage permissions
        try {
            fallbackGetContentLauncher.launch("image/*")
        } catch (_: ActivityNotFoundException) {
            showPhotoRecoverySheet = true
        } catch (_: SecurityException) {
            showPhotoRecoverySheet = true
        } catch (_: Exception) {
            showPhotoRecoverySheet = true
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("add_edit_product_screen"),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            PixoraSubScreenTopBar(
                title = stringResource(
                    if (uiState.isEditMode) R.string.edit_product_title else R.string.add_product_title,
                ),
                onNavigateBack = {
                    if (!uiState.isSaving) onNavigateBack()
                },
                useCloseIcon = !uiState.isEditMode,
            )
        },
        bottomBar = {
            if (!uiState.isLoadingProduct && !uiState.productNotFound) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            SaveProductPrimaryButton(
                                text = stringResource(
                                    if (uiState.isEditMode) {
                                        R.string.add_product_update_cta
                                    } else {
                                        R.string.add_product_save_cta
                                    },
                                ),
                                isSaving = uiState.isSaving,
                                onClick = {
                                    viewModel.saveProduct(
                                        imageRequiredMessage = imageRequiredMsg,
                                        nameRequiredMessage = nameRequiredMsg,
                                        colorRequiredMessage = colorRequiredMsg,
                                        onSaved = onProductSaved,
                                        onError = onShowErrorToast,
                                        onValidationError = { soundEffects?.playError() },
                                    )
                                },
                                modifier = Modifier.widthIn(max = 540.dp),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                uiState.isLoadingProduct -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                uiState.productNotFound -> {
                    Surface(
                        shape = PixoraRadii.Xl,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 540.dp)
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = stringResource(R.string.product_not_found_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.product_not_found_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            PixoraGradientButton(
                                text = stringResource(R.string.action_back),
                                onClick = onNavigateBack,
                                fillWidth = false,
                                testTag = "edit_product_not_found_back_button",
                            )
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 540.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        // 1. Select Product Image (Exact Stitch dashed placeholder or 4:3 preview)
                        ProductImagePickerSection(
                            pickedImageUri = uiState.pickedImageUri,
                            existingImageFile = uiState.existingImageFile,
                            errorMessage = uiState.imageError,
                            enabled = !uiState.isSaving,
                            onSelectImageClick = ::launchProductImagePicker,
                            onRemoveImageClick = { showRemoveImageWarning = true },
                        )

                        // 2. Product Name * (Required)
                        ProductFormTextField(
                            label = stringResource(R.string.add_product_name_label),
                            placeholder = stringResource(R.string.add_product_name_placeholder),
                            value = uiState.name,
                            errorMessage = uiState.nameError,
                            enabled = !uiState.isSaving,
                            imeAction = ImeAction.Next,
                            onValueChange = viewModel::onNameChange,
                            inputTestTag = "add_product_name_input",
                            errorTestTag = "add_product_name_error",
                        )

                        // 3. Colour Name * (Required — free descriptive text)
                        ProductFormTextField(
                            label = stringResource(R.string.add_product_color_label),
                            placeholder = stringResource(R.string.add_product_color_placeholder),
                            value = uiState.colorName,
                            errorMessage = uiState.colorNameError,
                            enabled = !uiState.isSaving,
                            imeAction = ImeAction.Done,
                            onValueChange = viewModel::onColorNameChange,
                            inputTestTag = "add_product_color_input",
                            errorTestTag = "add_product_color_error",
                        )

                        // 4. Category (Optional) — live Room dropdown + inline "+ New Category"
                        ProductCategoryDropdownSection(
                            selectedCategoryId = uiState.selectedCategoryId,
                            selectedLabel = uiState.selectedCategoryName ?: noCategoryLabel,
                            categories = uiState.categories,
                            expanded = categoryMenuExpanded,
                            enabled = !uiState.isSaving,
                            onExpandedChange = { categoryMenuExpanded = it },
                            onSelectCategory = { id ->
                                categoryMenuExpanded = false
                                viewModel.onCategorySelected(id)
                            },
                            onOpenNewCategoryDialog = {
                                categoryMenuExpanded = false
                                newCategoryName = ""
                                newCategoryError = null
                                showNewCategoryDialog = true
                            },
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    // Inline "+ New Category" Dialog (preserves all entered product form inputs)
    if (showNewCategoryDialog) {
        CategoryNameDialog(
            title = stringResource(R.string.categories_dialog_add_title),
            confirmLabel = stringResource(R.string.categories_dialog_create),
            name = newCategoryName,
            errorMessage = newCategoryError,
            isSubmitting = isCreatingCategory,
            onNameChange = {
                newCategoryName = it
                newCategoryError = null
            },
            onDismiss = {
                showNewCategoryDialog = false
                newCategoryError = null
            },
            onConfirm = {
                if (isCreatingCategory) return@CategoryNameDialog
                isCreatingCategory = true
                viewModel.createCategoryInline(
                    rawName = newCategoryName,
                    onSuccess = { created ->
                        isCreatingCategory = false
                        showNewCategoryDialog = false
                        newCategoryName = ""
                        newCategoryError = null
                        onShowSuccessToast(
                            context.getString(R.string.toast_category_created, created),
                        )
                    },
                    onValidationError = { errorMsg ->
                        isCreatingCategory = false
                        newCategoryError = errorMsg
                        soundEffects?.playError()
                    },
                )
            },
        )
    }

    // Universal Delete Warning Dialog — Remove Selected Photo
    if (showRemoveImageWarning) {
        PixoraDeleteWarningDialog(
            title = stringResource(R.string.delete_warning_remove_photo_title),
            message = stringResource(R.string.delete_warning_remove_photo_body),
            confirmLabel = stringResource(R.string.action_remove),
            icon = Icons.Outlined.DeleteOutline,
            cancelTestTag = "remove_product_photo_cancel_button",
            confirmTestTag = "remove_product_photo_confirm_button",
            onDismiss = { showRemoveImageWarning = false },
            onConfirm = {
                showRemoveImageWarning = false
                viewModel.onRemoveImage()
                soundEffects?.playRemove()
            },
        )
    }

    // Graceful Photo Picker Recovery Sheet (only triggered if system picker throws an exception)
    if (showPhotoRecoverySheet) {
        PhotoAccessRecoverySheet(
            onDismiss = { showPhotoRecoverySheet = false },
            onRetryPicker = ::launchProductImagePicker,
            onOpenAppSettings = {
                runCatching {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(intent)
                }
            },
        )
    }
}

@Composable
private fun ProductImagePickerSection(
    pickedImageUri: Uri?,
    existingImageFile: File?,
    errorMessage: String?,
    enabled: Boolean,
    onSelectImageClick: () -> Unit,
    onRemoveImageClick: () -> Unit,
) {
    val context = LocalContext.current
    val previewModel: Any? = pickedImageUri ?: existingImageFile?.takeIf { it.exists() }
    val dashColor = if (errorMessage != null) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (previewModel == null) {
            // Stitch Empty Dashed Upload Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_product_image_placeholder")
                    .clip(PixoraRadii.Xxl)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .drawBehind {
                        val strokeWidth = 2.dp.toPx()
                        val cornerRadiusPx = 28.dp.toPx()
                        drawRoundRect(
                            color = dashColor,
                            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                            style = Stroke(
                                width = strokeWidth,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(18f, 12f),
                                    0f,
                                ),
                            ),
                        )
                    }
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onSelectImageClick,
                    )
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(PixoraRadii.Full)
                            .background(PixoraGradients.tonalAccentButton)
                            .border(
                                width = 1.dp,
                                color = PixoraTheme.extendedColors.cardAccentBorder,
                                shape = PixoraRadii.Full,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    Surface(
                        onClick = onSelectImageClick,
                        enabled = enabled,
                        shape = PixoraRadii.Full,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f),
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("add_product_select_image_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.add_product_select_image),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.add_product_image_helper),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            // Stitch Picked / Existing Image Preview Card
            Surface(
                shape = PixoraRadii.Xxl,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_product_image_preview_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(PixoraRadii.Xl)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(previewModel)
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(R.string.cd_selected_product_preview),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onSelectImageClick,
                            enabled = enabled,
                            shape = PixoraRadii.Full,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("add_product_change_image_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.add_product_change_image),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            onClick = onRemoveImageClick,
                            enabled = enabled,
                            shape = PixoraRadii.Full,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("add_product_remove_image_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.add_product_remove_image),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .testTag("add_product_image_error"),
            )
        }
    }
}

@Composable
private fun ProductFormTextField(
    label: String,
    placeholder: String,
    value: String,
    errorMessage: String?,
    enabled: Boolean,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit,
    inputTestTag: String,
    errorTestTag: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            enabled = enabled,
            isError = errorMessage != null,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            supportingText = if (errorMessage != null) {
                {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag(errorTestTag),
                    )
                }
            } else {
                null
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = PixoraRadii.Lg,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f),
                errorBorderColor = MaterialTheme.colorScheme.error,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = imeAction,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(inputTestTag),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductCategoryDropdownSection(
    selectedCategoryId: Long?,
    selectedLabel: String,
    categories: List<CategoryWithCount>,
    expanded: Boolean,
    enabled: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onOpenNewCategoryDialog: () -> Unit,
) {
    val noCategoryLabel = stringResource(R.string.categories_no_category)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.add_product_category_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            TextButton(
                onClick = onOpenNewCategoryDialog,
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("add_product_quick_new_category_button"),
            ) {
                Text(
                    text = stringResource(R.string.add_product_new_category),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { if (enabled) onExpandedChange(it) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                enabled = enabled,
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Category,
                        contentDescription = null,
                        tint = if (selectedCategoryId != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = PixoraRadii.Lg,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f),
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = enabled)
                    .fillMaxWidth()
                    .testTag("add_product_category_dropdown"),
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
                shape = PixoraRadii.Lg,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = noCategoryLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selectedCategoryId == null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    onClick = { onSelectCategory(null) },
                    modifier = Modifier.testTag("category_dropdown_no_category"),
                )

                categories.forEach { category ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selectedCategoryId == category.id) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        },
                        onClick = { onSelectCategory(category.id) },
                        modifier = Modifier.testTag("category_dropdown_item_${category.id}"),
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                )

                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.add_product_new_category),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = onOpenNewCategoryDialog,
                    modifier = Modifier.testTag("category_dropdown_new_category"),
                )
            }
        }
    }
}

@Composable
private fun SaveProductPrimaryButton(
    text: String,
    isSaving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = PixoraRadii.Full
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("add_product_save_button")
            .shadow(
                elevation = if (isSaving) 2.dp else 8.dp,
                shape = shape,
                ambientColor = PixoraBrandBlue.copy(alpha = 0.25f),
                spotColor = PixoraBrandViolet.copy(alpha = 0.30f),
            )
            .clip(shape)
            .background(
                brush = PixoraGradients.primaryHorizontal,
                alpha = if (isSaving) 0.72f else 1f,
            )
            .clickable(
                enabled = !isSaving,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = PixoraTheme.extendedColors.onBrandGradient),
                onClick = onClick,
            )
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    color = PixoraTheme.extendedColors.onBrandGradient,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.add_product_saving),
                    style = MaterialTheme.typography.labelLarge,
                    color = PixoraTheme.extendedColors.onBrandGradient,
                )
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = PixoraTheme.extendedColors.onBrandGradient,
                )
            }
        }
    }
}
