package com.pixora.app.feature.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pixora.app.BuildConfig
import com.pixora.app.R
import com.pixora.app.core.components.PixoraDeleteWarningDialog
import com.pixora.app.core.components.PixoraTabTopBar
import com.pixora.app.core.components.PixoraTonalAccentIconButton
import com.pixora.app.core.design.PixoraBrandBlue
import com.pixora.app.core.design.PixoraBrandViolet
import com.pixora.app.core.design.PixoraMonoSmall
import com.pixora.app.core.design.PixoraMotion
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.core.design.rememberReducedMotionEnabled
import com.pixora.app.domain.model.BusinessProfile
import com.pixora.app.domain.model.ThemeMode
import com.pixora.app.feature.settings.components.DeveloperInfoCard
import java.io.File
import kotlin.math.abs

@Composable
fun SettingsScreen(
    businessProfile: BusinessProfile,
    themeMode: ThemeMode,
    soundEffectsEnabled: Boolean,
    storageUsageLabel: String,
    onEditProfileClick: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleSoundEffects: (Boolean) -> Unit,
    onManageCategoriesClick: () -> Unit,
    onBackupRestoreClick: () -> Unit,
    onShareHistoryClick: () -> Unit,
    onStorageUsageClick: () -> Unit,
    onClearShareHistoryClick: () -> Unit,
    onShowErrorToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("settings_screen"),
    ) {
        PixoraTabTopBar(
            title = stringResource(R.string.settings_title),
            leadingIcon = Icons.Outlined.Settings,
            leadingIconTint = MaterialTheme.colorScheme.primary,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Top: Business Profile Card (exact Stitch layout)
                item(key = "business_profile_card") {
                    BusinessProfileCard(
                        profile = businessProfile,
                        onEditClick = onEditProfileClick,
                    )
                }

                // Group 1: Appearance (Light / Dark / System segmented pill toggle)
                item(key = "section_appearance") {
                    SettingsGroup(title = stringResource(R.string.settings_section_appearance)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = stringResource(R.string.settings_theme_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            ThemeSegmentedControl(
                                selectedMode = themeMode,
                                onSelectMode = onSelectThemeMode,
                            )
                        }

                        SettingsRowDivider()

                        SoundEffectsToggleRow(
                            enabled = soundEffectsEnabled,
                            onCheckedChange = onToggleSoundEffects,
                        )
                    }
                }

                // Group 2: Catalogue & Data
                item(key = "section_catalogue_data") {
                    SettingsGroup(title = stringResource(R.string.settings_section_catalogue_data)) {
                        SettingsActionRow(
                            icon = Icons.Outlined.Category,
                            title = stringResource(R.string.settings_manage_categories),
                            showChevron = true,
                            onClick = onManageCategoriesClick,
                            testTag = "settings_manage_categories",
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            icon = Icons.Outlined.Backup,
                            title = stringResource(R.string.settings_backup_restore),
                            showChevron = true,
                            onClick = onBackupRestoreClick,
                            testTag = "settings_backup_restore",
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            icon = Icons.Outlined.History,
                            title = stringResource(R.string.settings_share_history),
                            showChevron = true,
                            onClick = onShareHistoryClick,
                            testTag = "settings_share_history",
                        )
                        SettingsRowDivider()
                        SettingsValueRow(
                            icon = Icons.Outlined.Storage,
                            title = stringResource(R.string.settings_storage_usage),
                            value = storageUsageLabel,
                            onClick = onStorageUsageClick,
                            testTag = "settings_storage_usage",
                        )
                        SettingsRowDivider()
                        SettingsActionRow(
                            icon = Icons.Outlined.DeleteSweep,
                            title = stringResource(R.string.settings_clear_share_history),
                            iconTint = MaterialTheme.colorScheme.error,
                            titleColor = MaterialTheme.colorScheme.error,
                            showChevron = false,
                            onClick = { showClearHistoryDialog = true },
                            testTag = "settings_clear_share_history",
                        )
                    }
                }

                // Group 3: About (Privacy & App Version + Developer Info Card)
                item(key = "section_about") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SettingsGroup(title = stringResource(R.string.settings_section_about)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(22.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_privacy_info),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_privacy_desc),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            SettingsRowDivider()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_app_version),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                Text(
                                    text = BuildConfig.VERSION_NAME,
                                    style = PixoraMonoSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        DeveloperInfoCard(
                            onShowErrorToast = onShowErrorToast,
                        )
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        PixoraDeleteWarningDialog(
            title = stringResource(R.string.delete_warning_clear_history_title),
            message = stringResource(R.string.delete_warning_clear_history_body),
            confirmLabel = stringResource(R.string.action_clear),
            icon = Icons.Outlined.DeleteSweep,
            cancelTestTag = "settings_clear_history_cancel",
            confirmTestTag = "settings_clear_history_confirm",
            onDismiss = { showClearHistoryDialog = false },
            onConfirm = {
                showClearHistoryDialog = false
                onClearShareHistoryClick()
            },
        )
    }
}

