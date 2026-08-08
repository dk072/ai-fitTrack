package com.fittrack.ai.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fittrack.ai.FitTrackApplication
import com.fittrack.ai.data.local.entities.FoodEntryEntity
import com.fittrack.ai.data.repository.FoodRepository
import com.fittrack.ai.domain.model.IndianFoodItem
import com.fittrack.ai.domain.model.sampleFoods
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AddFoodUiState(
    val searchQuery: String = "",
    val selectedMealType: String = "Lunch",
    val customFoodName: String = "",
    val customCalories: String = "",
    val customProtein: String = "",
    val customCarbs: String = "",
    val customFat: String = "",
    val filteredFoods: List<IndianFoodItem> = sampleFoods
)

class AddFoodViewModel(application: Application) : AndroidViewModel(application) {
    private val foodRepository = FoodRepository(FitTrackApplication.database.foodEntryDao())

    private val _uiState = MutableStateFlow(AddFoodUiState())
    val uiState: StateFlow<AddFoodUiState> = _uiState.asStateFlow()

    fun updateSearchQuery(query: String) {
        val filtered = if (query.isBlank()) sampleFoods
        else sampleFoods.filter { it.name.contains(query, ignoreCase = true) }
        _uiState.value = _uiState.value.copy(searchQuery = query, filteredFoods = filtered)
    }

    fun updateMealType(mealType: String) {
        _uiState.value = _uiState.value.copy(selectedMealType = mealType)
    }

    fun updateCustomName(name: String) { _uiState.value = _uiState.value.copy(customFoodName = name) }
    fun updateCustomCalories(cal: String) { _uiState.value = _uiState.value.copy(customCalories = cal) }
    fun updateCustomProtein(p: String) { _uiState.value = _uiState.value.copy(customProtein = p) }
    fun updateCustomCarbs(c: String) { _uiState.value = _uiState.value.copy(customCarbs = c) }
    fun updateCustomFat(f: String) { _uiState.value = _uiState.value.copy(customFat = f) }

    fun addFoodItem(item: IndianFoodItem, onSuccess: () -> Unit) {
        val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            val entry = FoodEntryEntity(
                mealType = _uiState.value.selectedMealType,
                foodName = item.name,
                quantityGrams = 100,
                calories = item.calories,
                proteinG = item.protein,
                carbsG = item.carbs,
                fatG = item.fat,
                dateString = dateString
            )
            foodRepository.insertEntry(entry)
            onSuccess()
        }
    }

    fun addCustomFood(onSuccess: () -> Unit) {
        val s = _uiState.value
        val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            val entry = FoodEntryEntity(
                mealType = s.selectedMealType,
                foodName = s.customFoodName.ifBlank { "Custom Food" },
                quantityGrams = 100,
                calories = s.customCalories.toIntOrNull() ?: 100,
                proteinG = s.customProtein.toIntOrNull() ?: 5,
                carbsG = s.customCarbs.toIntOrNull() ?: 15,
                fatG = s.customFat.toIntOrNull() ?: 3,
                dateString = dateString
            )
            foodRepository.insertEntry(entry)
            onSuccess()
        }
    }
}
