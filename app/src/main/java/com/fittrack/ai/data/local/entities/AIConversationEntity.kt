package com.fittrack.ai.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ai_conversations")
data class AIConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // user or assistant
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)
