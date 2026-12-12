package com.pixora.app.data.repository

import com.pixora.app.data.local.dao.ShareHistoryDao
import com.pixora.app.data.local.entity.ShareHistoryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Reactive offline repository for local share history snapshots.
 * Always records status as "Share Initiated" (never "Delivered").
 */
class ShareHistoryRepository(
    private val shareHistoryDao: ShareHistoryDao,
) {
    val history: Flow<List<ShareHistoryEntity>> = shareHistoryDao.observeAllHistory()

    suspend fun recordShareInitiated(
        sharedProductIds: List<Long>,
        sharedProductNames: List<String>,
        customerName: String? = null,
        customerPhone: String? = null,
        destinationLabel: String? = DEFAULT_DESTINATION,
    ): Long {
        val entry = ShareHistoryEntity(
            createdAt = System.currentTimeMillis(),
            customerName = customerName?.trim()?.takeIf { it.isNotEmpty() },
            customerPhone = customerPhone?.trim()?.takeIf { it.isNotEmpty() },
            destinationLabel = destinationLabel?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_DESTINATION,
            sharedProductNames = sharedProductNames.toList(),
            sharedProductIds = sharedProductIds.toList(),
            itemCount = sharedProductIds.size.coerceAtLeast(sharedProductNames.size),
            status = ShareHistoryEntity.STATUS_SHARE_INITIATED,
        )
        return shareHistoryDao.insertHistory(entry)
    }

    suspend fun updateDestinationLabel(historyId: Long, destinationLabel: String) {
        val cleaned = destinationLabel.trim()
        if (historyId <= 0L || cleaned.isEmpty()) return
        shareHistoryDao.updateDestinationLabel(id = historyId, destinationLabel = cleaned)
    }

    suspend fun clearHistory() {
        shareHistoryDao.clearAllHistory()
    }

    companion object {
        const val DEFAULT_DESTINATION = "Android Sharesheet"
    }
}
