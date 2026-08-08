package com.fittrack.ai.data.repository

import com.fittrack.ai.data.local.dao.AIConversationDao
import com.fittrack.ai.data.local.entities.AIConversationEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class AICoachRepository(private val dao: AIConversationDao) {
    fun getAllMessagesFlow(): Flow<List<AIConversationEntity>> {
        return dao.getAllMessagesFlow()
    }

    suspend fun insertMessage(message: AIConversationEntity) = withContext(Dispatchers.IO) {
        dao.insert(message)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        dao.deleteAll()
    }
}
