package com.pixora.app.feature.cart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pixora.app.R
import com.pixora.app.core.components.PixoraDeleteWarningDialog
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.components.PixoraSubScreenTopBar
import com.pixora.app.core.components.PixoraSurfaceIconButton
import com.pixora.app.core.design.PixoraBrandViolet
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme

@Composable
fun CartScreen(
    viewModel: CartViewModel,
    onNavigateBack: () -> Unit,
    onContinueBrowsingClick: () -> Unit,
    onShareSelectedClick: () -> Unit,
    onItemRemovedToast: () -> Unit,
    onCartClearedToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showClearCartDialog by remember { mutableStateOf(false) }
    var itemPendingRemoval by remember { mutableStateOf<CartItemUiModel?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("cart_screen"),
    ) {
        // Stitch Top App Bar: Back arrow + "Cart (X Selected)" + conditional Clear/Trash icon
        PixoraSubScreenTopBar(
            title = stringResource(R.string.cart_title, uiState.selectedCount),
            onNavigateBack = onNavigateBack,
            actions = {
                if (uiState.totalCartCount > 0) {
                    PixoraSurfaceIconButton(
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_clear_cart),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { showClearCartDialog = true },
                        testTag = "cart_clear_all_button",
                    )
                }
            },
        )

        if (uiState.totalCartCount == 0) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                EmptyCartCard(onBrowseCatalogueClick = onContinueBrowsingClick)
            }
        } else {
            // Main Scrollable Selection Review List
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .testTag("cart_items_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Selection Control Strip ("Select All" / "Deselect All")
                    item(key = "cart_selection_strip") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = viewModel::toggleSelectAll,
                                shape = PixoraRadii.Full,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("cart_select_all_chip"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DoneAll,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(
                                            if (uiState.allSelected) {
                                                R.string.cart_deselect_all
                                            } else {
                                                R.string.cart_select_all
                                            },
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            Text(
                                text = stringResource(
                                    R.string.cart_items_selected_summary,
                                    uiState.selectedCount,
                                    uiState.totalCartCount,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("cart_selected_summary"),
                            )
                        }
                    }

                    // Persistent Cart Item Cards
                    items(
                        items = uiState.items,
                        key = { item -> item.productId },
                    ) { item ->
                        CartProductCard(
                            item = item,
                            onToggleSelected = { viewModel.toggleItemSelection(item.productId) },
                            onRemoveClick = { itemPendingRemoval = item },
                        )
                    }
                }
            }

            // Sticky Bottom Action Bar: "Continue Browsing" + "Share Images (X)"
            CartStickyBottomBar(
                selectedCount = uiState.selectedCount,
                onContinueBrowsingClick = onContinueBrowsingClick,
                onShareSelectedClick = onShareSelectedClick,
            )
        }
    }

    // Universal Delete Warning Dialog — Remove Single Cart Item
    val targetItem = itemPendingRemoval
    if (targetItem != null) {
        PixoraDeleteWarningDialog(
            title = stringResource(R.string.delete_warning_cart_item_title),
            message = stringResource(R.string.delete_warning_cart_item_body, targetItem.name),
            confirmLabel = stringResource(R.string.action_remove),
            icon = Icons.Outlined.DeleteOutline,
            cancelTestTag = "remove_cart_item_cancel_button",
            confirmTestTag = "remove_cart_item_confirm_button",
            onDismiss = { itemPendingRemoval = null },
            onConfirm = {
                itemPendingRemoval = null
                viewModel.removeItem(
                    productId = targetItem.productId,
                    onRemoved = onItemRemovedToast,
                )
            },
        )
    }

    // Universal Delete Warning Dialog — Clear Entire Cart
    if (showClearCartDialog) {
        PixoraDeleteWarningDialog(
            title = stringResource(R.string.delete_warning_clear_cart_title),
            message = stringResource(R.string.delete_warning_clear_cart_body),
            confirmLabel = stringResource(R.string.action_clear),
            icon = Icons.Outlined.DeleteOutline,
            cancelTestTag = "clear_cart_cancel_button",
            confirmTestTag = "clear_cart_confirm_button",
            onDismiss = { showClearCartDialog = false },
            onConfirm = {
                showClearCartDialog = false
                viewModel.clearCart(onCleared = onCartClearedToast)
            },
        )
    }
}

@Composable
private fun CartProductCard(
    item: CartItemUiModel,
    onToggleSelected: () -> Unit,
    onRemoveClick: () -> Unit,
) {
    val context = LocalContext.current
    val selectDescription = stringResource(R.string.cd_select_cart_item, item.name)

    Surface(
        onClick = onToggleSelected,
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isSelected) {
                PixoraTheme.extendedColors.cardAccentBorder
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
            },
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_item_card_${item.productId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Checkbox(
                checked = item.isSelected,
                onCheckedChange = { onToggleSelected() },
                colors = CheckboxDefaults.colors(
                    checkedColor = PixoraBrandViolet,
                    uncheckedColor = MaterialTheme.colorScheme.outline,
                    checkmarkColor = PixoraTheme.extendedColors.onBrandGradient,
                ),
                modifier = Modifier
                    .semantics { contentDescription = selectDescription }
                    .testTag("cart_item_checkbox_${item.productId}"),
            )

            // 64dp Square Thumbnail (loaded from Product.thumbnailPath via Coil)
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(PixoraRadii.Lg)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                val thumb = item.thumbnailFile?.takeIf { it.exists() }
                if (thumb != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(thumb)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(
                            R.string.cd_product_photo,
                            item.name,
                            item.colorName,
                        ),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = stringResource(
                            R.string.cd_product_photo,
                            item.name,
                            item.colorName,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            // Product Name & Colour Name (Zero prices, zero steppers)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.colorName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Trailing Remove / Trash Icon Button
            IconButton(
                onClick = onRemoveClick,
                modifier = Modifier.testTag("cart_item_remove_${item.productId}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_remove_from_cart, item.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun CartStickyBottomBar(
    selectedCount: Int,
    onContinueBrowsingClick: () -> Unit,
    onShareSelectedClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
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
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onContinueBrowsingClick,
                    shape = PixoraRadii.Full,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f),
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cart_continue_browsing_button"),
                ) {
                    Text(
                        text = stringResource(R.string.cart_continue_browsing),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                PixoraGradientButton(
                    text = stringResource(R.string.cart_share_images, selectedCount),
                    leadingIcon = Icons.Outlined.Share,
                    enabled = selectedCount > 0,
                    onClick = onShareSelectedClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    testTag = "cart_share_images_button",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun EmptyCartCard(
    onBrowseCatalogueClick: () -> Unit,
) {
    Surface(
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("cart_empty_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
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
                    imageVector = Icons.Outlined.ShoppingCart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }

            Text(
                text = stringResource(R.string.cart_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.cart_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(4.dp))

            PixoraGradientButton(
                text = stringResource(R.string.favorites_browse_cta),
                leadingIcon = Icons.Outlined.Home,
                onClick = onBrowseCatalogueClick,
                fillWidth = false,
                testTag = "cart_empty_browse_button",
            )
        }
    }
}
