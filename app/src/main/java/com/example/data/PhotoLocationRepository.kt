package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject

class PhotoLocationRepository(
    context: Context,
    private val client: AppwriteClient,
    private val sessionStore: SessionStore,
    private val backendConfigStore: BackendConfigStore
) {
    private val appContext = context.applicationContext

    val imageOkHttpClient: OkHttpClient
        get() = client.okHttpClient

    fun hasSavedSession(): Boolean = client.hasSavedSession()

    fun getCachedAccount(): UserAccount? = sessionStore.getCachedAccount()

    suspend fun login(email: String, password: String): UserAccount {
        client.createEmailSession(email, password)
        val account = resolveAuthenticatedAccount()
        sessionStore.saveAccount(account)
        return account
    }

    suspend fun restoreSession(): UserAccount? {
        if (!client.hasSavedSession()) return null
        return try {
            val account = resolveAuthenticatedAccount()
            sessionStore.saveAccount(account)
            account
        } catch (e: AppwriteException) {
            if (e.statusCode == 401 || e.statusCode == 403) {
                client.clearSession()
                null
            } else {
                throw e
            }
        }
    }

    suspend fun verifyActiveSession(): UserAccount {
        val account = resolveAuthenticatedAccount()
        sessionStore.saveAccount(account)
        return account
    }

    private suspend fun resolveAuthenticatedAccount(): UserAccount {
        val account = client.getAccount()
        if (!account.isAdmin) {
            val profile = client.getUserProfile(account.id)
            if (profile == null || !profile.active) {
                client.clearSession()
                throw AppwriteException("Account is inactive or not registered.", 403)
            }
        }
        return account
    }

    fun getBackendConfig(): BackendConfig = backendConfigStore.get()

    fun saveBackendConfig(config: BackendConfig) {
        backendConfigStore.save(config)
    }

    fun clearBackendApiKey() {
        backendConfigStore.clearApiKey()
    }

    fun resetBackendConfig(): BackendConfig = backendConfigStore.reset()

    suspend fun testBackendConnection(overrideConfig: BackendConfig? = null): Result<String> {
        return client.testConnection(overrideConfig ?: backendConfigStore.get())
    }

    suspend fun logout() {
        client.deleteCurrentSession()
    }

    fun clearLocalSession() {
        client.clearSession()
    }

    suspend fun fetchUsers(): List<UserProfile> = client.listUsers(100)

    suspend fun fetchPhotos(): List<PhotoItem> = client.listPhotos(100)

    suspend fun fetchAllPayments(): List<PaymentRequest> = client.listPayments(uid = null, limit = 100)

    suspend fun fetchMyPayments(uid: String): List<PaymentRequest> = client.listPayments(uid = uid, limit = 100)

    suspend fun fetchUnlockedPhotoIds(uid: String): Set<String> {
        return try {
            client.listUnlocks(uid, 100)
                .filter { it.unlocked }
                .map { it.photoId }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    suspend fun createUser(
        name: String,
        email: String,
        password: String,
        adminUserId: String = ""
    ) {
        if (backendConfigStore.get().hasApiKey) {
            client.createUserWithApiKey(name, email, password, adminUserId)
            return
        }
        val payload = JSONObject()
            .put("name", name.trim())
            .put("email", email.trim())
            .put("password", password)
        try {
            client.executeFunction(AppwriteConfig.Functions.ADMIN_CREATE_USER, payload)
        } catch (e: AppwriteException) {
            if (e.message.contains("unknown action", ignoreCase = true)) {
                throw AppwriteException(
                    "Cloud function returned \"Unknown action\". Update src/main.js in Appwrite or add a scoped API Key in Settings → App & Backend to create active users directly.",
                    e.statusCode
                )
            }
            throw e
        }
    }

    suspend fun setUserStatus(uid: String, active: Boolean) {
        val payload = JSONObject()
            .put("uid", uid)
            .put("active", active)
        try {
            client.executeFunction(AppwriteConfig.Functions.ADMIN_SET_USER_STATUS, payload)
        } catch (e: AppwriteException) {
            if (e.statusCode == 404 || e.message.contains("unknown action", ignoreCase = true)) {
                try {
                    client.updateUserActive(uid, active, useApiKey = false)
                } catch (patchErr: AppwriteException) {
                    if (backendConfigStore.get().hasApiKey && (patchErr.statusCode == 401 || patchErr.statusCode == 403)) {
                        client.updateUserActive(uid, active, useApiKey = true)
                    } else {
                        throw patchErr
                    }
                }
            } else {
                throw e
            }
        }
    }

    suspend fun deleteUser(uid: String) {
        val payload = JSONObject().put("uid", uid)
        client.executeFunction(AppwriteConfig.Functions.ADMIN_DELETE_USER, payload)
    }

    suspend fun uploadPhoto(
        name: String,
        location: String,
        price: Double,
        uri: Uri
    ): PhotoItem {
        val imagePayload = readImageFromUri(uri, AppwriteConfig.MAX_PHOTO_BYTES, "Image must be smaller than 12 MB.")
        val photoId = client.generateUniqueId()
        val uploadedFileId = client.uploadFile(
            bucketId = AppwriteConfig.Buckets.PHOTOS,
            fileId = photoId,
            payload = imagePayload
        )
        val imageUrl = client.getFileViewUrl(AppwriteConfig.Buckets.PHOTOS, uploadedFileId)
        return client.createPhotoDocument(
            photoId = photoId,
            name = name.trim(),
            location = location.trim(),
            price = price,
            imageUrl = imageUrl,
            storagePath = uploadedFileId
        )
    }

    suspend fun deletePhoto(photo: PhotoItem) {
        if (photo.storagePath.isNotBlank()) {
            try {
                client.deleteFile(AppwriteConfig.Buckets.PHOTOS, photo.storagePath)
            } catch (_: Exception) {
                // Match web behavior: continue removing document even if storage object is missing.
            }
        }
        client.deletePhotoDocument(photo.id)
    }

    suspend fun submitPaymentProof(
        uid: String,
        photo: PhotoItem,
        uri: Uri
    ): PaymentRequest {
        val proofPayload = readImageFromUri(uri, AppwriteConfig.MAX_PROOF_BYTES, "Proof image must be smaller than 10 MB.")
        val paymentId = client.generateUniqueId()
        val uploadedFileId = client.uploadFile(
            bucketId = AppwriteConfig.Buckets.PROOFS,
            fileId = paymentId,
            payload = proofPayload
        )
        val proofUrl = client.getFileViewUrl(AppwriteConfig.Buckets.PROOFS, uploadedFileId)
        return client.createPaymentDocument(
            paymentId = paymentId,
            uid = uid,
            photoId = photo.id,
            price = photo.price,
            storagePath = uploadedFileId,
            proofUrl = proofUrl
        )
    }

    suspend fun approvePayment(paymentId: String, adminUserId: String = "") {
        if (backendConfigStore.get().hasApiKey) {
            client.approvePaymentWithApiKey(paymentId, adminUserId)
            return
        }
        val payload = JSONObject().put("paymentId", paymentId)
        try {
            client.executeFunction(AppwriteConfig.Functions.ADMIN_APPROVE_PAYMENT, payload)
        } catch (e: AppwriteException) {
            if (e.message.contains("unknown action", ignoreCase = true)) {
                throw AppwriteException(
                    "Cloud function returned \"Unknown action\". Update src/main.js in Appwrite or add a scoped API Key in Settings → App & Backend to approve payments directly.",
                    e.statusCode
                )
            }
            throw e
        }
    }

    suspend fun rejectPayment(paymentId: String) {
        val payload = JSONObject().put("paymentId", paymentId)
        client.executeFunction(AppwriteConfig.Functions.ADMIN_REJECT_PAYMENT, payload)
    }

    private suspend fun readImageFromUri(
        uri: Uri,
        maxBytes: Long,
        sizeErrorMessage: String
    ): UploadedImagePayload = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        val mimeType = resolver.getType(uri)?.takeIf { it.startsWith("image/") }
            ?: throw AppwriteException("Please select a valid image file.")

        var fileName = "upload.jpg"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { fileName = it }
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        val size = cursor.getLong(sizeIdx)
                        if (size > maxBytes) {
                            throw AppwriteException(sizeErrorMessage)
                        }
                    }
                }
            }

        val stream = resolver.openInputStream(uri)
            ?: throw AppwriteException("Unable to read the selected image.")

        val bytes = stream.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw AppwriteException(sizeErrorMessage)
                }
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        }

        if (bytes.isEmpty()) {
            throw AppwriteException("Selected image file is empty.")
        }

        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
            .ifBlank { "image.jpg" }
        UploadedImagePayload(
            bytes = bytes,
            fileName = safeName,
            mimeType = mimeType
        )
    }
}
