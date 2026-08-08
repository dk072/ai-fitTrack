package com.fittrack.ai.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fittrack.ai.FitTrackApplication
import com.fittrack.ai.data.local.entities.WeightEntryEntity
import com.fittrack.ai.data.repository.ProfileRepository
import com.fittrack.ai.data.repository.WeightRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WeightUiState(
    val weightInput: String = "70.0",
    val startWeight: Float = 75.0f,
    val targetWeight: Float = 65.0f,
    val currentWeight: Float = 70.0f,
    val weightHistory: List<WeightEntryEntity> = emptyList()
) {
    val totalWeightChange: Float get() = currentWeight - startWeight
}

class WeightViewModel(application: Application) : AndroidViewModel(application) {
    private val weightRepository = WeightRepository(FitTrackApplication.database.weightEntryDao())
    private val profileRepository = ProfileRepository(FitTrackApplication.database.userProfileDao())

    private val _weightInput = MutableStateFlow("70.0")

    val uiState: StateFlow<WeightUiState> = combine(
        weightRepository.getAllWeightEntriesFlow(),
        profileRepository.getProfileFlow(),
        _weightInput
    ) { weights, profile, input ->
        val start = profile?.weightKg ?: 75.0f
        val target = profile?.targetWeightKg ?: 65.0f
        val current = weights.firstOrNull()?.weightKg ?: start

        WeightUiState(
            weightInput = input,
            startWeight = start,
            targetWeight = target,
            currentWeight = current,
            weightHistory = weights
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WeightUiState()
    )

    fun updateWeightInput(input: String) {
        _weightInput.value = input
    }

    fun logWeight(onSuccess: () -> Unit) {
        val w = _weightInput.value.toFloatOrNull() ?: return
        val dateString = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

        viewModelScope.launch {
            val entry = WeightEntryEntity(
                weightKg = w,
                dateString = dateString
            )
            weightRepository.insertWeight(entry)
            onSuccess()
        }
    }
}
