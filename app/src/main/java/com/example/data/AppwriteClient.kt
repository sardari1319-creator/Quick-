package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

class AppwriteClient(
    private val sessionStore: SessionStore,
    private val backendConfigStore: BackendConfigStore
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val secureRandom = SecureRandom()

    private fun isAppwriteHost(host: String, configuredHost: String): Boolean {
        if (host.equals(configuredHost, ignoreCase = true)) return true
        val isCloudConfigured = configuredHost.equals(AppwriteConfig.ALLOWED_HOST, ignoreCase = true) ||
            configuredHost.endsWith(".${AppwriteConfig.ALLOWED_HOST}", ignoreCase = true)
        return isCloudConfigured && host.endsWith(".${AppwriteConfig.ALLOWED_HOST}", ignoreCase = true)
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val original = chain.request()
            val config = backendConfigStore.get()
            val isAppwrite = original.url.scheme == "https" && isAppwriteHost(original.url.host, config.host)

            if (!isAppwrite) {
                return@addInterceptor chain.proceed(original)
            }

            val isCreateSession = original.method.equals("POST", ignoreCase = true) &&
                original.url.encodedPath.endsWith("/account/sessions/email")
            val hasApiKeyHeader = !original.header("X-Appwrite-Key").isNullOrBlank()

            val builder = original.newBuilder()
                .header("X-Appwrite-Response-Format", AppwriteConfig.RESPONSE_FORMAT)

            if (original.header("X-Appwrite-Project").isNullOrBlank()) {
                builder.header("X-Appwrite-Project", config.projectId)
            }

            if (!isCreateSession && !hasApiKeyHeader) {
                val fallbackJson = sessionStore.getFallbackCookie()
                if (!fallbackJson.isNullOrBlank()) {
                    builder.header("X-Fallback-Cookies", fallbackJson)
                    buildCookieHeader(fallbackJson)?.let { cookieHeader ->
                        builder.header("Cookie", cookieHeader)
                    }
                }
            }

            val response = chain.proceed(builder.build())
            if (!hasApiKeyHeader) {
                captureSessionCookies(response.header("X-Fallback-Cookies"), response.headers("Set-Cookie"))
            }
            response
        }
        .build()

    private fun buildCookieHeader(fallbackJson: String): String? {
        return try {
            val obj = JSONObject(fallbackJson)
            val keys = obj.keys()
            val pairs = mutableListOf<String>()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optString(key)
                if (key.isNotBlank() && value.isNotBlank()) {
                    pairs.add("$key=$value")
                }
            }
            pairs.takeIf { it.isNotEmpty() }?.joinToString("; ")
        } catch (_: Exception) {
            null
        }
    }

    private fun captureSessionCookies(fallbackHeader: String?, setCookieHeaders: List<String>) {
        val existing = try {
            sessionStore.getFallbackCookie()?.let { JSONObject(it) } ?: JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }

        var changed = false

        if (!fallbackHeader.isNullOrBlank() && fallbackHeader != "{}") {
            try {
                val incoming = JSONObject(fallbackHeader)
                val keys = incoming.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = incoming.optString(key)
                    if (key.isNotBlank()) {
                        if (value.isBlank() || value.equals("deleted", ignoreCase = true)) {
                            existing.remove(key)
                        } else {
                            existing.put(key, value)
                        }
                        changed = true
                    }
                }
            } catch (_: Exception) {
                // Ignore malformed fallback header and continue reading Set-Cookie.
            }
        }

        for (raw in setCookieHeaders) {
            val pair = raw.substringBefore(";").trim()
            val eq = pair.indexOf('=')
            if (eq <= 0) continue
            val name = pair.substring(0, eq).trim()
            val value = pair.substring(eq + 1).trim()
            if (name.startsWith("a_session_")) {
                if (value.isBlank() || value.equals("deleted", ignoreCase = true)) {
                    existing.remove(name)
                } else {
                    existing.put(name, value)
                }
                changed = true
            }
        }

        if (changed) {
            sessionStore.saveFallbackCookie(existing.toString())
        }
    }

    fun hasSavedSession(): Boolean = !sessionStore.getFallbackCookie().isNullOrBlank()

    fun clearSession() {
        sessionStore.clear()
    }

    fun generateUniqueId(): String {
        val nowMs = System.currentTimeMillis()
        val seconds = nowMs / 1000L
        val micros = (nowMs % 1000L) * 1000L + secureRandom.nextInt(1000)
        val timePart = java.lang.String.format("%08x%05x", seconds and 0xFFFFFFFFL, micros and 0xFFFFFL)
        val randBytes = ByteArray(4)
        secureRandom.nextBytes(randBytes)
        val randPart = randBytes.joinToString("") { "%02x".format(it) }.take(7)
        return "$timePart$randPart"
    }

    fun getFileViewUrl(bucketId: String, fileId: String): String {
        val config = backendConfigStore.get()
        val encodedBucket = URLEncoder.encode(bucketId, "UTF-8")
        val encodedFile = URLEncoder.encode(fileId, "UTF-8")
        val encodedProject = URLEncoder.encode(config.projectId, "UTF-8")
        return "${config.endpoint}/storage/buckets/$encodedBucket/files/$encodedFile/view?project=$encodedProject"
    }

    suspend fun createEmailSession(email: String, password: String) {
        val config = backendConfigStore.get()
        // Clear any stale saved session so Appwrite never blocks login with "session is active".
        sessionStore.clear()
        val payload = JSONObject()
            .put("email", email.trim())
            .put("password", password)
        val sessionJson = executeJson(
            method = "POST",
            path = "/account/sessions/email",
            body = payload
        )
        // Extra safety: if server returned a secret in JSON without Set-Cookie/X-Fallback-Cookies, store it.
        if (!hasSavedSession()) {
            val secret = sessionJson.optString("secret")
            if (secret.isNotBlank()) {
                val cookieName = "a_session_${config.projectId}"
                val obj = JSONObject().put(cookieName, secret)
                sessionStore.saveFallbackCookie(obj.toString())
            }
        }
    }

    suspend fun deleteCurrentSession() {
        try {
            executeJson(method = "DELETE", path = "/account/sessions/current", body = null)
        } finally {
            sessionStore.clear()
        }
    }

    suspend fun getAccount(): UserAccount {
        val json = executeJson(method = "GET", path = "/account", body = null)
        val labelsArray = json.optJSONArray("labels")
        val labels = buildList {
            if (labelsArray != null) {
                for (i in 0 until labelsArray.length()) {
                    labelsArray.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }
        return UserAccount(
            id = json.optString("\$id"),
            name = json.optString("name"),
            email = json.optString("email"),
            labels = labels
        )
    }

    suspend fun getUserProfile(uid: String): UserProfile? {
        return try {
            val encodedId = URLEncoder.encode(uid, "UTF-8")
            val json = executeJson(
                method = "GET",
                path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.USERS}/documents/$encodedId",
                body = null
            )
            parseUserProfile(json)
        } catch (e: AppwriteException) {
            if (e.statusCode == 404) null else throw e
        }
    }

    suspend fun listUsers(limit: Int = 100): List<UserProfile> {
        val queries = listOf(buildLimitQuery(limit))
        val json = executeJson(
            method = "GET",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.USERS}/documents",
            queries = queries
        )
        return parseDocuments(json, ::parseUserProfile)
    }

    suspend fun updateUserActive(uid: String, active: Boolean, useApiKey: Boolean = false) {
        val encodedId = URLEncoder.encode(uid, "UTF-8")
        val body = JSONObject().put("data", JSONObject().put("active", active))
        executeJson(
            method = "PATCH",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.USERS}/documents/$encodedId",
            body = body,
            useApiKey = useApiKey
        )
    }

    suspend fun createUserWithApiKey(
        name: String,
        email: String,
        password: String,
        adminUserId: String
    ): UserProfile {
        val trimmedName = name.trim()
        val normalizedEmail = email.trim().lowercase()
        val createUserBody = JSONObject()
            .put("userId", "unique()")
            .put("email", normalizedEmail)
            .put("password", password)
            .put("name", trimmedName)

        val createdUser = executeJson(
            method = "POST",
            path = "/users",
            body = createUserBody,
            useApiKey = true
        )
        val createdId = createdUser.optString("\$id")
        if (createdId.isBlank()) {
            throw AppwriteException("User created but server returned no User ID.")
        }

        val permissions = JSONArray()
            .put("read(\"user:$createdId\")")
        if (adminUserId.isNotBlank()) {
            permissions
                .put("read(\"user:$adminUserId\")")
                .put("update(\"user:$adminUserId\")")
                .put("delete(\"user:$adminUserId\")")
        }

        val docBody = JSONObject()
            .put("documentId", createdId)
            .put(
                "data",
                JSONObject()
                    .put("name", trimmedName)
                    .put("email", normalizedEmail)
                    .put("active", true)
            )
            .put("permissions", permissions)

        return try {
            val doc = executeJson(
                method = "POST",
                path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.USERS}/documents",
                body = docBody,
                useApiKey = true
            )
            parseUserProfile(doc)
        } catch (e: Exception) {
            try {
                executeJson(
                    method = "DELETE",
                    path = "/users/${URLEncoder.encode(createdId, "UTF-8")}",
                    useApiKey = true
                )
            } catch (_: Exception) {
                // Best-effort rollback only.
            }
            throw e
        }
    }

    suspend fun approvePaymentWithApiKey(paymentId: String, adminUserId: String) {
        val encodedPaymentId = URLEncoder.encode(paymentId, "UTF-8")
        val paymentDoc = executeJson(
            method = "GET",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.PAYMENTS}/documents/$encodedPaymentId",
            useApiKey = true
        )
        val uid = paymentDoc.optString("uid")
        val photoId = paymentDoc.optString("photoId")
        if (uid.isBlank() || photoId.isBlank()) {
            throw AppwriteException("Payment document is missing uid or photoId.")
        }

        executeJson(
            method = "PATCH",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.PAYMENTS}/documents/$encodedPaymentId",
            body = JSONObject().put("data", JSONObject().put("status", "approved")),
            useApiKey = true
        )

        val existing = executeJson(
            method = "GET",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.UNLOCKS}/documents",
            queries = listOf(
                buildEqualQuery("uid", uid),
                buildEqualQuery("photoId", photoId),
                buildLimitQuery(1)
            ),
            useApiKey = true
        )
        val docs = existing.optJSONArray("documents")
        if (docs != null && docs.length() > 0) {
            val unlockId = docs.getJSONObject(0).optString("\$id")
            executeJson(
                method = "PATCH",
                path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.UNLOCKS}/documents/${URLEncoder.encode(unlockId, "UTF-8")}",
                body = JSONObject().put("data", JSONObject().put("unlocked", true)),
                useApiKey = true
            )
        } else {
            val permissions = JSONArray().put("read(\"user:$uid\")")
            if (adminUserId.isNotBlank()) {
                permissions
                    .put("read(\"user:$adminUserId\")")
                    .put("update(\"user:$adminUserId\")")
                    .put("delete(\"user:$adminUserId\")")
            }
            executeJson(
                method = "POST",
                path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.UNLOCKS}/documents",
                body = JSONObject()
                    .put("documentId", "unique()")
                    .put(
                        "data",
                        JSONObject()
                            .put("uid", uid)
                            .put("photoId", photoId)
                            .put("unlocked", true)
                    )
                    .put("permissions", permissions),
                useApiKey = true
            )
        }
    }

    suspend fun listPhotos(limit: Int = 100): List<PhotoItem> {
        val queries = listOf(buildLimitQuery(limit))
        val json = executeJson(
            method = "GET",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.PHOTOS}/documents",
            queries = queries
        )
        return parseDocuments(json, ::parsePhoto)
    }

    suspend fun createPhotoDocument(
        photoId: String,
        name: String,
        location: String,
        price: Double,
        imageUrl: String,
        storagePath: String
    ): PhotoItem {
        val data = JSONObject()
            .put("name", name)
            .put("location", location)
            .put("price", price)
            .put("imageURL", imageUrl)
            .put("storagePath", storagePath)
        val body = JSONObject()
            .put("documentId", photoId)
            .put("data", data)
        val json = executeJson(
            method = "POST",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.PHOTOS}/documents",
            body = body
        )
        return parsePhoto(json)
    }

    suspend fun deletePhotoDocument(photoId: String) {
        val encodedId = URLEncoder.encode(photoId, "UTF-8")
        executeJson(
            method = "DELETE",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.PHOTOS}/documents/$encodedId"
        )
    }

    suspend fun listPayments(uid: String? = null, limit: Int = 100): List<PaymentRequest> {
        val queries = buildList {
            if (!uid.isNullOrBlank()) add(buildEqualQuery("uid", uid))
            add(buildLimitQuery(limit))
        }
        val json = executeJson(
            method = "GET",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.PAYMENTS}/documents",
            queries = queries
        )
        return parseDocuments(json, ::parsePayment)
    }

    suspend fun createPaymentDocument(
        paymentId: String,
        uid: String,
        photoId: String,
        price: Double,
        storagePath: String,
        proofUrl: String
    ): PaymentRequest {
        val data = JSONObject()
            .put("uid", uid)
            .put("photoId", photoId)
            .put("price", price)
            .put("storagePath", storagePath)
            .put("proofURL", proofUrl)
            .put("status", "pending")
        val body = JSONObject()
            .put("documentId", paymentId)
            .put("data", data)
        val json = executeJson(
            method = "POST",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.PAYMENTS}/documents",
            body = body
        )
        return parsePayment(json)
    }

    suspend fun listUnlocks(uid: String, limit: Int = 100): List<UnlockRecord> {
        val queries = listOf(buildEqualQuery("uid", uid), buildLimitQuery(limit))
        val json = executeJson(
            method = "GET",
            path = "/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.UNLOCKS}/documents",
            queries = queries
        )
        return parseDocuments(json) { doc ->
            UnlockRecord(
                id = doc.optString("\$id"),
                uid = doc.optString("uid"),
                photoId = doc.optString("photoId"),
                unlocked = doc.optBoolean("unlocked", false)
            )
        }
    }

    suspend fun uploadFile(
        bucketId: String,
        fileId: String,
        payload: UploadedImagePayload
    ): String = withContext(Dispatchers.IO) {
        val encodedBucket = URLEncoder.encode(bucketId, "UTF-8")
        val mediaType = payload.mimeType.toMediaType()
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("fileId", fileId)
            .addFormDataPart(
                "file",
                payload.fileName,
                payload.bytes.toRequestBody(mediaType)
            )
            .build()

        val config = backendConfigStore.get()
        val request = Request.Builder()
            .url("${config.endpoint}/storage/buckets/$encodedBucket/files")
            .post(multipart)
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw AppwriteException(
                    message = extractErrorMessage(raw, "File upload failed (${response.code})."),
                    statusCode = response.code
                )
            }
            val json = if (raw.isNotBlank()) JSONObject(raw) else JSONObject()
            json.optString("\$id").ifBlank { fileId }
        }
    }

    suspend fun deleteFile(bucketId: String, fileId: String) {
        val encodedBucket = URLEncoder.encode(bucketId, "UTF-8")
        val encodedFile = URLEncoder.encode(fileId, "UTF-8")
        executeJson(
            method = "DELETE",
            path = "/storage/buckets/$encodedBucket/files/$encodedFile"
        )
    }

    suspend fun executeFunction(functionId: String, payload: JSONObject): JSONObject {
        val encodedFn = URLEncoder.encode(functionId, "UTF-8")
        val body = JSONObject()
            .put("body", payload.toString())
            .put("async", false)
            .put("path", "/")
            .put("method", "POST")
            .put("headers", JSONObject().put("content-type", "application/json"))

        val execJson = try {
            executeJson(
                method = "POST",
                path = "/functions/$encodedFn/executions",
                body = body
            )
        } catch (e: AppwriteException) {
            throw AppwriteException(
                message = "${e.message} (fn: $functionId)",
                statusCode = e.statusCode
            )
        }
        val execStatus = execJson.optString("status", "")
        val statusCode = execJson.optInt("responseStatusCode", 200)
        val responseBodyRaw = execJson.optString("responseBody", "")
        val parsedBody = try {
            if (responseBodyRaw.isNotBlank()) JSONObject(responseBodyRaw) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }
        if (execStatus.equals("failed", ignoreCase = true) || statusCode >= 400 || parsedBody.has("error")) {
            val errorMsg = parsedBody.optString("error")
                .ifBlank { parsedBody.optString("message") }
                .ifBlank { execJson.optString("errors") }
                .ifBlank { "Function execution failed ($statusCode)." }
            throw AppwriteException(errorMsg, if (statusCode >= 400) statusCode else 500)
        }
        return parsedBody
    }

    suspend fun testConnection(config: BackendConfig): Result<String> = withContext(Dispatchers.IO) {
        val validated = BackendConfig.validate(config.endpoint, config.projectId, config.apiKey)
            .getOrElse { return@withContext Result.failure(it) }

        val photosUrl = "${validated.endpoint}/databases/${AppwriteConfig.DATABASE_ID}/collections/${AppwriteConfig.Collections.PHOTOS}/documents"
            .toHttpUrlOrNull()
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid Appwrite endpoint URL."))
        val healthClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        try {
            val request = Request.Builder()
                .url(photosUrl.newBuilder().addQueryParameter("queries[]", buildLimitQuery(1)).build())
                .header("X-Appwrite-Project", validated.projectId)
                .header("X-Appwrite-Response-Format", AppwriteConfig.RESPONSE_FORMAT)
                .get()
                .build()

            val baseOk = healthClient.newCall(request).execute().use { response ->
                response.isSuccessful || response.code in listOf(401, 403, 404)
            }
            if (!baseOk) {
                return@withContext Result.failure(
                    AppwriteException("Server responded unexpectedly. Check your Endpoint and Project ID.")
                )
            }

            if (validated.hasApiKey) {
                val usersUrl = "${validated.endpoint}/users"
                    .toHttpUrlOrNull()
                    ?: return@withContext Result.failure(IllegalArgumentException("Invalid Appwrite endpoint URL."))
                val keyRequest = Request.Builder()
                    .url(usersUrl.newBuilder().addQueryParameter("queries[]", buildLimitQuery(1)).build())
                    .header("X-Appwrite-Project", validated.projectId)
                    .header("X-Appwrite-Response-Format", AppwriteConfig.RESPONSE_FORMAT)
                    .header("X-Appwrite-Key", validated.apiKey)
                    .get()
                    .build()

                healthClient.newCall(keyRequest).execute().use { keyResponse ->
                    val raw = keyResponse.body?.string().orEmpty()
                    if (keyResponse.isSuccessful) {
                        return@withContext Result.success(
                            "Connected to ${validated.host} and API key verified."
                        )
                    } else {
                        val msg = extractErrorMessage(raw, "API key rejected (${keyResponse.code}).")
                        return@withContext Result.failure(
                            AppwriteException("Server reachable, but API key check failed: $msg", keyResponse.code)
                        )
                    }
                }
            }

            Result.success("Connected to ${validated.host} (Project: ${validated.projectId}).")
        } catch (e: Exception) {
            Result.failure(AppwriteException(e.message ?: "Cannot reach ${validated.host}."))
        }
    }

    private suspend fun executeJson(
        method: String,
        path: String,
        body: JSONObject? = null,
        queries: List<String> = emptyList(),
        useApiKey: Boolean = false
    ): JSONObject = withContext(Dispatchers.IO) {
        val config = backendConfigStore.get()
        val baseUrl = "${config.endpoint}$path".toHttpUrlOrNull()
            ?: throw AppwriteException("Invalid Appwrite endpoint URL.")

        val urlBuilder = baseUrl.newBuilder()
        queries.forEach { query ->
            urlBuilder.addQueryParameter("queries[]", query)
        }

        val requestBuilder = Request.Builder().url(urlBuilder.build())
        if (useApiKey && config.hasApiKey && isAppwriteHost(baseUrl.host, config.host) && baseUrl.scheme == "https") {
            requestBuilder.header("X-Appwrite-Key", config.apiKey)
        }
        when (method.uppercase()) {
            "GET" -> requestBuilder.get()
            "DELETE" -> requestBuilder.delete()
            "POST" -> requestBuilder.post((body?.toString() ?: "{}").toRequestBody(jsonMediaType))
            "PATCH" -> requestBuilder.patch((body?.toString() ?: "{}").toRequestBody(jsonMediaType))
            else -> throw AppwriteException("Unsupported HTTP method: $method")
        }

        okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw AppwriteException(
                    message = extractErrorMessage(raw, "Request failed (${response.code})."),
                    statusCode = response.code
                )
            }
            if (raw.isBlank()) JSONObject() else JSONObject(raw)
        }
    }

    private fun extractErrorMessage(raw: String, fallback: String): String {
        return try {
            if (raw.isBlank()) return fallback
            val obj = JSONObject(raw)
            obj.optString("message").ifBlank {
                obj.optString("error").ifBlank { fallback }
            }
        } catch (_: Exception) {
            fallback
        }
    }

    private fun buildLimitQuery(limit: Int): String {
        return JSONObject()
            .put("method", "limit")
            .put("values", JSONArray().put(limit))
            .toString()
    }

    private fun buildEqualQuery(attribute: String, value: String): String {
        return JSONObject()
            .put("method", "equal")
            .put("attribute", attribute)
            .put("values", JSONArray().put(value))
            .toString()
    }

    private fun <T> parseDocuments(json: JSONObject, mapper: (JSONObject) -> T): List<T> {
        val docs = json.optJSONArray("documents") ?: return emptyList()
        return buildList {
            for (i in 0 until docs.length()) {
                val doc = docs.optJSONObject(i) ?: continue
                add(mapper(doc))
            }
        }
    }

    private fun parseUserProfile(doc: JSONObject): UserProfile {
        return UserProfile(
            id = doc.optString("\$id"),
            name = doc.optString("name"),
            email = doc.optString("email"),
            active = if (doc.has("active") && !doc.isNull("active")) doc.optBoolean("active", true) else true
        )
    }

    private fun parsePhoto(doc: JSONObject): PhotoItem {
        return PhotoItem(
            id = doc.optString("\$id"),
            name = doc.optString("name").ifBlank { "Photo" },
            location = doc.optString("location"),
            price = doc.optDouble("price", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0,
            imageUrl = doc.optString("imageURL").takeIf(::isSafeHttpsUrl).orEmpty(),
            storagePath = doc.optString("storagePath")
        )
    }

    private fun parsePayment(doc: JSONObject): PaymentRequest {
        return PaymentRequest(
            id = doc.optString("\$id"),
            uid = doc.optString("uid"),
            photoId = doc.optString("photoId"),
            price = doc.optDouble("price", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0,
            storagePath = doc.optString("storagePath"),
            proofUrl = doc.optString("proofURL").takeIf(::isSafeHttpsUrl).orEmpty(),
            status = doc.optString("status").ifBlank { "pending" }
        )
    }

    companion object {
        fun isSafeHttpsUrl(raw: String?): Boolean {
            if (raw.isNullOrBlank()) return false
            val parsed = raw.toHttpUrlOrNull() ?: return false
            return parsed.scheme.equals("https", ignoreCase = true) && parsed.host.isNotBlank()
        }
    }
}
