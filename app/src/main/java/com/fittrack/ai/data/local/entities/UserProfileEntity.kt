package com.fittrack.ai.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String?,
    val age: Int,
    val gender: String,
    val heightCm: Float,
    val weightKg: Float,
    val targetWeightKg: Float,
    val activityLevel: String,
    val goal: String,
    val dietPreference: String,
    val allergies: String?,
    val mealsPerDay: Int,
    val dailyBudget: Float?,
    val country: String,
    val preferredUnits: String
)
