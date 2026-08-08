package com.fittrack.ai.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fittrack.ai.FitTrackApplication
import com.fittrack.ai.data.repository.AIRepository
import com.fittrack.ai.data.security.SecureStorageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val apiKey: String = "",
    val selectedModel: String = SecureStorageManager.DEFAULT_MODEL,
    val isTestingConnection: Boolean = false,
    val connectionResult: String? = null,
    val isError: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val storageManager = SecureStorageManager(application.applicationContext)
    private val aiRepository = AIRepository()

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            apiKey = storageManager.getApiKey(),
            selectedModel = storageManager.getSelectedModel()
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun updateApiKey(key: String) {
        _uiState.value = _uiState.value.copy(apiKey = key, connectionResult = null)
    }

    fun updateSelectedModel(model: String) {
        _uiState.value = _uiState.value.copy(selectedModel = model, connectionResult = null)
        storageManager.saveSelectedModel(model)
    }

    fun saveApiKey() {
        storageManager.saveApiKey(_uiState.value.apiKey)
    }

    fun deleteApiKey() {
        storageManager.clearApiKey()
        _uiState.value = _uiState.value.copy(apiKey = "", connectionResult = null)
    }

    fun testConnection() {
        val key = _uiState.value.apiKey
        val model = _uiState.value.selectedModel

        if (key.isBlank()) {
            _uiState.value = _uiState.value.copy(
                connectionResult = "✗ API Key is missing. Please enter your OpenRouter key.",
                isError = true
            )
            return
        }

        saveApiKey()
        _uiState.value = _uiState.value.copy(isTestingConnection = true, connectionResult = null)

        viewModelScope.launch {
            val result = aiRepository.testConnection(key, model)
            result.onSuccess { msg ->
                _uiState.value = _uiState.value.copy(
                    isTestingConnection = false,
                    connectionResult = msg,
                    isError = false
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isTestingConnection = false,
                    connectionResult = "✗ Connection Failed: ${err.message}",
                    isError = true
                )
            }
        }
    }

    fun clearAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            val db = FitTrackApplication.database
            db.foodEntryDao().deleteAll()
            db.weightEntryDao().deleteAll()
            db.aiConversationDao().deleteAll()
            onComplete()
        }
    }
}
