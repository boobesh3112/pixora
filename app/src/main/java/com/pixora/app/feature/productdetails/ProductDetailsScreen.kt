package com.pixora.app.feature.productdetails

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RemoveShoppingCart
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pixora.app.R
import com.pixora.app.core.audio.LocalSoundEffectManager
import com.pixora.app.core.components.CartActionButtonWithBadge
import com.pixora.app.core.components.PixoraDeleteWarningDialog
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.components.PixoraSurfaceIconButton
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme

@Composable
fun ProductDetailsScreen(
    viewModel: ProductDetailsViewModel,
    cartCount: Int,
    onCartClick: () -> Unit,
    onNavigateBack: () -> Unit,
    onEditClick: (Long) -> Unit,
    onDeleted: () -> Unit,
    onAddedToCartToast: () -> Unit,
    onRemovedFromCartToast: () -> Unit,
    onErrorToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val soundEffects = LocalSoundEffectManager.current
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val successState = uiState as? ProductDetailsUiState.Success

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("product_details_screen"),
    ) {
        // Stitch Product Details Top App Bar
        ProductDetailsTopBar(
            cartCount = cartCount,
            isFavorite = successState?.item?.product?.isFavorite == true,
            showProductActions = successState != null,
            showMoreMenu = showMoreMenu,
            onNavigateBack = onNavigateBack,
            onCartClick = onCartClick,
            onToggleFavorite = {
                val wasFavorite = successState?.item?.product?.isFavorite == true
                viewModel.toggleFavorite()
                if (wasFavorite) {
                    soundEffects?.playRemove()
                } else {
                    soundEffects?.playCartAdd()
                }
            },
            onEditClick = {
                successState?.item?.product?.id?.let(onEditClick)
            },
            onOpenMoreMenu = { showMoreMenu = true },
            onDismissMoreMenu = { showMoreMenu = false },
            onDeleteMenuClick = {
                showMoreMenu = false
                showDeleteDialog = true
            },
        )

        // Main Content Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (val state = uiState) {
                ProductDetailsUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                ProductDetailsUiState.NotFound -> {
                    ProductNotFoundCard(
                        onNavigateBack = onNavigateBack,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                    )
                }

                is ProductDetailsUiState.Success -> {
                    ProductDetailsBody(
                        state = state,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp),
                    )
                }
            }
        }

        // Sticky Bottom Action Bar (Add to Cart / Remove from Cart)
        if (successState != null) {
            ProductDetailsStickyBottomBar(
                isInCart = successState.isInCart,
                enabled = !successState.isDeleting,
                onClick = {
                    viewModel.toggleCart(
                        onAddedToCart = onAddedToCartToast,
                        onRemovedFromCart = onRemovedFromCartToast,
                    )
                },
            )
        }
    }

    // Universal Delete Warning Dialog — Delete Product
    if (showDeleteDialog && successState != null) {
        val productName = successState.item.product.name
        PixoraDeleteWarningDialog(
            title = stringResource(R.string.delete_warning_product_title, productName),
            message = stringResource(R.string.delete_warning_product_body, productName),
            confirmLabel = stringResource(R.string.action_delete),
            icon = Icons.Outlined.Delete,
            isProcessing = successState.isDeleting,
            cancelTestTag = "delete_product_cancel_button",
            confirmTestTag = "delete_product_confirm_button",
            onDismiss = { if (!successState.isDeleting) showDeleteDialog = false },
            onConfirm = {
                viewModel.deleteProduct(
                    onDeleted = {
                        showDeleteDialog = false
                        onDeleted()
                    },
                    onError = { message ->
                        showDeleteDialog = false
                        onErrorToast(message)
                    },
                )
            },
        )
    }
}

