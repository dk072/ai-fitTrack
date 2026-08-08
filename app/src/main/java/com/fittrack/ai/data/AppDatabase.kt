package com.fittrack.ai.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.fittrack.ai.data.local.dao.*
import com.fittrack.ai.data.local.entities.*

@Database(
    entities = [
        UserProfileEntity::class,
        FoodEntryEntity::class,
        WeightEntryEntity::class,
        AIConversationEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun foodEntryDao(): FoodEntryDao
    abstract fun weightEntryDao(): WeightEntryDao
    abstract fun aiConversationDao(): AIConversationDao
}
