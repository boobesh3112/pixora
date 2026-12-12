package com.pixora.app.feature.catalogue

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pixora.app.R
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.domain.model.ProductWithCategory
import java.io.File

/**
 * UI model for a product tile rendered in both the Home catalogue grid and Favorites grid.
 */
data class CatalogueProductUiModel(
    val id: Long,
    val name: String,
    val colorName: String,
    val categoryName: String?,
    val thumbnailFile: File?,
    val isFavorite: Boolean,
    val isInCart: Boolean,
)

fun ProductWithCategory.toCatalogueUiModel(
    resolveFile: (String) -> File,
    isInCart: Boolean,
): CatalogueProductUiModel = CatalogueProductUiModel(
    id = product.id,
    name = product.name,
    colorName = product.colorName,
    categoryName = categoryName?.takeIf { it.isNotBlank() },
    thumbnailFile = runCatching { resolveFile(product.thumbnailPath) }.getOrNull(),
    isFavorite = product.isFavorite,
    isInCart = isInCart,
)

/**
 * Exact Stitch 2-column Product Card shared by Home Catalogue and Favorites screens.
 * Loads only downsampled [CatalogueProductUiModel.thumbnailFile] via Coil for smooth grid scrolling.
 */
@Composable
fun PixoraProductCard(
    item: CatalogueProductUiModel,
    onProductClick: (Long) -> Unit,
    onToggleCartClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    showFavoriteToggle: Boolean = false,
    onToggleFavoriteClick: ((Long) -> Unit)? = null,
) {
    val context = LocalContext.current

    Surface(
        onClick = { onProductClick(item.id) },
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${item.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Thumbnail Container (4:3 aspect ratio, 16dp corners)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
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
                        modifier = Modifier.size(32.dp),
                    )
                }

                // Optional Category Pill Overlay (top-left, shown ONLY when category is assigned)
                if (!item.categoryName.isNullOrBlank()) {
                    Surface(
                        shape = PixoraRadii.Full,
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                // Optional Quick Favorite Heart Button (top-right, used on Favorites screen)
                if (showFavoriteToggle && onToggleFavoriteClick != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(48.dp)
                            .testTag("product_fav_toggle_${item.id}")
                            .clickable(
                                role = Role.Button,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 20.dp),
                                onClick = { onToggleFavoriteClick(item.id) },
                            ),
                        contentAlignment = Alignment.TopEnd,
                    ) {
                        Surface(
                            shape = PixoraRadii.Full,
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (item.isFavorite) {
                                        Icons.Filled.Favorite
                                    } else {
                                        Icons.Outlined.FavoriteBorder
                                    },
                                    contentDescription = stringResource(
                                        if (item.isFavorite) {
                                            R.string.cd_favorite_remove
                                        } else {
                                            R.string.cd_favorite_add
                                        },
                                    ),
                                    tint = if (item.isFavorite) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Product Name & Colour Name
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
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

            // Direct Cart Toggle Button ("Add to Cart" / "In Cart ✓")
            ProductCardCartToggleButton(
                isInCart = item.isInCart,
                onClick = { onToggleCartClick(item.id) },
                testTag = "product_cart_toggle_${item.id}",
            )
        }
    }
}

@Composable
private fun ProductCardCartToggleButton(
    isInCart: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = PixoraRadii.Full

    if (isInCart) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 40.dp)
                .testTag(testTag)
                .clip(shape)
                .background(PixoraGradients.primaryHorizontal)
                .clickable(
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(color = PixoraTheme.extendedColors.onBrandGradient),
                    onClick = onClick,
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.product_in_cart),
                style = MaterialTheme.typography.labelLarge,
                color = PixoraTheme.extendedColors.onBrandGradient,
                maxLines = 1,
            )
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 40.dp)
                .testTag(testTag)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                    shape = shape,
                )
                .clickable(
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(color = MaterialTheme.colorScheme.primary),
                    onClick = onClick,
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.product_add_to_cart),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
