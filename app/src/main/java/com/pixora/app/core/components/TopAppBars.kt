package com.pixora.app.core.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixora.app.R
import com.pixora.app.core.design.PixoraRadii

/**
 * Standardized PIXORA Home Top App Bar:
 * Left: PIXORA brand mark + Alatsi wordmark.
 * Right: History icon button + Share Cart icon button with Blue-to-Violet count badge.
 */
@Composable
fun PixoraHomeTopBar(
    cartCount: Int,
    onHistoryClick: () -> Unit,
    onCartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopBarContainer(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.pixora_brand_mark),
                contentDescription = stringResource(R.string.cd_pixora_mark),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp)
                    .clip(PixoraRadii.Md),
            )
            Text(
                text = stringResource(R.string.brand_wordmark),
                style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PixoraSurfaceIconButton(
                icon = Icons.Outlined.History,
                contentDescription = stringResource(R.string.cd_share_history),
                onClick = onHistoryClick,
                testTag = "top_bar_history_button",
            )
            CartActionButtonWithBadge(
                cartCount = cartCount,
                onClick = onCartClick,
                testTag = "top_bar_cart_button",
            )
        }
    }
}

/**
 * Standardized Top App Bar for primary bottom-nav tabs (Categories, Favorites, Settings).
 */
@Composable
fun PixoraTabTopBar(
    title: String,
    leadingIcon: ImageVector,
    leadingIconTint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopBarContainer(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = leadingIconTint,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = actions,
        )
    }
}

/**
 * Standardized Top App Bar for secondary/modal screens (Profile Setup, Product Details,
 * Add/Edit Product, Cart, Ready to Share, Share History, Backup & Restore).
 */
@Composable
fun PixoraSubScreenTopBar(
    title: String,
    onNavigateBack: (() -> Unit)? = null,
    useCloseIcon: Boolean = false,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopBarContainer(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (onNavigateBack != null) {
                PixoraSurfaceIconButton(
                    icon = if (useCloseIcon) Icons.Outlined.Close else Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(
                        if (useCloseIcon) R.string.action_close else R.string.action_back
                    ),
                    onClick = onNavigateBack,
                    testTag = if (useCloseIcon) "top_bar_close_button" else "top_bar_back_button",
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = actions,
        )
    }
}

/**
 * Cart Icon Button with glowing Blue-to-Violet gradient count badge.
 */
@Composable
fun CartActionButtonWithBadge(
    cartCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        PixoraSurfaceIconButton(
            icon = Icons.Outlined.ShoppingCart,
            contentDescription = stringResource(R.string.cd_share_cart),
            onClick = onClick,
        )
        CartBubbleBadge(
            cartCount = cartCount,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp, end = 2.dp),
        )
    }
}

@Composable
private fun TopBarContainer(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = modifier.fillMaxWidth(),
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
                content = content,
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
            )
        }
    }
}
