package com.fittrack.ai.data.repository

import com.fittrack.ai.data.local.dao.WeightEntryDao
import com.fittrack.ai.data.local.entities.WeightEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WeightRepository(private val dao: WeightEntryDao) {
    fun getAllWeightEntriesFlow(): Flow<List<WeightEntryEntity>> {
        return dao.getAllWeightEntriesFlow()
    }

    suspend fun getLatestWeight(): WeightEntryEntity? = withContext(Dispatchers.IO) {
        dao.getLatestWeightEntry()
    }

    suspend fun insertWeight(entry: WeightEntryEntity) = withContext(Dispatchers.IO) {
        dao.insert(entry)
    }

    suspend fun deleteWeight(entry: WeightEntryEntity) = withContext(Dispatchers.IO) {
        dao.delete(entry)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        dao.deleteAll()
    }
}
