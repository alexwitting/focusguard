package com.focusguard.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.focusguard.core.data.local.entity.WebsitePauseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PauseDao {
    @Query("SELECT * FROM website_pauses WHERE startedAt >= :sinceMillis ORDER BY startedAt ASC")
    fun getSince(sinceMillis: Long): Flow<List<WebsitePauseEntity>>

    @Insert
    suspend fun insert(entity: WebsitePauseEntity)

    @Query("DELETE FROM website_pauses WHERE startedAt < :beforeMillis")
    suspend fun deleteBefore(beforeMillis: Long)
}