@Composable
private fun ProductDetailsTopBar(
    cartCount: Int,
    isFavorite: Boolean,
    showProductActions: Boolean,
    showMoreMenu: Boolean,
    onNavigateBack: () -> Unit,
    onCartClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditClick: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    onDismissMoreMenu: () -> Unit,
    onDeleteMenuClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .defaultMinSize(minHeight = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                PixoraSurfaceIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onNavigateBack,
                    testTag = "product_details_back_button",
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    CartActionButtonWithBadge(
                        cartCount = cartCount,
                        onClick = onCartClick,
                        testTag = "product_details_cart_button",
                    )

                    if (showProductActions) {
                        PixoraSurfaceIconButton(
                            icon = if (isFavorite) {
                                Icons.Filled.Favorite
                            } else {
                                Icons.Outlined.FavoriteBorder
                            },
                            contentDescription = stringResource(
                                if (isFavorite) {
                                    R.string.cd_favorite_remove
                                } else {
                                    R.string.cd_favorite_add
                                },
                            ),
                            tint = if (isFavorite) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            onClick = onToggleFavorite,
                            testTag = "product_details_favorite_button",
                        )

                        PixoraSurfaceIconButton(
                            icon = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_edit_product),
                            onClick = onEditClick,
                            testTag = "product_details_edit_button",
                        )

                        Box {
                            PixoraSurfaceIconButton(
                                icon = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.cd_more_options),
                                onClick = onOpenMoreMenu,
                                testTag = "product_details_more_button",
                            )

                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = onDismissMoreMenu,
                                shape = PixoraRadii.Lg,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.product_delete_action),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    onClick = onDeleteMenuClick,
                                    modifier = Modifier.testTag("product_details_delete_menu_item"),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
            )
        }
    }
}

@Composable
private fun ProductDetailsBody(
    state: ProductDetailsUiState.Success,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val product = state.item.product
    val categoryName = state.item.categoryName?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Stitch Full-Resolution Hero Product Photo Frame
        Surface(
            shape = PixoraRadii.Xxl,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
            ),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("product_details_hero_card"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .aspectRatio(4f / 3f)
                    .clip(PixoraRadii.Xl)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                val imageFile = state.fullImageFile?.takeIf { it.exists() }
                if (imageFile != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageFile)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(
                            R.string.cd_product_photo,
                            product.name,
                            product.colorName,
                        ),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = stringResource(
                            R.string.cd_product_photo,
                            product.name,
                            product.colorName,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
        }

        // Product Information Section (Name, Colour, Optional Category Pill)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("product_details_name"),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("product_details_color"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sell,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.product_colour_label, product.colorName),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Optional Category Pill — strictly hidden when categoryId == null
            if (categoryName != null) {
                Row(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("product_details_category_pill")
                        .clip(PixoraRadii.Full)
                        .background(PixoraGradients.tonalAccentButton)
                        .border(
                            width = 1.dp,
                            color = PixoraTheme.extendedColors.cardAccentBorder,
                            shape = PixoraRadii.Full,
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Category,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = categoryName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ProductDetailsStickyBottomBar(
    isInCart: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                if (isInCart) {
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("product_details_cart_cta")
                            .clip(PixoraRadii.Full)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = PixoraRadii.Full,
                            )
                            .clickable(
                                enabled = enabled,
                                role = Role.Button,
                                interactionSource = interactionSource,
                                indication = ripple(color = MaterialTheme.colorScheme.primary),
                                onClick = onClick,
                            )
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RemoveShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.product_remove_from_cart),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                } else {
                    PixoraGradientButton(
                        text = stringResource(R.string.product_add_to_cart),
                        leadingIcon = Icons.Outlined.AddShoppingCart,
                        enabled = enabled,
                        onClick = onClick,
                        testTag = "product_details_cart_cta",
                        modifier = Modifier.defaultMinSize(minHeight = 52.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductNotFoundCard(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("product_not_found_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(PixoraRadii.Lg)
                    .background(PixoraGradients.tonalAccentButton)
                    .border(
                        width = 1.dp,
                        color = PixoraTheme.extendedColors.cardAccentBorder,
                        shape = PixoraRadii.Lg,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }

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
                testTag = "product_not_found_back_button",
            )
        }
    }
}
