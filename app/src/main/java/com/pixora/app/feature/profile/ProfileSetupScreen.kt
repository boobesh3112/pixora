package com.pixora.app.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.pixora.app.R
import com.pixora.app.core.audio.LocalSoundEffectManager
import com.pixora.app.core.components.PixoraDeleteWarningDialog
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.components.PixoraSubScreenTopBar
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import java.io.File

private enum class ProfilePhotoRemovalTarget {
    PROFILE_PHOTO,
    BUSINESS_LOGO,
}

@Composable
fun ProfileSetupScreen(
    viewModel: ProfileSetupViewModel,
    isEditMode: Boolean,
    onNavigateBack: () -> Unit,
    onComplete: () -> Unit,
    onShowSuccessToast: (String) -> Unit,
    onShowErrorToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val soundEffects = LocalSoundEffectManager.current
    var photoRemovalTarget by remember { mutableStateOf<ProfilePhotoRemovalTarget?>(null) }

    val photoSavedMsg = stringResource(R.string.toast_photo_updated)
    val photoErrorMsg = stringResource(R.string.toast_photo_error)
    val profileSavedMsg = stringResource(R.string.toast_profile_saved)

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onProfilePhotoPicked(
                uri = uri,
                onSuccess = { onShowSuccessToast(photoSavedMsg) },
                onError = { onShowErrorToast(photoErrorMsg) },
            )
        }
    }

    val businessLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onBusinessLogoPicked(
                uri = uri,
                onSuccess = { onShowSuccessToast(photoSavedMsg) },
                onError = { onShowErrorToast(photoErrorMsg) },
            )
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_setup_screen"),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            PixoraSubScreenTopBar(
                title = stringResource(
                    if (isEditMode) R.string.profile_edit_title else R.string.profile_setup_title
                ),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (!isEditMode) {
                        TextButton(
                            onClick = { viewModel.skipProfile(onComplete) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("profile_skip_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_skip),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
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
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        PixoraGradientButton(
                            text = stringResource(
                                if (isEditMode) R.string.action_save_changes else R.string.action_save_continue
                            ),
                            enabled = !uiState.isSaving,
                            onClick = {
                                viewModel.saveProfile {
                                    onShowSuccessToast(profileSavedMsg)
                                    onComplete()
                                }
                            },
                            testTag = "profile_save_button",
                            modifier = Modifier.widthIn(max = 540.dp),
                        )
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.profile_setup_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Dual Visual Pickers (Circular Profile Photo + Rounded-Square Business Logo)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ProfileImagePickerCard(
                        label = stringResource(R.string.profile_photo_label),
                        contentDescription = stringResource(R.string.cd_pick_profile_photo),
                        imagePath = uiState.profilePhotoPath,
                        placeholderIcon = Icons.Outlined.Person,
                        imageShape = PixoraRadii.Full,
                        badgeOffsetX = 0.dp,
                        badgeOffsetY = 0.dp,
                        onClick = {
                            profilePhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemoveClick = {
                            photoRemovalTarget = ProfilePhotoRemovalTarget.PROFILE_PHOTO
                        },
                        testTag = "pick_profile_photo_card",
                        removeTestTag = "remove_profile_photo_button",
                        modifier = Modifier.weight(1f),
                    )

                    ProfileImagePickerCard(
                        label = stringResource(R.string.business_logo_label),
                        contentDescription = stringResource(R.string.cd_pick_business_logo),
                        imagePath = uiState.businessLogoPath,
                        placeholderIcon = Icons.Outlined.Storefront,
                        imageShape = PixoraRadii.Lg,
                        badgeOffsetX = 4.dp,
                        badgeOffsetY = 4.dp,
                        onClick = {
                            businessLogoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemoveClick = {
                            photoRemovalTarget = ProfilePhotoRemovalTarget.BUSINESS_LOGO
                        },
                        testTag = "pick_business_logo_card",
                        removeTestTag = "remove_business_logo_button",
                        modifier = Modifier.weight(1f),
                    )
                }

                // Name & Business Name Form Inputs
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    ProfileInputField(
                        label = stringResource(R.string.your_name_label),
                        placeholder = stringResource(R.string.your_name_placeholder),
                        value = uiState.ownerName,
                        onValueChange = viewModel::onOwnerNameChange,
                        leadingIcon = Icons.Outlined.Person,
                        imeAction = ImeAction.Next,
                        testTag = "owner_name_input",
                    )

                    ProfileInputField(
                        label = stringResource(R.string.business_name_label),
                        placeholder = stringResource(R.string.business_name_placeholder),
                        value = uiState.businessName,
                        onValueChange = viewModel::onBusinessNameChange,
                        leadingIcon = Icons.Outlined.Storefront,
                        imeAction = ImeAction.Done,
                        testTag = "business_name_input",
                    )
                }

                // Offline Privacy Pill Note
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = PixoraRadii.Full,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.profile_privacy_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.size(8.dp))
            }
        }
    }
    // Universal Delete Warning Dialog — Remove Saved Profile Photo / Business Logo
    val activeRemovalTarget = photoRemovalTarget
    if (activeRemovalTarget != null) {
        PixoraDeleteWarningDialog(
            title = stringResource(R.string.delete_warning_remove_photo_title),
            message = stringResource(R.string.delete_warning_remove_photo_body),
            confirmLabel = stringResource(R.string.action_remove),
            icon = Icons.Outlined.DeleteOutline,
            cancelTestTag = "remove_profile_photo_cancel_button",
            confirmTestTag = "remove_profile_photo_confirm_button",
            onDismiss = { photoRemovalTarget = null },
            onConfirm = {
                photoRemovalTarget = null
                when (activeRemovalTarget) {
                    ProfilePhotoRemovalTarget.PROFILE_PHOTO -> viewModel.onRemoveProfilePhoto()
                    ProfilePhotoRemovalTarget.BUSINESS_LOGO -> viewModel.onRemoveBusinessLogo()
                }
                soundEffects?.playRemove()
            },
        )
    }
}

