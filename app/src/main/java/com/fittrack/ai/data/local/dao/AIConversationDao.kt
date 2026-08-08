package com.fittrack.ai.data.local.dao

import androidx.room.*
import com.fittrack.ai.data.local.entities.AIConversationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AIConversationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: AIConversationEntity)

    @Query("SELECT * FROM ai_conversations ORDER BY timestamp ASC")
    fun getAllMessagesFlow(): Flow<List<AIConversationEntity>>

    @Query("DELETE FROM ai_conversations")
    suspend fun deleteAll()
}
