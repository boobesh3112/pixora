package com.pixora.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.pixora.app.data.local.entity.ShareHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShareHistoryDao {

    @Query("SELECT * FROM share_history ORDER BY createdAt DESC, id DESC")
    fun observeAllHistory(): Flow<List<ShareHistoryEntity>>

    @Query("SELECT * FROM share_history ORDER BY createdAt DESC, id DESC")
    suspend fun getAllHistory(): List<ShareHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHistory(entry: ShareHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllHistory(entries: List<ShareHistoryEntity>)

    @Query("UPDATE share_history SET destinationLabel = :destinationLabel WHERE id = :id")
    suspend fun updateDestinationLabel(id: Long, destinationLabel: String): Int

    @Query("DELETE FROM share_history")
    suspend fun clearAllHistory(): Int
}
