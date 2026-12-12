package com.pixora.app.domain.model

import java.util.UUID

sealed interface PixoraToastVariant {
    data object Success : PixoraToastVariant
    data class CartAction(
        val actionLabel: String = "View Cart",
        val onAction: () -> Unit,
    ) : PixoraToastVariant

    data class UndoInfo(
        val actionLabel: String = "Undo",
        val onUndo: () -> Unit,
    ) : PixoraToastVariant

    data object Error : PixoraToastVariant
}

data class PixoraToastMessage(
    val id: String = UUID.randomUUID().toString(),
    val message: String,
    val variant: PixoraToastVariant,
    val durationMillis: Long = 3500L,
)
