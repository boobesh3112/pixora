package com.pixora.app.feature.sharing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ImageNotSupported
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pixora.app.R
import com.pixora.app.core.audio.LocalSoundEffectManager
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.components.PixoraSubScreenTopBar
import com.pixora.app.core.components.PixoraSurfaceIconButton
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.sharing.ImageShareManager
import com.pixora.app.core.sharing.ShareErrorReason

@Composable
fun ReadyToShareScreen(
    viewModel: ReadyToShareViewModel,
    imageShareManager: ImageShareManager,
    onNavigateBack: () -> Unit,
    onShowPrivacyToast: () -> Unit,
    onShowErrorToast: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val soundEffects = LocalSoundEffectManager.current

    fun resolveErrorMessage(reason: ShareErrorReason): String = when (reason) {
        ShareErrorReason.EMPTY_SELECTION -> context.getString(R.string.error_share_empty)
        ShareErrorReason.MISSING_OR_UNREADABLE_FILES -> context.getString(R.string.error_share_missing_files)
        ShareErrorReason.URI_GENERATION_FAILED -> context.getString(R.string.error_share_uri_failed)
        ShareErrorReason.NO_COMPATIBLE_APP -> context.getString(R.string.error_share_no_app)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PixoraSubScreenTopBar(
                title = stringResource(R.string.ready_to_share_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    PixoraSurfaceIconButton(
                        icon = Icons.Outlined.VerifiedUser,
                        contentDescription = stringResource(R.string.cd_offline_privacy_shield),
                        onClick = onShowPrivacyToast,
                        tint = MaterialTheme.colorScheme.primary,
                        testTag = "ready_to_share_privacy_button",
                    )
                },
            )
        },
        bottomBar = {
            if (uiState.selectedItems.isNotEmpty()) {
                ReadyToShareBottomBar(
                    isPreparing = uiState.isPreparingShare,
                    enabled = uiState.canShare,
                    onShareClick = {
                        viewModel.shareSelectedProducts(
                            chooserTitle = context.getString(R.string.ready_to_share_chooser_title),
                            onLaunchChooser = { chooserIntent ->
                                val launchError = imageShareManager.launchChooser(
                                    context = context,
                                    chooserIntent = chooserIntent,
                                )
                                if (launchError != null) {
                                    onShowErrorToast(resolveErrorMessage(launchError))
                                } else {
                                    soundEffects?.playShare()
                                }
                            },
                            onError = { reason ->
                                onShowErrorToast(resolveErrorMessage(reason))
                            },
                        )
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (!uiState.isLoading && uiState.selectedItems.isEmpty()) {
                ReadyToShareEmptyState(
                    onBackToCart = onNavigateBack,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 24.dp),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    // 1. Selected Images Preview Section
                    SelectedImagesPreviewSection(
                        items = uiState.selectedItems,
                    )

                    // 2. Optional Customer Details Card
                    OptionalCustomerDetailsCard(
                        customerName = uiState.customerName,
                        customerPhone = uiState.customerPhone,
                        onCustomerNameChanged = viewModel::onCustomerNameChanged,
                        onCustomerPhoneChanged = viewModel::onCustomerPhoneChanged,
                    )

                    // 3. Muted Share Info Helper Note
                    ShareDestinationHelperNote()

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun SelectedImagesPreviewSection(
    items: List<ReadyToShareItemUi>,
) {
    val countLabel = if (items.size == 1) {
        stringResource(R.string.ready_to_share_images_count_one)
    } else {
        stringResource(R.string.ready_to_share_images_count_many, items.size)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ready_to_share_preview_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ready_to_share_thumbnail_row"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(
                items = items,
                key = { it.product.id },
            ) { item ->
                SelectedProductThumbnailCard(item = item)
            }
        }
    }
}

@Composable
private fun SelectedProductThumbnailCard(
    item: ReadyToShareItemUi,
) {
    val context = LocalContext.current
    Surface(
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        modifier = Modifier.size(96.dp),
    ) {
        if (item.thumbnailFile != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.thumbnailFile)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(
                    R.string.cd_product_photo,
                    item.product.name,
                    item.product.colorName,
                ),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(PixoraRadii.Xl),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ImageNotSupported,
                    contentDescription = stringResource(
                        R.string.cd_product_photo,
                        item.product.name,
                        item.product.colorName,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
private fun OptionalCustomerDetailsCard(
    customerName: String,
    customerPhone: String,
    onCustomerNameChanged: (String) -> Unit,
    onCustomerPhoneChanged: (String) -> Unit,
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f),
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        cursorColor = MaterialTheme.colorScheme.primary,
    )

    Surface(
        shape = PixoraRadii.Xxl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.ready_to_share_customer_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.ready_to_share_customer_helper),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.ready_to_share_customer_name_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = customerName,
                    onValueChange = onCustomerNameChanged,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ready_to_share_customer_name_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    singleLine = true,
                    shape = PixoraRadii.Xl,
                    colors = fieldColors,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ready_to_share_customer_name_input"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.ready_to_share_customer_phone_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = onCustomerPhoneChanged,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ready_to_share_customer_phone_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    singleLine = true,
                    shape = PixoraRadii.Xl,
                    colors = fieldColors,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ready_to_share_customer_phone_input"),
                )
            }
        }
    }
}

@Composable
private fun ShareDestinationHelperNote() {
    Surface(
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.70f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(20.dp),
            )
            Text(
                text = stringResource(R.string.ready_to_share_info_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReadyToShareBottomBar(
    isPreparing: Boolean,
    enabled: Boolean,
    onShareClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                PixoraGradientButton(
                    text = stringResource(
                        if (isPreparing) R.string.ready_to_share_preparing else R.string.ready_to_share_cta,
                    ),
                    leadingIcon = Icons.Outlined.Share,
                    enabled = enabled,
                    onClick = onShareClick,
                    testTag = "ready_to_share_cta_button",
                    modifier = Modifier.widthIn(max = 600.dp),
                )
            }
        }
    }
}

@Composable
private fun ReadyToShareEmptyState(
    onBackToCart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = PixoraRadii.Xxl,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
                Text(
                    text = stringResource(R.string.ready_to_share_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.ready_to_share_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                PixoraGradientButton(
                    text = stringResource(R.string.ready_to_share_back_to_cart),
                    onClick = onBackToCart,
                    fillWidth = false,
                    testTag = "ready_to_share_back_to_cart_button",
                )
            }
        }
    }
}
