package com.fittrack.ai.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fittrack.ai.FitTrackApplication
import com.fittrack.ai.data.local.entities.FoodEntryEntity
import com.fittrack.ai.data.local.entities.UserProfileEntity
import com.fittrack.ai.data.repository.FoodRepository
import com.fittrack.ai.data.repository.ProfileRepository
import com.fittrack.ai.domain.calculator.NutritionCalculator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HomeUiState(
    val userName: String = "Fitness Enthusiast",
    val todayDateString: String = "",
    val targetCalories: Int = 2100,
    val consumedCalories: Int = 0,
    val targetProtein: Int = 140,
    val consumedProtein: Int = 0,
    val targetCarbs: Int = 210,
    val consumedCarbs: Int = 0,
    val targetFat: Int = 65,
    val consumedFat: Int = 0,
    val breakfastEntries: List<FoodEntryEntity> = emptyList(),
    val lunchEntries: List<FoodEntryEntity> = emptyList(),
    val dinnerEntries: List<FoodEntryEntity> = emptyList(),
    val snackEntries: List<FoodEntryEntity> = emptyList()
) {
    val remainingCalories: Int get() = (targetCalories - consumedCalories).coerceAtLeast(0)
    val remainingProtein: Int get() = (targetProtein - consumedProtein).coerceAtLeast(0)
    val remainingCarbs: Int get() = (targetCarbs - consumedCarbs).coerceAtLeast(0)
    val remainingFat: Int get() = (targetFat - consumedFat).coerceAtLeast(0)
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val profileRepository: ProfileRepository
    private val foodRepository: FoodRepository

    init {
        val db = FitTrackApplication.database
        profileRepository = ProfileRepository(db.userProfileDao())
        foodRepository = FoodRepository(db.foodEntryDao())
    }

    private val todayDateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    val uiState: StateFlow<HomeUiState> = combine(
        profileRepository.getProfileFlow(),
        foodRepository.getEntriesForDateFlow(todayDateString)
    ) { profile, foodEntries ->
        calculateHomeUiState(profile, foodEntries)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(todayDateString = todayDateString)
    )

    private fun calculateHomeUiState(
        profile: UserProfileEntity?,
        entries: List<FoodEntryEntity>
    ): HomeUiState {
        var targetCal = 2100
        var targetProt = 140
        var targetCarb = 210
        var targetF = 65
        var name = "Fitness Enthusiast"

        if (profile != null) {
            name = profile.name?.ifBlank { "Fitness Enthusiast" } ?: "Fitness Enthusiast"
            val bmr = NutritionCalculator.calculateBMR(profile.weightKg, profile.heightCm, profile.age, profile.gender)
            val tdee = NutritionCalculator.calculateTDEE(bmr, profile.activityLevel)
            targetCal = when (profile.goal.lowercase()) {
                "weight loss", "fat loss" -> tdee - 500
                "muscle gain" -> tdee + 300
                "body recomposition" -> tdee - 200
                else -> tdee
            }
            val macros = NutritionCalculator.calculateMacros(targetCal)
            targetProt = macros.proteinG
            targetCarb = macros.carbsG
            targetF = macros.fatG
        }

        val totalCal = entries.sumOf { it.calories }
        val totalProt = entries.sumOf { it.proteinG }
        val totalCarbs = entries.sumOf { it.carbsG }
        val totalFat = entries.sumOf { it.fatG }

        return HomeUiState(
            userName = name,
            todayDateString = todayDateString,
            targetCalories = targetCal,
            consumedCalories = totalCal,
            targetProtein = targetProt,
            consumedProtein = totalProt,
            targetCarbs = targetCarb,
            consumedCarbs = totalCarbs,
            targetFat = targetF,
            consumedFat = totalFat,
            breakfastEntries = entries.filter { it.mealType.equals("Breakfast", ignoreCase = true) },
            lunchEntries = entries.filter { it.mealType.equals("Lunch", ignoreCase = true) },
            dinnerEntries = entries.filter { it.mealType.equals("Dinner", ignoreCase = true) },
            snackEntries = entries.filter { it.mealType.lowercase().startsWith("snack") }
        )
    }

    fun deleteFoodEntry(entry: FoodEntryEntity) {
        viewModelScope.launch {
            foodRepository.deleteEntry(entry)
        }
    }
}
