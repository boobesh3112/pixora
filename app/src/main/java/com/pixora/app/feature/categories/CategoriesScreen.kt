package com.pixora.app.feature.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pixora.app.R
import com.pixora.app.core.audio.LocalSoundEffectManager
import com.pixora.app.core.components.CartActionButtonWithBadge
import com.pixora.app.core.components.PixoraDeleteWarningDialog
import com.pixora.app.core.components.PixoraSurfaceIconButton
import com.pixora.app.core.components.PixoraTabTopBar
import com.pixora.app.core.design.PixoraGradients
import com.pixora.app.core.design.PixoraRadii
import com.pixora.app.core.design.PixoraTheme
import com.pixora.app.domain.model.CategoryWithCount
import com.pixora.app.feature.home.HomeCategoryFilter

@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel,
    cartCount: Int,
    onCartClick: () -> Unit,
    onSelectCategoryForCatalogue: (HomeCategoryFilter) -> Unit,
    onShowSuccessToast: (String) -> Unit,
    onShowErrorToast: (String) -> Unit,
    addCategoryTrigger: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val soundEffects = LocalSoundEffectManager.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showSearch by rememberSaveable { mutableStateOf(false) }

    // Dialog states
    var showAddDialog by remember { mutableStateOf(false) }
    var addDialogName by remember { mutableStateOf("") }
    var addDialogError by remember { mutableStateOf<String?>(null) }
    var isAdding by remember { mutableStateOf(false) }

    LaunchedEffect(addCategoryTrigger) {
        if (addCategoryTrigger > 0) {
            addDialogName = ""
            addDialogError = null
            showAddDialog = true
        }
    }

    var renameTarget by remember { mutableStateOf<CategoryWithCount?>(null) }
    var renameDialogName by remember { mutableStateOf("") }
    var renameDialogError by remember { mutableStateOf<String?>(null) }
    var isRenaming by remember { mutableStateOf(false) }

    var deleteTarget by remember { mutableStateOf<CategoryWithCount?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    val uncategorizedTitle = stringResource(R.string.categories_no_category)
    val trimmedQuery = uiState.searchQuery.trim()
    val showNoCategoryRow = trimmedQuery.isEmpty() ||
        uncategorizedTitle.contains(trimmedQuery, ignoreCase = true)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .testTag("categories_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PixoraTabTopBar(
                title = stringResource(R.string.categories_title),
                leadingIcon = Icons.Outlined.Sell,
                leadingIconTint = MaterialTheme.colorScheme.primary,
                actions = {
                    PixoraSurfaceIconButton(
                        icon = if (showSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        onClick = {
                            showSearch = !showSearch
                            if (!showSearch) viewModel.onSearchQueryChange("")
                        },
                        testTag = "categories_search_button",
                    )
                    CartActionButtonWithBadge(
                        cartCount = cartCount,
                        onClick = onCartClick,
                        testTag = "categories_cart_button",
                    )
                },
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
                        .widthIn(max = 600.dp)
                        .testTag("categories_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 112.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (showSearch) {
                        item(key = "categories_search_field") {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = viewModel::onSearchQueryChange,
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.categories_search_placeholder),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(
                                            onClick = { viewModel.onSearchQueryChange("") },
                                            modifier = Modifier.testTag("categories_search_clear_button"),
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
                                    .testTag("categories_search_input"),
                            )
                        }
                    }

                    // User Categories from Room
                    itemsIndexed(
                        items = uiState.categories,
                        key = { _, category -> "category_${category.id}" },
                    ) { index, category ->
                        CategoryItemCard(
                            category = category,
                            useSecondaryAccent = index % 2 == 1,
                            onCardClick = {
                                onSelectCategoryForCatalogue(
                                    HomeCategoryFilter.Category(category.id, category.name),
                                )
                            },
                            onRenameClick = {
                                renameTarget = category
                                renameDialogName = category.name
                                renameDialogError = null
                            },
                            onDeleteClick = {
                                deleteTarget = category
                            },
                        )
                    }

                    // Built-in "No Category" Summary Row (always visible unless filtered out by search)
                    if (showNoCategoryRow) {
                        item(key = "no_category_row") {
                            NoCategorySummaryCard(
                                title = uncategorizedTitle,
                                uncategorizedCount = uiState.uncategorizedProductCount,
                                onClick = {
                                    onSelectCategoryForCatalogue(HomeCategoryFilter.Uncategorized)
                                },
                            )
                        }
                    }

                    // Empty or No-Search-Match Guidance Card
                    if (uiState.totalCategoryCount == 0 && trimmedQuery.isEmpty()) {
                        item(key = "categories_empty_hint") {
                            CategoriesEmptyHintCard()
                        }
                    } else if (uiState.categories.isEmpty() && !showNoCategoryRow) {
                        item(key = "categories_no_matches") {
                            CategoriesNoMatchesCard()
                        }
                    }
                }
            }
        }
    }

    // Add Category Dialog
    if (showAddDialog) {
        CategoryNameDialog(
            title = stringResource(R.string.categories_dialog_add_title),
            confirmLabel = stringResource(R.string.categories_dialog_create),
            name = addDialogName,
            errorMessage = addDialogError,
            isSubmitting = isAdding,
            onNameChange = {
                addDialogName = it
                addDialogError = null
            },
            onDismiss = {
                showAddDialog = false
                addDialogError = null
            },
            onConfirm = {
                if (isAdding) return@CategoryNameDialog
                isAdding = true
                viewModel.addCategory(
                    rawName = addDialogName,
                    onSuccess = { created ->
                        isAdding = false
                        showAddDialog = false
                        addDialogName = ""
                        addDialogError = null
                        onShowSuccessToast(
                            context.getString(R.string.toast_category_created, created),
                        )
                    },
                    onValidationError = { errorMsg ->
                        isAdding = false
                        addDialogError = errorMsg
                        soundEffects?.playError()
                    },
                )
            },
        )
    }

    // Rename Category Dialog
    val activeRename = renameTarget
    if (activeRename != null) {
        CategoryNameDialog(
            title = stringResource(R.string.categories_dialog_rename_title),
            confirmLabel = stringResource(R.string.categories_dialog_save),
            name = renameDialogName,
            errorMessage = renameDialogError,
            isSubmitting = isRenaming,
            onNameChange = {
                renameDialogName = it
                renameDialogError = null
            },
            onDismiss = {
                renameTarget = null
                renameDialogError = null
            },
            onConfirm = {
                if (isRenaming) return@CategoryNameDialog
                isRenaming = true
                viewModel.renameCategory(
                    categoryId = activeRename.id,
                    rawNewName = renameDialogName,
                    onSuccess = { renamed ->
                        isRenaming = false
                        renameTarget = null
                        renameDialogError = null
                        onShowSuccessToast(
                            context.getString(R.string.toast_category_renamed, renamed),
                        )
                    },
                    onValidationError = { errorMsg ->
                        isRenaming = false
                        renameDialogError = errorMsg
                        soundEffects?.playError()
                    },
                )
            },
        )
    }

    // Universal Delete Warning Dialog — Delete Category
    val activeDelete = deleteTarget
    if (activeDelete != null) {
        PixoraDeleteWarningDialog(
            title = stringResource(R.string.delete_warning_category_title, activeDelete.name),
            message = stringResource(R.string.delete_warning_category_body, activeDelete.name),
            confirmLabel = stringResource(R.string.action_delete),
            icon = Icons.Outlined.Delete,
            isProcessing = isDeleting,
            cancelTestTag = "delete_category_cancel_button",
            confirmTestTag = "delete_category_confirm_button",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                if (isDeleting) return@PixoraDeleteWarningDialog
                isDeleting = true
                viewModel.deleteCategory(
                    categoryId = activeDelete.id,
                    onSuccess = {
                        isDeleting = false
                        deleteTarget = null
                        soundEffects?.playRemove()
                        onShowSuccessToast(
                            context.getString(R.string.toast_category_deleted),
                        )
                    },
                    onError = { errorMsg ->
                        isDeleting = false
                        deleteTarget = null
                        onShowErrorToast(errorMsg)
                    },
                )
            },
        )
    }
}

