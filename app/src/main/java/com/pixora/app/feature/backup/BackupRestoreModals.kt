package com.pixora.app.feature.backup

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixora.app.R
import com.pixora.app.core.audio.LocalSoundEffectManager
import com.pixora.app.core.backup.BackupError
import com.pixora.app.core.backup.BackupProgress
import com.pixora.app.core.backup.BackupSummaryStats
import com.pixora.app.core.backup.SelectedBackupFileInfo
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.design.PixoraBrandBlue
import com.pixora.app.core.design.PixoraBrandNavy
import com.pixora.app.core.design.PixoraBrandViolet
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.storage.ImageStorageManager
import kotlin.math.roundToInt

private const val MIN_PASSWORD_LENGTH = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBackupPasswordSheet(
    onDismiss: () -> Unit,
    onConfirmPassword: (CharArray) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val soundEffects = LocalSoundEffectManager.current
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var errorMessageRes by remember { mutableStateOf<Int?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = PixoraBrandNavy.copy(alpha = 0.55f),
        dragHandle = { PixoraSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header: Circular lock/shield badge + title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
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
                        imageVector = Icons.Outlined.EnhancedEncryption,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.backup_encrypt_modal_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Password field
            BackupPasswordField(
                label = stringResource(R.string.backup_create_password_label),
                placeholder = stringResource(R.string.backup_create_password_placeholder),
                value = password,
                onValueChange = {
                    password = it
                    if (errorMessageRes != null) errorMessageRes = null
                },
                visible = showPassword,
                onToggleVisible = { showPassword = !showPassword },
                isError = errorMessageRes != null,
                imeAction = ImeAction.Next,
                testTag = "backup_create_password_input",
            )

            // Confirm Password field
            BackupPasswordField(
                label = stringResource(R.string.backup_confirm_password_label),
                placeholder = stringResource(R.string.backup_confirm_password_placeholder),
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    if (errorMessageRes != null) errorMessageRes = null
                },
                visible = showConfirmPassword,
                onToggleVisible = { showConfirmPassword = !showConfirmPassword },
                isError = errorMessageRes != null,
                imeAction = ImeAction.Done,
                testTag = "backup_confirm_password_input",
            )

            errorMessageRes?.let { resId ->
                Text(
                    text = stringResource(resId),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("backup_create_password_error"),
                )
            }

            // Offline lost-password warning note
            WarningBannerCard(
                icon = Icons.Outlined.WarningAmber,
                message = stringResource(R.string.backup_password_warning),
            )

            // Primary + Cancel CTAs
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PixoraGradientButton(
                    text = stringResource(R.string.backup_encrypt_export_cta),
                    leadingIcon = Icons.Outlined.Lock,
                    onClick = {
                        when {
                            password.length < MIN_PASSWORD_LENGTH -> {
                                errorMessageRes = R.string.backup_error_password_short
                                soundEffects?.playError()
                            }
                            password != confirmPassword -> {
                                errorMessageRes = R.string.backup_error_password_mismatch
                                soundEffects?.playError()
                            }
                            else -> {
                                val chars = password.toCharArray()
                                password = ""
                                confirmPassword = ""
                                onConfirmPassword(chars)
                            }
                        }
                    },
                    testTag = "backup_encrypt_export_button",
                )

                SheetOutlinedCancelButton(
                    onClick = onDismiss,
                    testTag = "backup_create_password_cancel",
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestoreConfirmationSheet(
    fileInfo: SelectedBackupFileInfo,
    inlineError: BackupError?,
    onDismiss: () -> Unit,
    onConfirmRestore: (CharArray) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val soundEffects = LocalSoundEffectManager.current
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localEmptyError by remember { mutableStateOf(false) }

    val formattedSize = remember(fileInfo.sizeBytes) {
        if (fileInfo.sizeBytes > 0L) {
            ImageStorageManager.formatStorageBytes(fileInfo.sizeBytes)
        } else {
            "—"
        }
    }

    val errorText = when {
        localEmptyError -> stringResource(R.string.backup_error_password_required)
        inlineError == BackupError.WRONG_PASSWORD_OR_CORRUPTED ->
            stringResource(R.string.backup_error_wrong_password)
        inlineError != null -> stringResource(R.string.backup_error_storage_io)
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = PixoraBrandNavy.copy(alpha = 0.55f),
        dragHandle = { PixoraSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header: Circular badge + title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(PixoraRadii.Full)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.backup_restore_modal_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Selected .pxb File Preview Card + AES-256 Encrypted shield pill
            Surface(
                shape = PixoraRadii.Xl,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = PixoraRadii.Md,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                        ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.FolderZip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = fileInfo.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = formattedSize,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = PixoraRadii.Full,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = PixoraTheme.extendedColors.cardAccentBorder,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VerifiedUser,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.backup_aes_encrypted_pill),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Enter Backup Password Field
            BackupPasswordField(
                label = stringResource(R.string.backup_enter_password_label),
                placeholder = stringResource(R.string.backup_enter_password_placeholder),
                value = password,
                onValueChange = {
                    password = it
                    if (localEmptyError) localEmptyError = false
                },
                visible = showPassword,
                onToggleVisible = { showPassword = !showPassword },
                isError = errorText != null,
                imeAction = ImeAction.Done,
                testTag = "backup_restore_password_input",
            )

            if (errorText != null) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("backup_restore_password_error"),
                )
            }

            // Amber Warning Banner
            WarningBannerCard(
                icon = Icons.Outlined.WarningAmber,
                message = stringResource(R.string.backup_restore_warning),
            )

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PixoraGradientButton(
                    text = stringResource(R.string.backup_decrypt_restore_cta),
                    leadingIcon = Icons.Outlined.Lock,
                    onClick = {
                        if (password.isEmpty()) {
                            localEmptyError = true
                            soundEffects?.playError()
                        } else {
                            val chars = password.toCharArray()
                            password = ""
                            onConfirmRestore(chars)
                        }
                    },
                    testTag = "backup_decrypt_restore_button",
                )

                SheetOutlinedCancelButton(
                    onClick = onDismiss,
                    testTag = "backup_restore_cancel_button",
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupProgressSheet(
    isRestore: Boolean,
    progress: BackupProgress,
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target -> target != SheetValue.Hidden },
    )
    BackHandler(enabled = true) { /* Non-dismissible while encrypting/restoring */ }

    val clampedFraction = progress.fraction.coerceIn(0f, 1f)
    val percent = (clampedFraction * 100f).roundToInt()

    val infiniteTransition = rememberInfiniteTransition(label = "backup_spinner")
    val spinDegrees by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spin_angle",
    )

    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)

    ModalBottomSheet(
        onDismissRequest = { /* Non-dismissible */ },
        sheetState = sheetState,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = PixoraBrandNavy.copy(alpha = 0.55f),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .testTag("backup_progress_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Animated spinning gradient ring around circular badge
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(80.dp)) {
                    drawCircle(
                        color = trackColor,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                    rotate(degrees = spinDegrees) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    PixoraBrandBlue,
                                    PixoraBrandViolet,
                                    PixoraBrandBlue.copy(alpha = 0f),
                                ),
                            ),
                            startAngle = 0f,
                            sweepAngle = 220f,
                            useCenter = false,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(PixoraRadii.Full)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isRestore) Icons.Outlined.Sync else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Text(
                text = stringResource(
                    if (isRestore) {
                        R.string.backup_progress_restore_title
                    } else {
                        R.string.backup_progress_export_title
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            // Gradient Linear Progress Bar + Step & Percentage Row
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(PixoraRadii.Full)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = clampedFraction.coerceAtLeast(0.04f))
                            .fillMaxHeight()
                            .clip(PixoraRadii.Full)
                            .background(PixoraGradients.primaryHorizontal),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = progress.stepText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // Reassurance offline note
            Surface(
                shape = PixoraRadii.Xl,
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.80f),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.backup_progress_offline_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSuccessSheet(
    isRestore: Boolean,
    stats: BackupSummaryStats,
    onDismiss: () -> Unit,
    onPrimaryAction: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = PixoraTheme.extendedColors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = PixoraBrandNavy.copy(alpha = 0.55f),
        dragHandle = { PixoraSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .testTag("backup_success_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Glowing emerald-green circular checkmark badge (exact Stitch spec)
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = PixoraRadii.Full,
                        ambientColor = extended.restoreSuccessAccent.copy(alpha = 0.35f),
                        spotColor = extended.restoreSuccessAccent.copy(alpha = 0.45f),
                    )
                    .clip(PixoraRadii.Full)
                    .background(extended.restoreSuccessContainer)
                    .border(
                        width = 1.dp,
                        color = extended.restoreSuccessAccent,
                        shape = PixoraRadii.Full,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = extended.toastSuccessOnContainer,
                    modifier = Modifier.size(32.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(
                        if (isRestore) {
                            R.string.backup_success_restore_title
                        } else {
                            R.string.backup_success_export_title
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(
                        if (isRestore) {
                            R.string.backup_success_restore_subtitle
                        } else {
                            R.string.backup_success_export_subtitle
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            // 3-Column Stat Summary Card: Products | Categories | Photos
            Surface(
                shape = PixoraRadii.Lg,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BackupStatColumn(
                        value = stats.productCount.toString(),
                        label = stringResource(R.string.backup_stat_products),
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                    )
                    BackupStatColumn(
                        value = stats.categoryCount.toString(),
                        label = stringResource(R.string.backup_stat_categories),
                        modifier = Modifier.weight(1f),
                    )
                    VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                    )
                    BackupStatColumn(
                        value = stats.photoCount.toString(),
                        label = stringResource(R.string.backup_stat_photos),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            PixoraGradientButton(
                text = stringResource(
                    if (isRestore) R.string.backup_go_to_catalogue else R.string.action_done,
                ),
                onClick = onPrimaryAction,
                testTag = "backup_success_cta_button",
            )
        }
    }
}

@Composable
private fun BackupStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BackupPasswordField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    isError: Boolean,
    imeAction: ImeAction,
    testTag: String,
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f),
        errorBorderColor = MaterialTheme.colorScheme.error,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        cursorColor = MaterialTheme.colorScheme.primary,
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            singleLine = true,
            isError = isError,
            shape = PixoraRadii.Xl,
            colors = fieldColors,
            textStyle = MaterialTheme.typography.bodyLarge,
            visualTransformation = if (visible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = imeAction,
                autoCorrectEnabled = false,
            ),
            trailingIcon = {
                IconButton(
                    onClick = onToggleVisible,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = if (visible) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = stringResource(R.string.cd_toggle_password_visibility),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}

@Composable
private fun WarningBannerCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
) {
    Surface(
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.16f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.30f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Composable
private fun SheetOutlinedCancelButton(
    onClick: () -> Unit,
    testTag: String,
) {
    OutlinedButton(
        onClick = onClick,
        shape = PixoraRadii.Full,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag),
    ) {
        Text(
            text = stringResource(R.string.action_cancel),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun PixoraSheetDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(PixoraRadii.Full)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}
