package com.pixora.app.feature.onboarding

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCartCheckout
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pixora.app.R
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.design.PixoraBrandBlue
import com.pixora.app.core.design.PixoraBrandViolet
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraMotion
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.design.rememberReducedMotionEnabled
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun OnboardingScreen(
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotionEnabled()

    // Subtle slow floating radial aura phase behind the onboarding cards (zero layout overhead)
    val auraPhase = if (reducedMotion) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "onboarding_aura")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 8000,
                    easing = PixoraMotion.SineEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "onboarding_aura_phase",
        )
        animatedPhase
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxSize()
            .testTag("onboarding_screen"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Ambient floating blue-violet radial aura behind the onboarding cards
                    val scrollFraction = if (reducedMotion) {
                        0f
                    } else {
                        ((pagerState.currentPage + pagerState.currentPageOffsetFraction) / 2f) - 0.5f
                    }
                    val auraRadius = minOf(size.width, size.height) * 0.54f
                    val centerX = (size.width * 0.5f) + (size.width * 0.14f * scrollFraction) + (18.dp.toPx() * auraPhase)
                    val centerY = (size.height * 0.42f) + (14.dp.toPx() * -auraPhase)
                    val auraCenter = Offset(centerX, centerY)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to PixoraBrandBlue.copy(alpha = 0.18f),
                                0.48f to PixoraBrandViolet.copy(alpha = 0.14f),
                                1.0f to Color.Transparent,
                            ),
                            center = auraCenter,
                            radius = auraRadius.coerceAtLeast(1f),
                        ),
                        radius = auraRadius,
                        center = auraCenter,
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 540.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top bar: right-aligned subtle Skip button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onFinishOnboarding,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("onboarding_skip_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_skip),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Center pager with the 3 exact Stitch slides and GPU-only parallax motion
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { page ->
                    when (page) {
                        0 -> OnboardingSlideLayout(
                            page = page,
                            pagerState = pagerState,
                            reducedMotion = reducedMotion,
                            title = stringResource(R.string.onboarding_1_title),
                            body = stringResource(R.string.onboarding_1_body),
                            previewCard = { SlideOneCataloguePreview() },
                        )

                        1 -> OnboardingSlideLayout(
                            page = page,
                            pagerState = pagerState,
                            reducedMotion = reducedMotion,
                            title = stringResource(R.string.onboarding_2_title),
                            body = stringResource(R.string.onboarding_2_body),
                            previewCard = { SlideTwoSelectShopPreview() },
                        )

                        else -> OnboardingSlideLayout(
                            page = page,
                            pagerState = pagerState,
                            reducedMotion = reducedMotion,
                            title = stringResource(R.string.onboarding_3_title),
                            body = stringResource(R.string.onboarding_3_body),
                            previewCard = { SlideThreeOneTapSharePreview() },
                        )
                    }
                }

                // Footer: Elastic Morphing Pill Indicators + Full-width primary gradient CTA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    OnboardingElasticMorphingDots(
                        pageCount = 3,
                        pagerState = pagerState,
                        reducedMotion = reducedMotion,
                    )

                    val isLastPage = pagerState.currentPage == 2
                    PixoraGradientButton(
                        text = stringResource(
                            if (isLastPage) R.string.action_get_started else R.string.action_next
                        ),
                        onClick = {
                            if (isLastPage) {
                                onFinishOnboarding()
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        page = pagerState.currentPage + 1,
                                        animationSpec = tween(
                                            durationMillis = 360,
                                            easing = PixoraMotion.EnterEasing,
                                        ),
                                    )
                                }
                            }
                        },
                        testTag = if (isLastPage) "onboarding_get_started_button" else "onboarding_next_button",
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingSlideLayout(
    page: Int,
    pagerState: PagerState,
    reducedMotion: Boolean,
    title: String,
    body: String,
    previewCard: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Parallax Preview Card layer (read pager offset strictly inside graphicsLayer for zero recomposition)
        Box(
            modifier = Modifier.graphicsLayer {
                if (!reducedMotion) {
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        .coerceIn(-1f, 1f)
                    val absOffset = abs(pageOffset)
                    val scale = 1f - (0.06f * absOffset) // 0.94f <-> 1.0f
                    translationX = pageOffset * 24.dp.toPx()
                    scaleX = scale
                    scaleY = scale
                    alpha = (1f - (0.45f * absOffset)).coerceIn(0.45f, 1f)
                }
            },
        ) {
            previewCard()
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Counter-depth typography layer (smooth horizontal parallax + opacity interpolation)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    if (!reducedMotion) {
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            .coerceIn(-1f, 1f)
                        val absOffset = abs(pageOffset)
                        translationX = pageOffset * 38.dp.toPx()
                        alpha = (1f - (0.65f * absOffset)).coerceIn(0.25f, 1f)
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
        }
    }
}