@Composable
private fun ProfileImagePickerCard(
    label: String,
    contentDescription: String,
    imagePath: String?,
    placeholderIcon: ImageVector,
    imageShape: Shape,
    badgeOffsetX: androidx.compose.ui.unit.Dp,
    badgeOffsetY: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
    testTag: String,
    removeTestTag: String,
    modifier: Modifier = Modifier,
) {
    val imageFile = imagePath?.let(::File)?.takeIf { it.exists() }
    Surface(
        onClick = onClick,
        shape = PixoraRadii.Xxl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
        ),
        modifier = modifier.testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(modifier = Modifier.size(96.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(imageShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f),
                            shape = imageShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (imageFile != null) {
                        AsyncImage(
                            model = imageFile,
                            contentDescription = contentDescription,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = placeholderIcon,
                            contentDescription = contentDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }

                // Remove photo button when a saved image exists (guarded by warning dialog)
                if (imageFile != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                            .size(28.dp)
                            .clip(PixoraRadii.Full)
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = PixoraRadii.Full,
                            )
                            .clickable(
                                role = Role.Button,
                                onClick = onRemoveClick,
                            )
                            .testTag(removeTestTag),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_remove_photo),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                // Gradient Camera Badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = badgeOffsetX, y = badgeOffsetY)
                        .size(32.dp)
                        .clip(PixoraRadii.Full)
                        .background(PixoraGradients.primaryHorizontal)
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = PixoraRadii.Full,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = PixoraTheme.extendedColors.onBrandGradient,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ProfileInputField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    leadingIcon: ImageVector,
    imeAction: ImeAction,
    testTag: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = PixoraRadii.Md,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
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
                .testTag(testTag),
        )
    }
}
