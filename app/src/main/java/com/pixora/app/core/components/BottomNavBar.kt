package com.pixora.app.core.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pixora.app.R
import com.pixora.app.core.design.PixoraBrandBlue
import com.pixora.app.core.design.PixoraBrandViolet
import com.pixora.app.core.design.PixoraMotion
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.design.rememberReducedMotionEnabled
import kotlin.math.abs

enum class PixoraBottomTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME(
        route = "home",
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "bottom_nav_home",
    ),
    CATEGORIES(
        route = "categories",
        labelRes = R.string.nav_categories,
        selectedIcon = Icons.Filled.Category,
        unselectedIcon = Icons.Outlined.Category,
        testTag = "bottom_nav_categories",
    ),
    FAVORITES(
        route = "favorites",
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "bottom_nav_favorites",
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "bottom_nav_settings",
    ),
}

/**
 * 4-Item Stitch Bottom Navigation Bar (`Home`, `Categories`, `Favorites`, `Settings`)
 * featuring a single GPU-accelerated gliding indicator pill with velocity-aware stretch,
 * soft blue-violet ambient glow, and spring-animated icon micro-interactions.
 */
@Composable
fun PixoraBottomNavBar(
    currentRoute: String?,
    onSelectTab: (PixoraBottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = PixoraBottomTab.entries
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val reducedMotion = rememberReducedMotionEnabled()

    // Single shared indicator position (0f..3f) animated via spring physics for zero-jank gliding
    val indicatorAnim = remember { Animatable(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex, reducedMotion) {
        if (reducedMotion) {
            indicatorAnim.snapTo(selectedIndex.toFloat())
        } else {
            indicatorAnim.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = PixoraMotion.NavBarPillSpring,
            )
        }
    }

    val navPillBorder = PixoraTheme.extendedColors.navPillBorder
    val pillClipPath = remember { Path() }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .drawBehind {
                        // Draw phase only: zero recomposition & zero relayout at 120Hz-240Hz
                        val tabCount = tabs.size
                        if (tabCount == 0 || size.width <= 0f) return@drawBehind

                        val slotWidth = size.width / tabCount
                        val centerX = (indicatorAnim.value + 0.5f) * slotWidth
                        val pillHeight = 28.dp.toPx()
                        val topOffset = 4.dp.toPx()
                        val centerY = topOffset + (pillHeight / 2f)

                        // Velocity-aware horizontal stretch during transit (settles seamlessly to 56dp)
                        val velocityStretch = if (reducedMotion) {
                            0f
                        } else {
                            (abs(indicatorAnim.velocity) * 0.032f).coerceIn(0f, 0.24f)
                        }
                        val baseWidth = 56.dp.toPx()
                        val pillWidth = (baseWidth * (1f + velocityStretch))
                            .coerceAtMost(slotWidth - 8.dp.toPx())

                        val left = centerX - (pillWidth / 2f)
                        val cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f)
                        val pillSize = Size(pillWidth, pillHeight)

                        // Soft blue-to-violet gradient fill matching Stitch active nav pill
                        val fillBrush = Brush.horizontalGradient(
                            colors = listOf(
                                PixoraBrandBlue.copy(alpha = 0.25f),
                                PixoraBrandViolet.copy(alpha = 0.25f),
                            ),
                            startX = left,
                            endX = left + pillWidth,
                        )
                        drawRoundRect(
                            brush = fillBrush,
                            topLeft = Offset(left, topOffset),
                            size = pillSize,
                            cornerRadius = cornerRadius,
                        )

                        // Subtle blue-violet ambient glow inside the gliding pill
                        pillClipPath.reset()
                        pillClipPath.addRoundRect(
                            RoundRect(
                                left = left,
                                top = topOffset,
                                right = left + pillWidth,
                                bottom = topOffset + pillHeight,
                                cornerRadius = cornerRadius,
                            )
                        )
                        clipPath(pillClipPath) {
                            val glowBrush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to PixoraBrandViolet.copy(alpha = 0.26f),
                                    0.55f to PixoraBrandBlue.copy(alpha = 0.14f),
                                    1.0f to Color.Transparent,
                                ),
                                center = Offset(centerX, centerY),
                                radius = (pillWidth * 0.65f).coerceAtLeast(1f),
                            )
                            drawCircle(
                                brush = glowBrush,
                                radius = pillWidth * 0.65f,
                                center = Offset(centerX, centerY),
                            )
                        }

                        // Crisp 1dp Stitch accent pill border
                        drawRoundRect(
                            color = navPillBorder,
                            topLeft = Offset(left, topOffset),
                            size = pillSize,
                            cornerRadius = cornerRadius,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    },
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = currentRoute == tab.route
                    BottomNavItem(
                        tab = tab,
                        isSelected = isSelected,
                        reducedMotion = reducedMotion,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    tab: PixoraBottomTab,
    isSelected: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(tab.labelRes)
    val targetColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val contentColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 220),
        label = "bottom_nav_color_${tab.route}",
    )

    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 1.0f,
        animationSpec = if (reducedMotion) snap() else PixoraMotion.NavBarIconSpring,
        label = "bottom_nav_scale_${tab.route}",
    )

    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .testTag(tab.testTag)
            .defaultMinSize(minHeight = 52.dp)
            .clip(PixoraRadii.Md)
            .semantics { selected = isSelected }
            .clickable(
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = MaterialTheme.colorScheme.primary),
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
        )
    }
}
