package com.fittrack.ai.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fittrack.ai.FitTrackApplication
import com.fittrack.ai.data.local.entities.AIConversationEntity
import com.fittrack.ai.data.repository.AICoachRepository
import com.fittrack.ai.data.repository.AIRepository
import com.fittrack.ai.data.repository.FoodRepository
import com.fittrack.ai.data.repository.ProfileRepository
import com.fittrack.ai.data.security.SecureStorageManager
import com.fittrack.ai.domain.calculator.NutritionCalculator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AICoachUiState(
    val messages: List<AIConversationEntity> = emptyList(),
    val isSending: Boolean = false,
    val inputText: String = "",
    val errorMessage: String? = null
)

class AICoachViewModel(application: Application) : AndroidViewModel(application) {
    private val storageManager = SecureStorageManager(application.applicationContext)
    private val aiRepository = AIRepository()
    private val coachRepository = AICoachRepository(FitTrackApplication.database.aiConversationDao())
    private val profileRepository = ProfileRepository(FitTrackApplication.database.userProfileDao())
    private val foodRepository = FoodRepository(FitTrackApplication.database.foodEntryDao())

    private val _inputText = MutableStateFlow("")
    private val _isSending = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AICoachUiState> = combine(
        coachRepository.getAllMessagesFlow(),
        _inputText,
        _isSending,
        _errorMessage
    ) { messages, input, sending, err ->
        AICoachUiState(
            messages = messages,
            inputText = input,
            isSending = sending,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AICoachUiState()
    )

    fun updateInputText(text: String) {
        _inputText.value = text
    }

    fun sendMessage() {
        val userQuery = _inputText.value.trim()
        if (userQuery.isBlank()) return

        val apiKey = storageManager.getApiKey()
        val model = storageManager.getSelectedModel()

        if (apiKey.isBlank()) {
            _errorMessage.value = "OpenRouter API Key not set! Please go to Settings -> AI Configuration to add your key."
            return
        }

        _inputText.value = ""
        _isSending.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            // Save user message to Room DB
            coachRepository.insertMessage(AIConversationEntity(role = "user", message = userQuery))

            // Build system context from profile + today's nutrition
            val profile = profileRepository.getProfile()
            val todayDateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val todayEntries = foodRepository.getEntriesForDateFlow(todayDateString).firstOrNull() ?: emptyList()

            val consumedCal = todayEntries.sumOf { it.calories }
            val consumedP = todayEntries.sumOf { it.proteinG }
            val consumedC = todayEntries.sumOf { it.carbsG }
            val consumedF = todayEntries.sumOf { it.fatG }

            var targetCal = 2100
            var targetP = 140
            if (profile != null) {
                val bmr = NutritionCalculator.calculateBMR(profile.weightKg, profile.heightCm, profile.age, profile.gender)
                val tdee = NutritionCalculator.calculateTDEE(bmr, profile.activityLevel)
                targetCal = when (profile.goal.lowercase()) {
                    "weight loss", "fat loss" -> tdee - 500
                    "muscle gain" -> tdee + 300
                    else -> tdee
                }
                targetP = NutritionCalculator.calculateMacros(targetCal).proteinG
            }

            val remainingCal = (targetCal - consumedCal).coerceAtLeast(0)
            val remainingP = (targetP - consumedP).coerceAtLeast(0)

            val systemContext = """
                You are AI FitTrack Assistant, a top-tier certified fitness & nutrition coach specializing in Indian foods, macro tracking, fat loss, muscle building, and body recomposition.
                
                USER PROFILE & CONTEXT:
                - Name: ${profile?.name ?: "User"}
                - Goal: ${profile?.goal ?: "Fat Loss & Recomposition"}
                - Current Weight: ${profile?.weightKg ?: 70.0} kg | Target: ${profile?.targetWeightKg ?: 65.0} kg
                - Dietary Preference: ${profile?.dietPreference ?: "Non-Vegetarian"}
                - Allergies: ${profile?.allergies ?: "None"}
                - Today's Consumed: $consumedCal kcal (P: ${consumedP}g, C: ${consumedC}g, F: ${consumedF}g)
                - Today's Remaining: $remainingCal kcal (Protein Remaining: ${remainingP}g)

                Provide realistic, encouraging, scientifically accurate advice. Suggest Indian meal ideas (Roti, Dal, Paneer, Chicken, Eggs, Oats, Chana, Dosa, etc.) tailored to their remaining macros. If medical advice is requested, explicitly state that you are an AI fitness assistant and not a medical doctor.
            """.trimIndent()

            val result = aiRepository.askAICoach(apiKey, model, systemContext, userQuery)

            _isSending.value = false
            result.onSuccess { aiReply ->
                coachRepository.insertMessage(AIConversationEntity(role = "assistant", message = aiReply))
            }.onFailure { error ->
                _errorMessage.value = error.localizedMessage
                coachRepository.insertMessage(
                    AIConversationEntity(
                        role = "assistant",
                        message = "⚠️ AI Error: ${error.localizedMessage ?: "Unable to get response from OpenRouter."}"
                    )
                )
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            coachRepository.clearHistory()
        }
    }
}
