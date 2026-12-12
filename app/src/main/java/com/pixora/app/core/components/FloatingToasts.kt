package com.pixora.app.core.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixora.app.R
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.domain.model.PixoraToastMessage
import com.pixora.app.domain.model.PixoraToastVariant
import kotlinx.coroutines.delay

@Stable
class PixoraToastController {
    var currentToast by mutableStateOf<PixoraToastMessage?>(null)
        private set

    fun showSuccess(message: String, durationMillis: Long = 3200L) {
        currentToast = PixoraToastMessage(
            message = message,
            variant = PixoraToastVariant.Success,
            durationMillis = durationMillis,
        )
    }

    fun showCartAction(
        message: String,
        actionLabel: String = "View Cart",
        durationMillis: Long = 4000L,
        onViewCart: () -> Unit,
    ) {
        currentToast = PixoraToastMessage(
            message = message,
            variant = PixoraToastVariant.CartAction(
                actionLabel = actionLabel,
                onAction = onViewCart,
            ),
            durationMillis = durationMillis,
        )
    }

    fun showUndoInfo(
        message: String,
        actionLabel: String = "Undo",
        durationMillis: Long = 4200L,
        onUndo: () -> Unit,
    ) {
        currentToast = PixoraToastMessage(
            message = message,
            variant = PixoraToastVariant.UndoInfo(
                actionLabel = actionLabel,
                onUndo = onUndo,
            ),
            durationMillis = durationMillis,
        )
    }

    fun showError(message: String, durationMillis: Long = 4800L) {
        currentToast = PixoraToastMessage(
            message = message,
            variant = PixoraToastVariant.Error,
            durationMillis = durationMillis,
        )
    }

    fun dismiss() {
        currentToast = null
    }
}

@Composable
fun rememberPixoraToastController(): PixoraToastController = remember { PixoraToastController() }

/**
 * Floating Pill Toast Host positioned cleanly above the Bottom Navigation Bar.
 */
@Composable
fun PixoraToastHost(
    controller: PixoraToastController,
    modifier: Modifier = Modifier,
) {
    val activeToast = controller.currentToast

    LaunchedEffect(activeToast?.id) {
        if (activeToast != null) {
            delay(activeToast.durationMillis)
            if (controller.currentToast?.id == activeToast.id) {
                controller.dismiss()
            }
        }
    }

    AnimatedContent(
        targetState = activeToast,
        transitionSpec = {
            (fadeIn() + slideInVertically { it / 2 }) togetherWith
                (fadeOut() + slideOutVertically { it / 2 })
        },
        label = "pixora_toast_transition",
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) { toast ->
        if (toast != null) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                PixoraFloatingToastCard(
                    toast = toast,
                    onDismiss = { controller.dismiss() },
                    modifier = Modifier.widthIn(max = 560.dp),
                )
            }
        }
    }
}

/**
 * Exact 4-variant Stitch floating pill toast card (Success, Cart Action, Undo/Info, Error).
 */
@Composable
fun PixoraFloatingToastCard(
    toast: PixoraToastMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = PixoraRadii.Full,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
        ),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .testTag("floating_toast_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ToastLeadingBadge(variant = toast.variant)

            Text(
                text = toast.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            when (val variant = toast.variant) {
                is PixoraToastVariant.Success -> Unit

                is PixoraToastVariant.CartAction -> {
                    Box(
                        modifier = Modifier
                            .testTag("toast_view_cart_button")
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(PixoraRadii.Full)
                            .clickable {
                                onDismiss()
                                variant.onAction()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = variant.actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                is PixoraToastVariant.UndoInfo -> {
                    Box(
                        modifier = Modifier
                            .testTag("toast_undo_button")
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(PixoraRadii.Full)
                            .clickable {
                                onDismiss()
                                variant.onUndo()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = variant.actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }

                is PixoraToastVariant.Error -> {
                    Box(
                        modifier = Modifier
                            .testTag("toast_dismiss_button")
                            .size(40.dp)
                            .clip(PixoraRadii.Full)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_dismiss),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToastLeadingBadge(variant: PixoraToastVariant) {
    val extended = PixoraTheme.extendedColors
    when (variant) {
        is PixoraToastVariant.Success -> {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(PixoraRadii.Full)
                    .background(extended.toastSuccessContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = extended.toastSuccessOnContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        is PixoraToastVariant.CartAction -> {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(PixoraRadii.Full)
                    .background(PixoraGradients.primaryDiagonal),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ShoppingCart,
                    contentDescription = null,
                    tint = extended.onBrandGradient,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        is PixoraToastVariant.UndoInfo -> {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(PixoraRadii.Full)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                        shape = PixoraRadii.Full,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        is PixoraToastVariant.Error -> {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(PixoraRadii.Full)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
