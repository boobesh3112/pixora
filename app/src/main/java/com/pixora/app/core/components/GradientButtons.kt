package com.pixora.app.core.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pixora.app.core.design.PixoraBrandBlue
import com.pixora.app.core.design.PixoraBrandViolet
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme

/**
 * Primary Stitch Pill CTA Button with signature horizontal Blue-to-Violet gradient.
 */
@Composable
fun PixoraGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    fillWidth: Boolean = true,
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
) {
    val shape = PixoraRadii.Full
    val interactionSource = remember { MutableInteractionSource() }
    val widthModifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier

    Box(
        modifier = modifier
            .then(widthModifier)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = shape,
                ambientColor = PixoraBrandBlue.copy(alpha = 0.25f),
                spotColor = PixoraBrandViolet.copy(alpha = 0.30f),
            )
            .clip(shape)
            .background(
                brush = PixoraGradients.primaryHorizontal,
                alpha = if (enabled) 1f else 0.45f,
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = PixoraTheme.extendedColors.onBrandGradient),
                onClick = onClick,
            )
            .defaultMinSize(minHeight = 48.dp)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = PixoraTheme.extendedColors.onBrandGradient,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = PixoraTheme.extendedColors.onBrandGradient,
            )
        }
    }
}

/**
 * 48dp circular outlined surface icon button used across Stitch TopAppBars.
 */
@Composable
fun PixoraSurfaceIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
) {
    Surface(
        onClick = onClick,
        shape = PixoraRadii.Full,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * 48dp circular tonal accent button (e.g. Edit button on Business Profile Card).
 */
@Composable
fun PixoraTonalAccentIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(48.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(PixoraRadii.Full)
            .background(PixoraGradients.tonalAccentButton)
            .border(
                width = 1.dp,
                color = PixoraTheme.extendedColors.cardAccentBorder,
                shape = PixoraRadii.Full,
            )
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = MaterialTheme.colorScheme.primary),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * Primary Square-Rounded (24dp/16dp) Gradient FAB matching Stitch Home screen.
 */
@Composable
fun PixoraGradientFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    shape: Shape = PixoraRadii.Lg,
    testTag: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = PixoraBrandBlue.copy(alpha = 0.35f),
                spotColor = PixoraBrandViolet.copy(alpha = 0.45f),
            )
            .clip(shape)
            .background(PixoraGradients.primaryHorizontal)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = PixoraTheme.extendedColors.onBrandGradient),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = PixoraTheme.extendedColors.onBrandGradient,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * Extended Gradient FAB matching Stitch Categories screen (`Add Category`).
 */
@Composable
fun PixoraExtendedGradientFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = PixoraRadii.Lg,
    testTag: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .defaultMinSize(minHeight = 56.dp)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = PixoraBrandBlue.copy(alpha = 0.35f),
                spotColor = PixoraBrandViolet.copy(alpha = 0.45f),
            )
            .clip(shape)
            .background(PixoraGradients.primaryHorizontal)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = PixoraTheme.extendedColors.onBrandGradient),
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PixoraTheme.extendedColors.onBrandGradient,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = PixoraTheme.extendedColors.onBrandGradient,
            )
        }
    }
}