@Composable
private fun BusinessProfileCard(
    profile: BusinessProfile,
    onEditClick: () -> Unit,
) {
    val ownerDisplay = profile.ownerName
        .takeIf { it.isNotBlank() }
        ?: stringResource(R.string.profile_default_owner)
    val businessDisplay = profile.businessName
        .takeIf { it.isNotBlank() }
        ?: stringResource(R.string.profile_default_business)

    Surface(
        shape = PixoraRadii.Xxl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, PixoraTheme.extendedColors.cardAccentBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_business_profile_card")
            .shadow(
                elevation = 10.dp,
                shape = PixoraRadii.Xxl,
                ambientColor = PixoraBrandViolet.copy(alpha = 0.14f),
                spotColor = PixoraBrandViolet.copy(alpha = 0.18f),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Circular 64dp Profile Photo + Overlapping 28dp rounded-square Business Logo badge
                Box(modifier = Modifier.size(64.dp)) {
                    val photoFile = profile.profilePhotoPath?.let(::File)?.takeIf { it.exists() }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(PixoraRadii.Full)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
                                shape = PixoraRadii.Full,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (photoFile != null) {
                            AsyncImage(
                                model = photoFile,
                                contentDescription = ownerDisplay,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }

                    // Overlapping Business Logo badge
                    val logoFile = profile.businessLogoPath?.let(::File)?.takeIf { it.exists() }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                            .size(28.dp)
                            .clip(PixoraRadii.Default)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(
                                width = 1.dp,
                                color = PixoraBrandBlue.copy(alpha = 0.40f),
                                shape = PixoraRadii.Default,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (logoFile != null) {
                            AsyncImage(
                                model = logoFile,
                                contentDescription = businessDisplay,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                // Owner Name, Business Name, Local Offline Profile pill
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Column {
                        Text(
                            text = ownerDisplay,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = businessDisplay,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Surface(
                        shape = PixoraRadii.Full,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_local_offline_profile),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Right: 48dp Circular Tonal Edit Button
            PixoraTonalAccentIconButton(
                icon = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.cd_edit_profile),
                onClick = onEditClick,
                testTag = "settings_edit_profile_button",
            )
        }
    }
}

@Composable
private fun ThemeSegmentedControl(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
) {
    val options = listOf(
        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
        ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
    )

    val selectedIndex = options.indexOfFirst { it.first == selectedMode }.coerceAtLeast(0)
    val reducedMotion = rememberReducedMotionEnabled()
    val capsulePosition = remember { Animatable(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex, reducedMotion) {
        if (reducedMotion) {
            capsulePosition.snapTo(selectedIndex.toFloat())
        } else {
            capsulePosition.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = PixoraMotion.ThemeCapsuleSpring,
            )
        }
    }

    val selectedTextColor = PixoraTheme.extendedColors.onBrandGradient
    val unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PixoraRadii.Full)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(4.dp)
            .drawBehind {
                // Single sliding blue-to-violet gradient capsule rendered in draw phase
                val itemCount = options.size
                if (itemCount == 0 || size.width <= 0f) return@drawBehind

                val gapPx = 4.dp.toPx()
                val segmentWidth = (size.width - gapPx * (itemCount - 1)) / itemCount
                val capsuleLeft = capsulePosition.value * (segmentWidth + gapPx)
                val cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)

                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(PixoraBrandBlue, PixoraBrandViolet),
                        startX = capsuleLeft,
                        endX = capsuleLeft + segmentWidth,
                    ),
                    topLeft = Offset(capsuleLeft, 0f),
                    size = Size(segmentWidth, size.height),
                    cornerRadius = cornerRadius,
                )
            },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, (mode, label) ->
            val isSelected = mode == selectedMode
            val interactionSource = remember { MutableInteractionSource() }
            val selectionOverlap = (1f - abs(capsulePosition.value - index)).coerceIn(0f, 1f)
            val labelColor = lerp(unselectedTextColor, selectedTextColor, selectionOverlap)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("theme_option_${mode.storageKey}")
                    .clip(PixoraRadii.Full)
                    .semantics { selected = isSelected }
                    .clickable(
                        role = Role.RadioButton,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelectMode(mode) },
                    )
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = labelColor,
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = PixoraRadii.Xxl,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    showChevron: Boolean,
    onClick: () -> Unit,
    testTag: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
            )
        }

        if (showChevron) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SettingsValueRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SoundEffectsToggleRow(
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .testTag("settings_sound_effects_row")
            .clickable(role = Role.Switch) { onCheckedChange(!enabled) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (enabled) {
                Icons.AutoMirrored.Outlined.VolumeUp
            } else {
                Icons.AutoMirrored.Outlined.VolumeOff
            },
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_sound_effects_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_sound_effects_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Switch(
            checked = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PixoraTheme.extendedColors.onBrandGradient,
                checkedTrackColor = PixoraBrandViolet,
                checkedBorderColor = PixoraBrandBlue,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainer,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.testTag("settings_sound_effects_switch"),
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
    )
}
