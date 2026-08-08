package com.fittrack.ai.data.repository

import com.fittrack.ai.data.local.dao.FoodEntryDao
import com.fittrack.ai.data.local.entities.FoodEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class FoodRepository(private val dao: FoodEntryDao) {
    fun getEntriesForDateFlow(dateString: String): Flow<List<FoodEntryEntity>> {
        return dao.getEntriesForDateFlow(dateString)
    }

    suspend fun insertEntry(entry: FoodEntryEntity) = withContext(Dispatchers.IO) {
        dao.insert(entry)
    }

    suspend fun deleteEntry(entry: FoodEntryEntity) = withContext(Dispatchers.IO) {
        dao.delete(entry)
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        dao.deleteAll()
    }
}
