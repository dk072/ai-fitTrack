package com.fittrack.ai.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fittrack.ai.FitTrackApplication
import com.fittrack.ai.data.local.entities.FoodEntryEntity
import com.fittrack.ai.data.remote.FoodAnalysisResult
import com.fittrack.ai.data.repository.AIRepository
import com.fittrack.ai.data.repository.FoodRepository
import com.fittrack.ai.data.security.SecureStorageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

data class ScanFoodUiState(
    val selectedImageUri: Uri? = null,
    val selectedBitmap: Bitmap? = null,
    val isAnalyzing: Boolean = false,
    val analysisResult: FoodAnalysisResult? = null,
    val errorMessage: String? = null,
    val mealType: String = "Lunch",
    // Editable values override
    val foodName: String = "",
    val calories: String = "",
    val proteinG: String = "",
    val carbsG: String = "",
    val fatG: String = "",
    val isSaved: Boolean = false
)

class ScanFoodViewModel(application: Application) : AndroidViewModel(application) {
    private val storageManager = SecureStorageManager(application.applicationContext)
    private val aiRepository = AIRepository()
    private val foodRepository = FoodRepository(FitTrackApplication.database.foodEntryDao())

    private val _uiState = MutableStateFlow(ScanFoodUiState())
    val uiState: StateFlow<ScanFoodUiState> = _uiState.asStateFlow()

    fun onImageSelected(uri: Uri) {
        _uiState.value = _uiState.value.copy(selectedImageUri = uri, errorMessage = null)
        try {
            val contentResolver = getApplication<Application>().contentResolver
            val inputStream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            _uiState.value = _uiState.value.copy(selectedBitmap = bitmap)
            analyzeImage(bitmap)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(errorMessage = "Failed to load image: ${e.localizedMessage}")
        }
    }

    fun onBitmapCaptured(bitmap: Bitmap) {
        _uiState.value = _uiState.value.copy(selectedBitmap = bitmap, errorMessage = null)
        analyzeImage(bitmap)
    }

    private fun analyzeImage(bitmap: Bitmap) {
        val apiKey = storageManager.getApiKey()
        val model = storageManager.getSelectedModel()

        if (apiKey.isBlank()) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "OpenRouter API Key not set! Please go to Settings -> AI Configuration to add your key."
            )
            return
        }

        _uiState.value = _uiState.value.copy(isAnalyzing = true, errorMessage = null)

        viewModelScope.launch {
            val compressedBitmap = scaleDown(bitmap, 1024f)
            val base64Jpeg = bitmapToBase64(compressedBitmap)
            val result = aiRepository.analyzeFoodImage(apiKey, model, base64Jpeg)

            result.onSuccess { analysis ->
                val combinedName = analysis.foods.joinToString(" + ") { it.name }
                _uiState.value = _uiState.value.copy(
                    isAnalyzing = false,
                    analysisResult = analysis,
                    foodName = combinedName.ifBlank { "Scanned Meal" },
                    calories = analysis.total.calories.toString(),
                    proteinG = analysis.total.proteinG.toString(),
                    carbsG = analysis.total.carbsG.toString(),
                    fatG = analysis.total.fatG.toString()
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isAnalyzing = false,
                    errorMessage = error.localizedMessage ?: "AI Vision analysis failed."
                )
            }
        }
    }

    fun updateMealType(meal: String) { _uiState.value = _uiState.value.copy(mealType = meal) }
    fun updateFoodName(name: String) { _uiState.value = _uiState.value.copy(foodName = name) }
    fun updateCalories(cal: String) { _uiState.value = _uiState.value.copy(calories = cal) }
    fun updateProtein(p: String) { _uiState.value = _uiState.value.copy(proteinG = p) }
    fun updateCarbs(c: String) { _uiState.value = _uiState.value.copy(carbsG = c) }
    fun updateFat(f: String) { _uiState.value = _uiState.value.copy(fatG = f) }

    fun saveToDiary(onSuccess: () -> Unit) {
        val s = _uiState.value
        val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        viewModelScope.launch {
            val entry = FoodEntryEntity(
                mealType = s.mealType,
                foodName = s.foodName.ifBlank { "Scanned Food" },
                quantityGrams = 250,
                calories = s.calories.toIntOrNull() ?: 300,
                proteinG = s.proteinG.toIntOrNull() ?: 15,
                carbsG = s.carbsG.toIntOrNull() ?: 35,
                fatG = s.fatG.toIntOrNull() ?: 10,
                dateString = dateString
            )
            foodRepository.insertEntry(entry)
            _uiState.value = _uiState.value.copy(isSaved = true)
            onSuccess()
        }
    }

    private fun scaleDown(realImage: Bitmap, maxImageSize: Float): Bitmap {
        val ratio = min(maxImageSize / realImage.width, maxImageSize / realImage.height)
        if (ratio >= 1.0f) return realImage
        val width = (ratio * realImage.width).toInt()
        val height = (ratio * realImage.height).toInt()
        return Bitmap.createScaledBitmap(realImage, width, height, true)
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        val byteArray = outputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }
}
