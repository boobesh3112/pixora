package com.pixora.app.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pixora.app.R
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.components.PixoraHomeTopBar
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraMotion
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.design.rememberReducedMotionEnabled
import com.pixora.app.domain.model.BusinessProfile
import com.pixora.app.feature.catalogue.PixoraProductCard
import com.pixora.app.feature.home.components.DynamicWelcomeCard
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

private const val DASHBOARD_STAGGER_MS = 45L
private const val DASHBOARD_STAGE_DURATION_MS = 280

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    businessProfile: BusinessProfile,
    cartCount: Int,
    onHistoryClick: () -> Unit,
    onCartClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onAddProductClick: () -> Unit,
    onProductClick: (Long) -> Unit,
    onAddedToCartToast: () -> Unit,
    onRemovedFromCartToast: (Long) -> Unit,
    animateDashboardEntrance: Boolean = false,
    onDashboardEntranceFinished: () -> Unit = {},
    onFabVisibleOnScrollChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotionEnabled()
    val gridState = rememberLazyGridState()

    // 4-stage GPU-accelerated staggered entrance after Profile Setup -> Dashboard
    // Stage 0: Top Bar & Cart Bubble, Stage 1: Welcome Card, Stage 2: Search & Chips, Stage 3: Grid
    val stageProgress = remember(animateDashboardEntrance, reducedMotion) {
        val initial = if (animateDashboardEntrance && !reducedMotion) 0f else 1f
        List(4) { Animatable(initial) }
    }

    LaunchedEffect(animateDashboardEntrance, reducedMotion) {
        if (animateDashboardEntrance) {
            if (!reducedMotion) {
                coroutineScope {
                    stageProgress.mapIndexed { index, animatable ->
                        launch {
                            if (index > 0) delay(index * DASHBOARD_STAGGER_MS)
                            animatable.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = DASHBOARD_STAGE_DURATION_MS,
                                    easing = PixoraMotion.EnterEasing,
                                ),
                            )
                        }
                    }.joinAll()
                }
            }
            onDashboardEntranceFinished()
        }
    }

    // Smooth scroll-aware FAB collapse/expand signal (no parent relayout)
    LaunchedEffect(gridState) {
        var prevIndex = 0
        var prevOffset = 0
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                val isAtTop = index == 0 && offset < 24
                val scrollingUp = index < prevIndex || (index == prevIndex && offset < prevOffset - 12)
                val scrollingDown = index > prevIndex || (index == prevIndex && offset > prevOffset + 18)
                if (isAtTop || scrollingUp) {
                    onFabVisibleOnScrollChanged(true)
                } else if (scrollingDown) {
                    onFabVisibleOnScrollChanged(false)
                }
                prevIndex = index
                prevOffset = offset
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("home_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PixoraHomeTopBar(
                cartCount = cartCount,
                onHistoryClick = onHistoryClick,
                onCartClick = onCartClick,
                modifier = Modifier.graphicsLayer {
                    val p = stageProgress[0].value
                    alpha = p
                    translationY = (1f - p) * -12.dp.toPx()
                },
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val columnCount = if (maxWidth >= 640.dp) 3 else 2

                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columnCount),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .testTag("home_product_grid"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 112.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1. Dynamic Mesh Gradient Welcome Card (scrolls naturally above grid)
                    item(
                        key = "welcome_card",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        DynamicWelcomeCard(
                            profile = businessProfile,
                            productCount = uiState.totalProductCount,
                            onProfileClick = onEditProfileClick,
                            modifier = Modifier.graphicsLayer {
                                val p = stageProgress[1].value
                                alpha = p
                                translationY = (1f - p) * 20.dp.toPx()
                            },
                        )
                    }

                    // 2. Pill Search Bar (case-insensitive across product name & colour)
                    item(
                        key = "search_bar",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchQueryChange,
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.home_search_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = stringResource(R.string.cd_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { viewModel.onSearchQueryChange("") },
                                        modifier = Modifier.testTag("home_search_clear_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.action_close),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            shape = PixoraRadii.Full,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .graphicsLayer {
                                    val p = stageProgress[2].value
                                    alpha = p
                                    translationY = (1f - p) * 18.dp.toPx()
                                }
                                .testTag("home_search_input"),
                        )
                    }

                    // 3. Horizontal Category Filter Chips ("All Products" + Room categories + "No Category" when needed)
                    item(
                        key = "category_chips",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val p = stageProgress[2].value
                                    alpha = p
                                    translationY = (1f - p) * 18.dp.toPx()
                                }
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CatalogueFilterChip(
                                label = stringResource(R.string.home_chip_all),
                                selected = uiState.selectedFilter is HomeCategoryFilter.All,
                                onClick = { viewModel.onSelectFilter(HomeCategoryFilter.All) },
                                testTag = "home_chip_all",
                            )

                            uiState.categories.forEach { category ->
                                val isSelected = (uiState.selectedFilter as? HomeCategoryFilter.Category)?.id == category.id
                                CatalogueFilterChip(
                                    label = category.name,
                                    selected = isSelected,
                                    onClick = {
                                        viewModel.onSelectFilter(
                                            HomeCategoryFilter.Category(category.id, category.name),
                                        )
                                    },
                                    testTag = "home_chip_category_${category.id}",
                                )
                            }

                            if (uiState.hasUncategorizedProducts) {
                                CatalogueFilterChip(
                                    label = stringResource(R.string.categories_no_category),
                                    selected = uiState.selectedFilter is HomeCategoryFilter.Uncategorized,
                                    onClick = { viewModel.onSelectFilter(HomeCategoryFilter.Uncategorized) },
                                    testTag = "home_chip_uncategorized",
                                )
                            }
                        }
                    }

                    // 4. Reactive 2-Column Product Grid or Empty States
                    when {
                        uiState.totalProductCount == 0 -> {
                            item(
                                key = "catalogue_empty_card",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        val p = stageProgress[3].value
                                        alpha = p
                                        translationY = (1f - p) * 22.dp.toPx()
                                    },
                                ) {
                                    EmptyCatalogueCard(onAddProductClick = onAddProductClick)
                                }
                            }
                        }

                        uiState.products.isEmpty() -> {
                            item(
                                key = "catalogue_no_matches_card",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        val p = stageProgress[3].value
                                        alpha = p
                                        translationY = (1f - p) * 22.dp.toPx()
                                    },
                                ) {
                                    NoSearchMatchesCard(onResetFiltersClick = viewModel::resetFilters)
                                }
                            }
                        }

                        else -> {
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
                                    modifier = Modifier.graphicsLayer {
                                        val p = stageProgress[3].value
                                        alpha = p
                                        translationY = (1f - p) * 22.dp.toPx()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogueFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val shape = PixoraRadii.Full
    if (selected) {
        Box(
            modifier = Modifier
                .testTag(testTag)
                .defaultMinSize(minHeight = 40.dp)
                .clip(shape)
                .background(PixoraGradients.primaryHorizontal)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = PixoraTheme.extendedColors.onBrandGradient,
                maxLines = 1,
            )
        }
    } else {
        Surface(
            onClick = onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
            ),
            modifier = Modifier
                .testTag(testTag)
                .defaultMinSize(minHeight = 40.dp),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun EmptyCatalogueCard(
    onAddProductClick: () -> Unit,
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
            .testTag("home_empty_catalogue_card"),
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
                text = stringResource(R.string.home_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.home_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(4.dp))

            PixoraGradientButton(
                text = stringResource(R.string.home_add_product_cta),
                leadingIcon = Icons.Outlined.Add,
                onClick = onAddProductClick,
                fillWidth = false,
                testTag = "home_empty_add_product_button",
            )
        }
    }
}

@Composable
private fun NoSearchMatchesCard(
    onResetFiltersClick: () -> Unit,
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
            .testTag("home_no_matches_card"),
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
                    imageVector = Icons.Outlined.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }

            Text(
                text = stringResource(R.string.home_no_matches_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.home_no_matches_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(4.dp))

            PixoraGradientButton(
                text = stringResource(R.string.home_reset_filters),
                leadingIcon = Icons.Outlined.Refresh,
                onClick = onResetFiltersClick,
                fillWidth = false,
                testTag = "home_reset_filters_button",
            )
        }
    }
}
