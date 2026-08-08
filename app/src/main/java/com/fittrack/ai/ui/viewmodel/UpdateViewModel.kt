package com.fittrack.ai.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fittrack.ai.BuildConfig
import com.fittrack.ai.data.remote.update.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val isChecking: Boolean = false,
    val releaseInfo: ReleaseInfo? = null,
    val downloadStatus: UpdateDownloadStatus = UpdateDownloadStatus.Idle,
    val autoCheckEnabled: Boolean = true,
    val lastCheckTime: String = "Never",
    val errorMessage: String? = null,
    val showDialog: Boolean = false
)

class UpdateViewModel(application: Application) : AndroidViewModel(application) {
    private val updateManager = UpdateManager(application.applicationContext)
    private val prefs = application.getSharedPreferences("app_update_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        UpdateUiState(
            autoCheckEnabled = prefs.getBoolean(AppUpdateConfig.KEY_AUTO_CHECK_ENABLED, true),
            lastCheckTime = getLastCheckTimeString()
        )
    )
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    init {
        // Automatic update check on app launch if enabled and throttled (> 24 hrs)
        if (_uiState.value.autoCheckEnabled) {
            val lastCheck = prefs.getLong(AppUpdateConfig.KEY_LAST_UPDATE_CHECK_TIMESTAMP, 0L)
            val now = System.currentTimeMillis()
            if (now - lastCheck >= AppUpdateConfig.AUTO_CHECK_INTERVAL_MS) {
                checkForUpdates(isManual = false)
            }
        }
    }

    fun toggleAutoCheck(enabled: Boolean) {
        prefs.edit().putBoolean(AppUpdateConfig.KEY_AUTO_CHECK_ENABLED, enabled).apply()
        _uiState.value = _uiState.value.copy(autoCheckEnabled = enabled)
    }

    fun checkForUpdates(isManual: Boolean = true) {
        _uiState.value = _uiState.value.copy(
            isChecking = true,
            errorMessage = null,
            downloadStatus = UpdateDownloadStatus.Idle
        )

        viewModelScope.launch {
            val result = updateManager.checkLatestRelease()
            val now = System.currentTimeMillis()
            prefs.edit().putLong(AppUpdateConfig.KEY_LAST_UPDATE_CHECK_TIMESTAMP, now).apply()

            _uiState.value = _uiState.value.copy(
                isChecking = false,
                lastCheckTime = getLastCheckTimeString()
            )

            result.onSuccess { info ->
                _uiState.value = _uiState.value.copy(
                    releaseInfo = info,
                    showDialog = info.isUpdateAvailable || isManual
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    errorMessage = err.localizedMessage ?: "Failed to check for updates.",
                    showDialog = isManual
                )
            }
        }
    }

    fun startDownloadAndInstall() {
        val info = _uiState.value.releaseInfo ?: return
        if (!updateManager.canInstallUnknownApps()) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Android requires permission to install apps from unknown sources."
            )
            updateManager.openUnknownAppSourcesSettings()
            return
        }

        viewModelScope.launch {
            val fileName = "AI_FitTrack_v${info.versionName}.apk"
            updateManager.downloadApk(info.apkDownloadUrl, fileName).collect { status ->
                _uiState.value = _uiState.value.copy(downloadStatus = status)
                if (status is UpdateDownloadStatus.Completed) {
                    updateManager.launchPackageInstaller(status.apkUri)
                }
            }
        }
    }

    fun openSettingsForInstallPermission() {
        updateManager.openUnknownAppSourcesSettings()
    }

    fun dismissDialog() {
        _uiState.value = _uiState.value.copy(showDialog = false)
    }

    private fun getLastCheckTimeString(): String {
        val timestamp = prefs.getLong(AppUpdateConfig.KEY_LAST_UPDATE_CHECK_TIMESTAMP, 0L)
        return if (timestamp == 0L) "Never"
        else SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(timestamp))
    }
}
