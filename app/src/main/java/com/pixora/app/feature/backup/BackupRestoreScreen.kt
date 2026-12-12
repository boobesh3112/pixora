package com.pixora.app.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DriveFolderUpload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pixora.app.R
import com.pixora.app.core.audio.LocalSoundEffectManager
import com.pixora.app.core.backup.BackupError
import com.pixora.app.core.components.PixoraGradientButton
import com.pixora.app.core.components.PixoraSubScreenTopBar
import com.pixora.app.core.design.PixoraBrandBlue
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme

@Composable
fun BackupRestoreScreen(
    viewModel: BackupRestoreViewModel,
    onNavigateBack: () -> Unit,
    onGoToCatalogue: () -> Unit,
    onRefreshStorageUsage: () -> Unit,
    onShowErrorToast: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val soundEffects = LocalSoundEffectManager.current

    fun resolveErrorMessage(error: BackupError): String = when (error) {
        BackupError.INVALID_FILE_EXTENSION -> context.getString(R.string.backup_error_invalid_extension)
        BackupError.INVALID_MAGIC_HEADER -> context.getString(R.string.backup_error_invalid_header)
        BackupError.WRONG_PASSWORD_OR_CORRUPTED -> context.getString(R.string.backup_error_wrong_password)
        BackupError.INVALID_MANIFEST -> context.getString(R.string.backup_error_invalid_manifest)
        BackupError.STORAGE_IO_ERROR -> context.getString(R.string.backup_error_storage_io)
    }

    // SAF Export Launcher (CreateDocument -> application/octet-stream, .pxb)
    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { destinationUri ->
        viewModel.onExportDestinationPicked(
            uri = destinationUri,
            onBackupCompleted = {
                soundEffects?.playSuccess()
                onRefreshStorageUsage()
            },
            onError = { error -> onShowErrorToast(resolveErrorMessage(error)) },
        )
    }

    // SAF Import Launcher (OpenDocument -> application/octet-stream & */*)
    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { sourceUri ->
        viewModel.onRestoreFilePicked(
            uri = sourceUri,
            onError = { error -> onShowErrorToast(resolveErrorMessage(error)) },
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("backup_restore_screen"),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PixoraSubScreenTopBar(
                title = stringResource(R.string.backup_title),
                onNavigateBack = onNavigateBack,
            )
        },
        bottomBar = {
            BackupFooterPrivacyNote()
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // 1. Status Summary Card
                BackupStatusSummaryCard(
                    productCount = uiState.productCount,
                    categoryCount = uiState.categoryCount,
                    lastBackupFormattedDate = uiState.lastBackupFormattedDate,
                    lastBackupFormattedSize = uiState.lastBackupFormattedSize,
                )

                // 2. Export Encrypted Backup Card
                ExportBackupCard(
                    onCreateBackupClick = viewModel::openCreatePasswordModal,
                )

                // 3. Restore from File Card
                RestoreBackupCard(
                    onSelectFileClick = {
                        importDocumentLauncher.launch(
                            arrayOf("application/octet-stream", "*/*"),
                        )
                    },
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    // Active Stitch Bottom Sheet Modal
    when (val modal = uiState.modalState) {
        BackupModalState.None -> Unit

        BackupModalState.CreatePassword -> {
            CreateBackupPasswordSheet(
                onDismiss = viewModel::dismissModal,
                onConfirmPassword = { passwordChars ->
                    viewModel.prepareExportWithPassword(
                        password = passwordChars,
                        onLaunchCreateDocument = { suggestedName ->
                            exportDocumentLauncher.launch(suggestedName)
                        },
                    )
                },
            )
        }

        is BackupModalState.RestoreConfirm -> {
            RestoreConfirmationSheet(
                fileInfo = modal.fileInfo,
                inlineError = modal.inlineError,
                onDismiss = viewModel::dismissModal,
                onConfirmRestore = { passwordChars ->
                    viewModel.startRestoreWithPassword(
                        fileInfo = modal.fileInfo,
                        password = passwordChars,
                        onRestoreCompleted = {
                            soundEffects?.playSuccess()
                            onRefreshStorageUsage()
                        },
                        onError = { error -> onShowErrorToast(resolveErrorMessage(error)) },
                        onInlineError = { soundEffects?.playError() },
                    )
                },
            )
        }

        is BackupModalState.InProgress -> {
            BackupProgressSheet(
                isRestore = modal.isRestore,
                progress = modal.progress,
            )
        }

        is BackupModalState.Success -> {
            BackupSuccessSheet(
                isRestore = modal.isRestore,
                stats = modal.stats,
                onDismiss = viewModel::dismissModal,
                onPrimaryAction = {
                    viewModel.dismissModal()
                    if (modal.isRestore) {
                        onGoToCatalogue()
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackupStatusSummaryCard(
    productCount: Int,
    categoryCount: Int,
    lastBackupFormattedDate: String?,
    lastBackupFormattedSize: String?,
) {
    val lastBackupText = if (lastBackupFormattedDate != null && lastBackupFormattedSize != null) {
        stringResource(R.string.backup_last_created, lastBackupFormattedDate, lastBackupFormattedSize)
    } else {
        stringResource(R.string.backup_never_created)
    }

    val productsPill = if (productCount == 1) {
        stringResource(R.string.backup_pill_products_one)
    } else {
        stringResource(R.string.backup_pill_products_many, productCount)
    }

    val categoriesPill = if (categoryCount == 1) {
        stringResource(R.string.backup_pill_categories_one)
    } else {
        stringResource(R.string.backup_pill_categories_many, categoryCount)
    }

    Surface(
        shape = PixoraRadii.Xxl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_status_summary_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = PixoraRadii.Lg,
                            ambientColor = PixoraBrandBlue.copy(alpha = 0.25f),
                            spotColor = PixoraBrandBlue.copy(alpha = 0.30f),
                        )
                        .clip(PixoraRadii.Lg)
                        .background(PixoraGradients.primaryDiagonal),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = PixoraTheme.extendedColors.onBrandGradient,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.backup_status_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = lastBackupText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BackupSummaryPill(text = productsPill)
                BackupSummaryPill(text = categoriesPill)
                BackupSummaryPill(
                    text = stringResource(R.string.backup_pill_aes_protected),
                    highlighted = true,
                )
            }
        }
    }
}

@Composable
private fun BackupSummaryPill(
    text: String,
    highlighted: Boolean = false,
) {
    Surface(
        shape = PixoraRadii.Full,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) {
                PixoraTheme.extendedColors.cardAccentBorder
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (highlighted) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun ExportBackupCard(
    onCreateBackupClick: () -> Unit,
) {
    Surface(
        shape = PixoraRadii.Xxl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(PixoraRadii.Full)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DriveFolderUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.backup_export_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.backup_export_card_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            PixoraGradientButton(
                text = stringResource(R.string.backup_export_cta),
                leadingIcon = Icons.Outlined.UploadFile,
                onClick = onCreateBackupClick,
                testTag = "backup_create_button",
            )
        }
    }
}

@Composable
private fun RestoreBackupCard(
    onSelectFileClick: () -> Unit,
) {
    Surface(
        shape = PixoraRadii.Xxl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.60f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(PixoraRadii.Full)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                            shape = PixoraRadii.Full,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestorePage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.backup_restore_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.backup_restore_card_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedButton(
                onClick = onSelectFileClick,
                shape = PixoraRadii.Full,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("backup_select_file_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.backup_restore_cta),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun BackupFooterPrivacyNote() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = PixoraRadii.Xl,
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.70f),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(18.dp),
                )
                Text(
                    text = stringResource(R.string.backup_footer_privacy),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
