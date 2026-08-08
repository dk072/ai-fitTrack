package com.fittrack.ai.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fittrack.ai.FitTrackApplication
import com.fittrack.ai.data.local.entities.UserProfileEntity
import com.fittrack.ai.data.repository.ProfileRepository
import com.fittrack.ai.domain.calculator.NutritionCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val name: String = "",
    val age: String = "25",
    val gender: String = "Male",
    val heightCm: String = "175",
    val weightKg: String = "70",
    val targetWeightKg: String = "65",
    val activityLevel: String = "Moderately Active",
    val goal: String = "Fat Loss",
    val dietPreference: String = "Non-Vegetarian",
    val allergies: String = "None",
    val mealsPerDay: String = "3",
    val dailyBudget: String = "500",
    val country: String = "India",
    val preferredUnits: String = "Metric (kg, cm)",
    val bmi: Float = 0f,
    val bmr: Int = 0,
    val tdee: Int = 0,
    val targetCalories: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0,
    val isSaved: Boolean = false
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ProfileRepository

    init {
        val dao = FitTrackApplication.database.userProfileDao()
        repository = ProfileRepository(dao)
        loadProfile()
    }

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private fun loadProfile() {
        viewModelScope.launch {
            val profile = repository.getProfile()
            if (profile != null) {
                _uiState.value = ProfileUiState(
                    name = profile.name ?: "",
                    age = profile.age.toString(),
                    gender = profile.gender,
                    heightCm = profile.heightCm.toString(),
                    weightKg = profile.weightKg.toString(),
                    targetWeightKg = profile.targetWeightKg.toString(),
                    activityLevel = profile.activityLevel,
                    goal = profile.goal,
                    dietPreference = profile.dietPreference,
                    allergies = profile.allergies ?: "None",
                    mealsPerDay = profile.mealsPerDay.toString(),
                    dailyBudget = profile.dailyBudget?.toString() ?: "",
                    country = profile.country,
                    preferredUnits = profile.preferredUnits,
                    isSaved = true
                )
                recalculate()
            }
        }
    }

    fun updateName(value: String) { _uiState.value = _uiState.value.copy(name = value) }
    fun updateAge(value: String) { _uiState.value = _uiState.value.copy(age = value); recalculate() }
    fun updateGender(value: String) { _uiState.value = _uiState.value.copy(gender = value); recalculate() }
    fun updateHeight(value: String) { _uiState.value = _uiState.value.copy(heightCm = value); recalculate() }
    fun updateWeight(value: String) { _uiState.value = _uiState.value.copy(weightKg = value); recalculate() }
    fun updateTargetWeight(value: String) { _uiState.value = _uiState.value.copy(targetWeightKg = value) }
    fun updateActivityLevel(value: String) { _uiState.value = _uiState.value.copy(activityLevel = value); recalculate() }
    fun updateGoal(value: String) { _uiState.value = _uiState.value.copy(goal = value); recalculate() }
    fun updateDietPreference(value: String) { _uiState.value = _uiState.value.copy(dietPreference = value) }
    fun updateAllergies(value: String) { _uiState.value = _uiState.value.copy(allergies = value) }

    private fun recalculate() {
        val s = _uiState.value
        val ageInt = s.age.toIntOrNull() ?: 25
        val hFloat = s.heightCm.toFloatOrNull() ?: 175f
        val wFloat = s.weightKg.toFloatOrNull() ?: 70f

        val bmi = NutritionCalculator.calculateBMI(wFloat, hFloat)
        val bmr = NutritionCalculator.calculateBMR(wFloat, hFloat, ageInt, s.gender)
        val tdee = NutritionCalculator.calculateTDEE(bmr, s.activityLevel)
        
        val targetCal = when (s.goal.lowercase()) {
            "weight loss", "fat loss" -> tdee - 500
            "muscle gain" -> tdee + 300
            "body recomposition" -> tdee - 200
            else -> tdee
        }
        val macros = NutritionCalculator.calculateMacros(targetCal)

        _uiState.value = _uiState.value.copy(
            bmi = bmi,
            bmr = bmr,
            tdee = tdee,
            targetCalories = targetCal,
            proteinG = macros.proteinG,
            carbsG = macros.carbsG,
            fatG = macros.fatG
        )
    }

    fun saveProfile(onSuccess: () -> Unit) {
        val s = _uiState.value
        viewModelScope.launch {
            val entity = UserProfileEntity(
                name = s.name,
                age = s.age.toIntOrNull() ?: 25,
                gender = s.gender,
                heightCm = s.heightCm.toFloatOrNull() ?: 175f,
                weightKg = s.weightKg.toFloatOrNull() ?: 70f,
                targetWeightKg = s.targetWeightKg.toFloatOrNull() ?: 65f,
                activityLevel = s.activityLevel,
                goal = s.goal,
                dietPreference = s.dietPreference,
                allergies = s.allergies,
                mealsPerDay = s.mealsPerDay.toIntOrNull() ?: 3,
                dailyBudget = s.dailyBudget.toFloatOrNull(),
                country = s.country,
                preferredUnits = s.preferredUnits
            )
            repository.insertProfile(entity)
            _uiState.value = _uiState.value.copy(isSaved = true)
            onSuccess()
        }
    }
}
