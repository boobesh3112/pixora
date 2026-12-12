package com.pixora.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local audit log of initiated multi-image shares.
 * Stores snapshots of [sharedProductNames] and [sharedProductIds] so history remains intact
 * even if products are later edited or deleted.
 */
@Entity(
    tableName = "share_history",
    indices = [
        Index(value = ["createdAt"]),
    ],
)
data class ShareHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val createdAt: Long,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val destinationLabel: String? = null,
    val sharedProductNames: List<String>,
    val sharedProductIds: List<Long>,
    val itemCount: Int,
    val status: String = STATUS_SHARE_INITIATED,
) {
    companion object {
        const val STATUS_SHARE_INITIATED = "Share Initiated"
    }
}