@Composable
private fun PreviewCardShell(
    content: @Composable () -> Unit,
) {
    Surface(
        shape = PixoraRadii.Xxl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, PixoraTheme.extendedColors.cardAccentBorder),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 340.dp)
            .shadow(
                elevation = 14.dp,
                shape = PixoraRadii.Xxl,
                ambientColor = PixoraBrandViolet.copy(alpha = 0.16f),
                spotColor = PixoraBrandViolet.copy(alpha = 0.22f),
            ),
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SlideOneCataloguePreview() {
    PreviewCardShell {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Mini card header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.onboarding_1_card_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Surface(
                    shape = PixoraRadii.Full,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OfflinePin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.onboarding_1_card_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // 2-column product preview items
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SlideOneProductMiniCard(
                    title = stringResource(R.string.onboarding_1_item_1),
                    icon = Icons.Outlined.ShoppingBag,
                    iconTint = MaterialTheme.colorScheme.primary,
                    cardColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    thumbColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    swatchColors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.weight(1f),
                )
                SlideOneProductMiniCard(
                    title = stringResource(R.string.onboarding_1_item_2),
                    icon = Icons.Outlined.Checkroom,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    cardColor = MaterialTheme.colorScheme.surfaceContainer,
                    thumbColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    swatchColors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.tertiary,
                        MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SlideOneProductMiniCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    cardColor: Color,
    thumbColor: Color,
    swatchColors: List<Color>,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = PixoraRadii.Lg,
        color = cardColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(PixoraRadii.Md)
                    .background(thumbColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(34.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatchColors.forEach { dotColor ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(PixoraRadii.Full)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun SlideTwoSelectShopPreview() {
    PreviewCardShell {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Mini search bar
            Surface(
                shape = PixoraRadii.Full,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.onboarding_2_search_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Category chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(PixoraRadii.Full)
                        .background(PixoraGradients.primaryHorizontal)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_2_chip_all),
                        style = MaterialTheme.typography.labelSmall,
                        color = PixoraTheme.extendedColors.onBrandGradient,
                    )
                }
                listOf(
                    stringResource(R.string.onboarding_2_chip_bags),
                    stringResource(R.string.onboarding_2_chip_footwear),
                ).forEach { chip ->
                    Surface(
                        shape = PixoraRadii.Full,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                        ),
                    ) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Selectable 2-card preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SlideTwoSelectableMiniCard(
                    title = stringResource(R.string.onboarding_2_item_1),
                    icon = Icons.Outlined.WorkOutline,
                    accentColor = MaterialTheme.colorScheme.primary,
                    thumbColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f),
                )
                SlideTwoSelectableMiniCard(
                    title = stringResource(R.string.onboarding_2_item_2),
                    icon = Icons.AutoMirrored.Outlined.DirectionsRun,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    thumbColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.weight(1f),
                )
            }

            // Mini share cart pill
            Surface(
                shape = PixoraRadii.Full,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_2_cart_pill),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(
                        imageVector = Icons.Outlined.ShoppingCartCheckout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SlideTwoSelectableMiniCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    thumbColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = PixoraRadii.Lg,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(2.dp, accentColor),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.End),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(PixoraRadii.Md)
                    .background(thumbColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SlideThreeOneTapSharePreview() {
    PreviewCardShell {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Selected photos stack banner
            Surface(
                shape = PixoraRadii.Xl,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // 3 overlapping photo thumbnails
                        Box(modifier = Modifier.width(84.dp).height(40.dp)) {
                            OverlapThumbBox(
                                icon = Icons.Outlined.ShoppingBag,
                                tint = MaterialTheme.colorScheme.primary,
                                bg = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.offset(x = 0.dp),
                            )
                            OverlapThumbBox(
                                icon = Icons.Outlined.Checkroom,
                                tint = MaterialTheme.colorScheme.secondary,
                                bg = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.offset(x = 22.dp),
                            )
                            OverlapThumbBox(
                                icon = Icons.AutoMirrored.Outlined.DirectionsRun,
                                tint = MaterialTheme.colorScheme.onSurface,
                                bg = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.offset(x = 44.dp),
                            )
                        }

                        Column {
                            Text(
                                text = stringResource(R.string.onboarding_3_card_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.onboarding_3_card_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // 3 Share channels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareChannelMiniTile(
                    label = stringResource(R.string.onboarding_3_channel_whatsapp),
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    iconTint = MaterialTheme.colorScheme.primary,
                    circleColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f),
                )
                ShareChannelMiniTile(
                    label = stringResource(R.string.onboarding_3_channel_telegram),
                    icon = Icons.AutoMirrored.Outlined.Send,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    circleColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.weight(1f),
                )
                ShareChannelMiniTile(
                    label = stringResource(R.string.onboarding_3_channel_email),
                    icon = Icons.Outlined.Mail,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    circleColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun OverlapThumbBox(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(PixoraRadii.Md)
            .background(bg)
            .border(
                width = 2.dp,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = PixoraRadii.Md,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ShareChannelMiniTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    circleColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = PixoraRadii.Lg,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(PixoraRadii.Full)
                    .background(circleColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun OnboardingElasticMorphingDots(
    pageCount: Int,
    pagerState: PagerState,
    reducedMotion: Boolean,
) {
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant
    val dotHeight = 8.dp
    val dotGap = 8.dp
    val minDotWidth = 8.dp
    val maxDotWidth = 26.dp
    val totalWidth = (minDotWidth * (pageCount - 1)) + maxDotWidth + (dotGap * (pageCount - 1))

    Box(
        modifier = Modifier
            .width(totalWidth)
            .height(dotHeight)
            .drawBehind {
                val h = size.height
                val cornerRadius = CornerRadius(h / 2f, h / 2f)
                val minW = minDotWidth.toPx()
                val maxW = maxDotWidth.toPx()
                val gap = dotGap.toPx()

                val scrollPos = if (reducedMotion) {
                    pagerState.currentPage.toFloat()
                } else {
                    (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, (pageCount - 1).toFloat())
                }

                var currentX = 0f
                for (index in 0 until pageCount) {
                    val distance = abs(scrollPos - index).coerceIn(0f, 1f)
                    val activeFraction = 1f - distance
                    val dotWidth = minW + ((maxW - minW) * activeFraction)

                    // Base muted dot track
                    drawRoundRect(
                        color = inactiveColor,
                        topLeft = Offset(currentX, 0f),
                        size = Size(dotWidth, h),
                        cornerRadius = cornerRadius,
                    )

                    // Real-time Blue-to-Violet gradient morph overlay
                    if (activeFraction > 0.01f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    PixoraBrandBlue.copy(alpha = activeFraction),
                                    PixoraBrandViolet.copy(alpha = activeFraction),
                                ),
                                startX = currentX,
                                endX = currentX + dotWidth,
                            ),
                            topLeft = Offset(currentX, 0f),
                            size = Size(dotWidth, h),
                            cornerRadius = cornerRadius,
                        )
                    }

                    currentX += dotWidth + gap
                }
            },
    )
}