@Composable
private fun CategoryItemCard(
    category: CategoryWithCount,
    useSecondaryAccent: Boolean,
    onCardClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val countLabel = if (category.productCount == 1) {
        stringResource(R.string.categories_product_count_one)
    } else {
        stringResource(R.string.categories_product_count_many, category.productCount)
    }

    val badgeContainerColor = if (useSecondaryAccent) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val badgeIconTint = if (useSecondaryAccent) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        onClick = onCardClick,
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("category_card_${category.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(PixoraRadii.Lg)
                        .background(badgeContainerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (useSecondaryAccent) {
                            Icons.Outlined.Category
                        } else {
                            Icons.Outlined.Sell
                        },
                        contentDescription = null,
                        tint = badgeIconTint,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("category_more_button_${category.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = PixoraRadii.Lg,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.categories_action_rename),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRenameClick()
                        },
                        modifier = Modifier.testTag("category_rename_menu_item_${category.id}"),
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.categories_action_delete),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick()
                        },
                        modifier = Modifier.testTag("category_delete_menu_item_${category.id}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoCategorySummaryCard(
    title: String,
    uncategorizedCount: Int,
    onClick: () -> Unit,
) {
    val countLabel = if (uncategorizedCount == 1) {
        stringResource(R.string.categories_product_count_one)
    } else {
        stringResource(R.string.categories_product_count_many, uncategorizedCount)
    }

    Surface(
        onClick = onClick,
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("no_category_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(PixoraRadii.Lg)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CategoriesEmptyHintCard() {
    Surface(
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("categories_empty_hint_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(PixoraRadii.Lg)
                    .background(PixoraGradients.tonalAccentButton)
                    .border(
                        1.dp,
                        PixoraTheme.extendedColors.cardAccentBorder,
                        PixoraRadii.Lg,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Category,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = stringResource(R.string.categories_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.categories_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CategoriesNoMatchesCard() {
    Surface(
        shape = PixoraRadii.Xl,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("categories_no_matches_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(PixoraRadii.Lg)
                    .background(PixoraGradients.tonalAccentButton)
                    .border(
                        1.dp,
                        PixoraTheme.extendedColors.cardAccentBorder,
                        PixoraRadii.Lg,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = stringResource(R.string.categories_no_matches_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.categories_no_matches_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
