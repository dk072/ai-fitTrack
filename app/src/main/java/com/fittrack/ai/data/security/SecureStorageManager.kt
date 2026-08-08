package com.fittrack.ai.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureStorageManager(context: Context) {
    private val sharedPreferences: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "secure_fittrack_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Throwable) {
        // Fallback to standard SharedPreferences if Keystore or EncryptedSharedPreferences fails on device
        context.getSharedPreferences("fallback_fittrack_prefs", Context.MODE_PRIVATE)
    }

    companion object {
        private const val KEY_OPENROUTER_API_KEY = "openrouter_api_key"
        private const val KEY_SELECTED_MODEL = "selected_model"
        const val DEFAULT_API_KEY = ""
        const val DEFAULT_MODEL = "openai/gpt-4o-mini"
    }

    fun saveApiKey(apiKey: String) {
        sharedPreferences.edit().putString(KEY_OPENROUTER_API_KEY, apiKey.trim()).apply()
    }

    fun getApiKey(): String {
        val key = sharedPreferences.getString(KEY_OPENROUTER_API_KEY, null)
        return if (key.isNullOrBlank()) DEFAULT_API_KEY else key
    }

    fun clearApiKey() {
        sharedPreferences.edit().remove(KEY_OPENROUTER_API_KEY).apply()
    }

    fun saveSelectedModel(model: String) {
        sharedPreferences.edit().putString(KEY_SELECTED_MODEL, model.trim()).apply()
    }

    fun getSelectedModel(): String {
        return sharedPreferences.getString(KEY_SELECTED_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL
    }
}
