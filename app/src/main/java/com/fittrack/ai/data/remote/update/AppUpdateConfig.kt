package com.fittrack.ai.data.remote.update

object AppUpdateConfig {
    /**
     * Centralized GitHub Configuration.
     * Updated to user's repository: https://github.com/dk072/ai-fitTrack
     */
    const val GITHUB_OWNER = "dk072"
    const val GITHUB_REPO = "ai-fitTrack"

    const val GITHUB_RELEASES_API_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    // Throttling for automatic startup update check (once per 24 hours at most)
    const val AUTO_CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L
    const val KEY_AUTO_CHECK_ENABLED = "auto_check_updates_enabled"
    const val KEY_LAST_UPDATE_CHECK_TIMESTAMP = "last_update_check_timestamp"
}
