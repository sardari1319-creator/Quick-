package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stores only the opaque Appwrite fallback session cookie JSON and non-sensitive
 * account display metadata in app-private storage so users stay logged in across
 * app restarts without ever storing passwords.
 */
class SessionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedFallbackCookie: String? = prefs.getString(KEY_FALLBACK_COOKIE, null)

    fun getFallbackCookie(): String? = cachedFallbackCookie

    fun saveFallbackCookie(value: String?) {
        val sanitized = value?.takeIf { it.isNotBlank() && it != "{}" }
        cachedFallbackCookie = sanitized
        prefs.edit().apply {
            if (sanitized != null) {
                putString(KEY_FALLBACK_COOKIE, sanitized)
            } else {
                remove(KEY_FALLBACK_COOKIE)
            }
        }.apply()
    }

    fun saveAccount(account: UserAccount) {
        val json = JSONObject()
            .put("id", account.id)
            .put("name", account.name)
            .put("email", account.email)
            .put("labels", JSONArray(account.labels))
        prefs.edit().putString(KEY_CACHED_ACCOUNT, json.toString()).apply()
    }

    fun getCachedAccount(): UserAccount? {
        val raw = prefs.getString(KEY_CACHED_ACCOUNT, null) ?: return null
        return try {
            val json = JSONObject(raw)
            val id = json.optString("id")
            if (id.isBlank()) return null
            val labelsArr = json.optJSONArray("labels")
            val labels = buildList {
                if (labelsArr != null) {
                    for (i in 0 until labelsArr.length()) {
                        labelsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
            }
            UserAccount(
                id = id,
                name = json.optString("name"),
                email = json.optString("email"),
                labels = labels
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clear() {
        cachedFallbackCookie = null
        prefs.edit()
            .remove(KEY_FALLBACK_COOKIE)
            .remove(KEY_CACHED_ACCOUNT)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "photo_location_session"
        private const val KEY_FALLBACK_COOKIE = "appwrite_fallback_cookies"
        private const val KEY_CACHED_ACCOUNT = "cached_account_profile"
    }
}
