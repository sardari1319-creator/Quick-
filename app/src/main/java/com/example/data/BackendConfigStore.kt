package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.Immutable
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Immutable
data class BackendConfig(
    val endpoint: String = AppwriteConfig.ENDPOINT,
    val projectId: String = AppwriteConfig.PROJECT_ID,
    val apiKey: String = ""
) {
    val host: String
        get() = endpoint.toHttpUrlOrNull()?.host.orEmpty().ifBlank { AppwriteConfig.ALLOWED_HOST }

    val hasApiKey: Boolean
        get() = apiKey.isNotBlank()

    val hasCustomEndpointOrProject: Boolean
        get() = !endpoint.equals(AppwriteConfig.ENDPOINT, ignoreCase = true) ||
            projectId != AppwriteConfig.PROJECT_ID

    val isCustom: Boolean
        get() = hasCustomEndpointOrProject || hasApiKey

    val maskedApiKey: String
        get() = when {
            apiKey.isBlank() -> "Not set"
            apiKey.length <= 8 -> "••••••••"
            else -> "${apiKey.take(4)}••••••••${apiKey.takeLast(4)}"
        }

    companion object {
        fun normalizeEndpoint(raw: String): String = raw.trim().trimEnd('/')

        fun validate(rawEndpoint: String, rawProjectId: String, rawApiKey: String): Result<BackendConfig> {
            val endpoint = normalizeEndpoint(rawEndpoint)
            val projectId = rawProjectId.trim()
            val apiKey = rawApiKey.trim()

            if (endpoint.isEmpty()) {
                return Result.failure(IllegalArgumentException("Appwrite endpoint URL is required."))
            }
            val parsed = endpoint.toHttpUrlOrNull()
                ?: return Result.failure(IllegalArgumentException("Enter a valid Appwrite endpoint URL (e.g. https://cloud.appwrite.io/v1)."))
            if (!parsed.scheme.equals("https", ignoreCase = true)) {
                return Result.failure(IllegalArgumentException("Endpoint URL must use HTTPS for secure connections."))
            }
            if (parsed.host.isBlank()) {
                return Result.failure(IllegalArgumentException("Endpoint URL must include a valid hostname."))
            }
            if (parsed.query != null || parsed.fragment != null) {
                return Result.failure(IllegalArgumentException("Endpoint URL cannot contain query parameters or fragments."))
            }
            if (projectId.isEmpty()) {
                return Result.failure(IllegalArgumentException("Project ID is required."))
            }
            if (projectId.any { it.isWhitespace() || it.isISOControl() }) {
                return Result.failure(IllegalArgumentException("Project ID cannot contain spaces or control characters."))
            }
            if (apiKey.any { it.isWhitespace() || it.isISOControl() }) {
                return Result.failure(IllegalArgumentException("API key cannot contain spaces or newlines."))
            }

            return Result.success(
                BackendConfig(
                    endpoint = endpoint,
                    projectId = projectId,
                    apiKey = apiKey
                )
            )
        }
    }
}

/**
 * Persists runtime Appwrite connection settings in app-private storage.
 * Any optional server API key is encrypted at rest using an Android Keystore
 * AES-256-GCM key and is never stored in plaintext.
 */
class BackendConfigStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedConfig: BackendConfig = loadFromPrefs()

    fun get(): BackendConfig = cachedConfig

    fun save(config: BackendConfig) {
        val normalized = BackendConfig.validate(config.endpoint, config.projectId, config.apiKey).getOrThrow()
        val encryptedKey = if (normalized.apiKey.isNotEmpty()) {
            encryptSecret(normalized.apiKey)
        } else {
            null
        }
        prefs.edit().apply {
            putString(KEY_ENDPOINT, normalized.endpoint)
            putString(KEY_PROJECT_ID, normalized.projectId)
            if (encryptedKey != null) {
                putString(KEY_API_KEY_ENCRYPTED, encryptedKey)
            } else {
                remove(KEY_API_KEY_ENCRYPTED)
            }
        }.apply()
        cachedConfig = normalized
    }

    fun clearApiKey() {
        prefs.edit().remove(KEY_API_KEY_ENCRYPTED).apply()
        cachedConfig = cachedConfig.copy(apiKey = "")
    }

    fun reset(): BackendConfig {
        val defaults = BackendConfig()
        prefs.edit()
            .remove(KEY_ENDPOINT)
            .remove(KEY_PROJECT_ID)
            .remove(KEY_API_KEY_ENCRYPTED)
            .apply()
        cachedConfig = defaults
        return defaults
    }

    private fun loadFromPrefs(): BackendConfig {
        val storedEndpoint = prefs.getString(KEY_ENDPOINT, null)
            ?.takeIf { it.isNotBlank() }
            ?: AppwriteConfig.ENDPOINT
        val storedProjectId = prefs.getString(KEY_PROJECT_ID, null)
            ?.takeIf { it.isNotBlank() }
            ?: AppwriteConfig.PROJECT_ID
        val encryptedKey = prefs.getString(KEY_API_KEY_ENCRYPTED, null)
        val decryptedKey = if (!encryptedKey.isNullOrBlank()) {
            decryptSecretOrNull(encryptedKey).orEmpty()
        } else {
            ""
        }
        return BackendConfig.validate(storedEndpoint, storedProjectId, decryptedKey)
            .getOrElse { BackendConfig() }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptSecret(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + ciphertext.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptSecretOrNull(encoded: String): String? {
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 2) return null
            val ivSize = combined[0].toInt() and 0xFF
            if (ivSize <= 0 || combined.size <= 1 + ivSize) return null
            val iv = combined.copyOfRange(1, 1 + ivSize)
            val ciphertext = combined.copyOfRange(1 + ivSize, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "photo_location_backend_config"
        private const val KEY_ENDPOINT = "appwrite_endpoint"
        private const val KEY_PROJECT_ID = "appwrite_project_id"
        private const val KEY_API_KEY_ENCRYPTED = "appwrite_api_key_enc"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "photo_location_backend_api_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}
