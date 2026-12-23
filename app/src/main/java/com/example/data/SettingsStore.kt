package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable

@Immutable
data class AppSettings(
    val keepSignedIn: Boolean = true,
    val autoRefreshSeconds: Int = 15, // 0 = Off, 15, 30, 60
    val compactPhotoCards: Boolean = false,
    val showDocumentIds: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val autoDismissBanners: Boolean = true
)

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val interval = prefs.getInt(KEY_AUTO_REFRESH_SECONDS, 15)
        val validInterval = if (interval in ALLOWED_INTERVALS) interval else 15
        return AppSettings(
            keepSignedIn = prefs.getBoolean(KEY_KEEP_SIGNED_IN, true),
            autoRefreshSeconds = validInterval,
            compactPhotoCards = prefs.getBoolean(KEY_COMPACT_CARDS, false),
            showDocumentIds = prefs.getBoolean(KEY_SHOW_IDS, true),
            confirmBeforeDelete = prefs.getBoolean(KEY_CONFIRM_DELETE, true),
            autoDismissBanners = prefs.getBoolean(KEY_AUTO_DISMISS, true)
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_KEEP_SIGNED_IN, settings.keepSignedIn)
            .putInt(KEY_AUTO_REFRESH_SECONDS, settings.autoRefreshSeconds)
            .putBoolean(KEY_COMPACT_CARDS, settings.compactPhotoCards)
            .putBoolean(KEY_SHOW_IDS, settings.showDocumentIds)
            .putBoolean(KEY_CONFIRM_DELETE, settings.confirmBeforeDelete)
            .putBoolean(KEY_AUTO_DISMISS, settings.autoDismissBanners)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "photo_location_settings"
        private const val KEY_KEEP_SIGNED_IN = "keep_signed_in"
        private const val KEY_AUTO_REFRESH_SECONDS = "auto_refresh_seconds"
        private const val KEY_COMPACT_CARDS = "compact_photo_cards"
        private const val KEY_SHOW_IDS = "show_document_ids"
        private const val KEY_CONFIRM_DELETE = "confirm_before_delete"
        private const val KEY_AUTO_DISMISS = "auto_dismiss_banners"
        val ALLOWED_INTERVALS = listOf(0, 15, 30, 60)
    }
}
