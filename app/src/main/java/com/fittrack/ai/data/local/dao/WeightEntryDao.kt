package com.fittrack.ai.data.local.dao

import androidx.room.*
import com.fittrack.ai.data.local.entities.WeightEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WeightEntryEntity)

    @Delete
    suspend fun delete(entry: WeightEntryEntity)

    @Query("SELECT * FROM weight_entries ORDER BY timestamp DESC")
    fun getAllWeightEntriesFlow(): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weight_entries ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestWeightEntry(): WeightEntryEntity?

    @Query("DELETE FROM weight_entries")
    suspend fun deleteAll()
}
