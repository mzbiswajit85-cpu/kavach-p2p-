
package com.example.model

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MediaPreferences(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences(
            "kavach_media_preferences",
            Context.MODE_PRIVATE
        )

    private val _autoDownloadEnabled = MutableStateFlow(
        preferences.getBoolean(KEY_AUTO_DOWNLOAD, false)
    )

    val autoDownloadEnabled: StateFlow<Boolean> =
        _autoDownloadEnabled.asStateFlow()

    fun setAutoDownloadEnabled(enabled: Boolean) {
        preferences.edit()
            .putBoolean(KEY_AUTO_DOWNLOAD, enabled)
            .apply()

        _autoDownloadEnabled.value = enabled
    }

    fun isAutoDownloadEnabled(): Boolean {
        return _autoDownloadEnabled.value
    }

    companion object {
        private const val KEY_AUTO_DOWNLOAD =
            "auto_download_enabled"
    }
}
