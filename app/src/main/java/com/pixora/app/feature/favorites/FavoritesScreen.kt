package com.pixora.app.feature.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pixora.app.R
import com.pixora.app.core.components.CartActionButtonWithBadge
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.components.PixoraTabTopBar
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.feature.catalogue.PixoraProductCard

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    cartCount: Int,
    onCartClick: () -> Unit,
    onProductClick: (Long) -> Unit,
    onBrowseCatalogueClick: () -> Unit,
    onAddedToCartToast: () -> Unit,
    onRemovedFromCartToast: (Long) -> Unit,
    onRemovedFromFavoritesToast: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("favorites_screen"),
    ) {
        PixoraTabTopBar(
            title = stringResource(R.string.favorites_title),
            leadingIcon = Icons.Outlined.FavoriteBorder,
            leadingIconTint = MaterialTheme.colorScheme.secondary,
            actions = {
                CartActionButtonWithBadge(
                    cartCount = cartCount,
                    onClick = onCartClick,
                    testTag = "favorites_cart_button",
                )
            },
        )

        if (uiState.products.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                EmptyFavoritesCard(onBrowseCatalogueClick = onBrowseCatalogueClick)
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val columnCount = if (maxWidth >= 640.dp) 3 else 2

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columnCount),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .testTag("favorites_product_grid"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 32.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = uiState.products,
                        key = { product -> product.id },
                    ) { product ->
                        PixoraProductCard(
                            item = product,
                            onProductClick = onProductClick,
                            onToggleCartClick = { productId ->
                                viewModel.onToggleCart(
                                    productId = productId,
                                    onAddedToCart = onAddedToCartToast,
                                    onRemovedFromCart = onRemovedFromCartToast,
                                )
                            },
                            showFavoriteToggle = true,
                            onToggleFavoriteClick = { productId ->
                                viewModel.onToggleFavorite(
                                    productId = productId,
                                    onRemovedFromFavorites = onRemovedFromFavoritesToast,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFavoritesCard(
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
            .testTag("favorites_empty_card"),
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
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(30.dp),
                )
            }

            Text(
                text = stringResource(R.string.favorites_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.favorites_empty_body),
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
                testTag = "favorites_browse_catalogue_button",
            )
        }
    }
}
