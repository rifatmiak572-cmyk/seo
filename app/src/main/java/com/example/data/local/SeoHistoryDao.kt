package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SeoHistoryDao {
    @Query("SELECT * FROM seo_history ORDER BY createdAtMillis DESC")
    fun observeAllHistory(): Flow<List<SeoHistoryEntity>>

    @Query("SELECT * FROM seo_history WHERE id = :id LIMIT 1")
    suspend fun getHistoryById(id: String): SeoHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entity: SeoHistoryEntity)

    @Query("DELETE FROM seo_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM seo_history")
    suspend fun clearAll()
}
