package com.fittrack.ai.data.local.dao

import androidx.room.*
import com.fittrack.ai.data.local.entities.FoodEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FoodEntryEntity)

    @Delete
    suspend fun delete(entry: FoodEntryEntity)

    @Query("DELETE FROM food_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM food_entries WHERE dateString = :dateString ORDER BY timestamp DESC")
    fun getEntriesForDateFlow(dateString: String): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries ORDER BY timestamp DESC")
    fun getAllEntriesFlow(): Flow<List<FoodEntryEntity>>

    @Query("DELETE FROM food_entries")
    suspend fun deleteAll()
}
