package com.example.data

import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class FirebaseRepository(
    private val db: FirebaseFirestore
) {
    private val adminsCol = db.collection("admins")
    private val usersCol = db.collection("users")
    private val settingsCol = db.collection("settings")
    private val photosCol = db.collection("photos")
    private val photoAssetsCol = db.collection("photoAssets")
    private val paymentsCol = db.collection("payments")
    private val unlocksCol = db.collection("unlocks")

    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        if (user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return try {
            adminsCol.document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser, isAdmin: Boolean): Result<UserProfile> {
        val docRef = usersCol.document(user.uid)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val parsed = existing.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                if (parsed != null) return Result.success(parsed)
            }
            val displayName = user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: user.email?.substringBefore("@")?.takeIf { it.isNotEmpty() }
                ?: "Customer"
            val email = user.email?.trim()?.takeIf { it.isNotEmpty() } ?: "user@example.com"
            val refCode = buildReferenceCode(user.uid)
            val data = mapOf(
                "userId" to user.uid,
                "name" to displayName.take(100),
                "email" to email.take(200),
                "referenceCode" to refCode,
                "active" to isAdmin,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(data).await()
            Result.success(
                UserProfile(
                    id = user.uid,
                    userId = user.uid,
                    name = displayName.take(100),
                    email = email.take(200),
                    referenceCode = refCode,
                    active = isAdmin
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFirestoreError(e, OperationType.WRITE, "users/${user.uid}")
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        usersCol.document(uid).snapshots().map { snapshot ->
            snapshot.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
        }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        usersCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { query ->
                query.documents.mapNotNull {
                    it.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                }
            }

    fun observePaymentConfig(): Flow<PaymentConfig> =
        settingsCol.document(PAYMENT_CONFIG_DOC_ID).snapshots().map { snapshot ->
            snapshot.toObject(PaymentConfig::class.java, ServerTimestampBehavior.ESTIMATE)
                ?: PaymentConfig(id = PAYMENT_CONFIG_DOC_ID)
        }

    fun observePublishedPhotos(): Flow<List<PhotoListing>> =
        photosCol
            .whereEqualTo("published", true)
            .snapshots()
            .map { query ->
                query.documents
                    .mapNotNull { it.toObject(PhotoListing::class.java, ServerTimestampBehavior.ESTIMATE) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeMyPurchasedPhotos(uid: String): Flow<List<PhotoListing>> =
        photosCol
            .whereEqualTo("soldToUserId", uid)
            .snapshots()
            .map { query ->
                query.documents
                    .mapNotNull { it.toObject(PhotoListing::class.java, ServerTimestampBehavior.ESTIMATE) }
                    .sortedByDescending { it.soldAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeAllPhotos(): Flow<List<PhotoListing>> =
        photosCol
            .snapshots()
            .map { query ->
                query.documents
                    .mapNotNull { it.toObject(PhotoListing::class.java, ServerTimestampBehavior.ESTIMATE) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeMyPayments(uid: String): Flow<List<PaymentRequest>> =
        paymentsCol
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { query ->
                query.documents
                    .mapNotNull { it.toObject(PaymentRequest::class.java, ServerTimestampBehavior.ESTIMATE) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeAllPayments(): Flow<List<PaymentRequest>> =
        paymentsCol
            .snapshots()
            .map { query ->
                query.documents
                    .mapNotNull { it.toObject(PaymentRequest::class.java, ServerTimestampBehavior.ESTIMATE) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeMyUnlocks(uid: String): Flow<List<UnlockRecord>> =
        unlocksCol
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { query ->
                query.documents
                    .mapNotNull { it.toObject(UnlockRecord::class.java, ServerTimestampBehavior.ESTIMATE) }
            }

    suspend fun getPhotoAsset(photoId: String): Result<PhotoAsset?> = try {
        val snap = photoAssetsCol.document(photoId).get().await()
        Result.success(snap.toObject(PhotoAsset::class.java, ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.GET, "photoAssets/$photoId")
        Result.failure(e)
    }

    suspend fun getFolderMedia(photoId: String): Result<List<FolderMediaItem>> = try {
        val snap = photoAssetsCol.document(photoId).collection("media").get().await()
        val items = snap.documents
            .mapNotNull { it.toObject(FolderMediaItem::class.java, ServerTimestampBehavior.ESTIMATE) }
            .sortedBy { it.sortOrder }
        Result.success(items)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.LIST, "photoAssets/$photoId/media")
        Result.failure(e)
    }

    suspend fun getMediaChunks(photoId: String, mediaId: String): Result<List<MediaChunk>> = try {
        val snap = photoAssetsCol.document(photoId)
            .collection("media").document(mediaId)
            .collection("chunks")
            .get().await()
        val chunks = snap.documents
            .mapNotNull { it.toObject(MediaChunk::class.java, ServerTimestampBehavior.ESTIMATE) }
            .sortedBy { it.index }
        Result.success(chunks)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.LIST, "photoAssets/$photoId/media/$mediaId/chunks")
        Result.failure(e)
    }

    suspend fun setUserActive(targetUid: String, active: Boolean): Result<Unit> = try {
        usersCol.document(targetUid)
            .update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
        Result.failure(e)
    }

    suspend fun deleteUser(targetUid: String): Result<Unit> = try {
        usersCol.document(targetUid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.DELETE, "users/$targetUid")
        Result.failure(e)
    }

    suspend fun savePaymentConfig(
        botimNumber: String,
        botimName: String,
        eMoneyNumber: String,
        eMoneyName: String,
        instructions: String
    ): Result<Unit> = try {
        val payload = mapOf(
            "botimNumber" to botimNumber.trim().take(64),
            "botimName" to botimName.trim().take(100),
            "eMoneyNumber" to eMoneyNumber.trim().take(64),
            "eMoneyName" to eMoneyName.trim().take(100),
            "instructions" to instructions.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        settingsCol.document(PAYMENT_CONFIG_DOC_ID).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.WRITE, "settings/$PAYMENT_CONFIG_DOC_ID")
        Result.failure(e)
    }

    suspend fun createPhotoFolder(
        title: String,
        area: String,
        priceAed: Double,
        locationDetails: String,
        coverImageBase64: String,
        attachments: List<DraftMediaAttachment>,
        adminUid: String,
        onProgress: (String) -> Unit = {}
    ): Result<String> = try {
        val photoRef = photosCol.document()
        val photoId = photoRef.id
        val assetRef = photoAssetsCol.document(photoId)

        val extraPhotos = attachments.count { it.type == FolderMediaItem.TYPE_PHOTO }
        val videos = attachments.count { it.type == FolderMediaItem.TYPE_VIDEO }
        val audios = attachments.count { it.type == FolderMediaItem.TYPE_AUDIO }

        val listing = mapOf(
            "title" to title.trim().take(120),
            "area" to area.trim().take(160),
            "priceAed" to priceAed.coerceIn(0.0, 1_000_000.0),
            "published" to true,
            "createdBy" to adminUid,
            "photoCount" to (1 + extraPhotos).coerceIn(1, 50),
            "videoCount" to videos.coerceIn(0, 20),
            "audioCount" to audios.coerceIn(0, 20),
            "hasLocation" to locationDetails.isNotBlank(),
            "soldToUserId" to "",
            "soldToUserName" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val asset = mapOf(
            "photoId" to photoId,
            "imageBase64" to coverImageBase64,
            "locationDetails" to locationDetails.trim().take(600),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        onProgress("Creating locked folder...")
        db.runBatch { batch ->
            batch.set(photoRef, listing)
            batch.set(assetRef, asset)
        }.await()

        val mediaCol = assetRef.collection("media")
        attachments.forEachIndexed { idx, draft ->
            onProgress("Uploading ${draft.type} (${idx + 1}/${attachments.size})...")
            val mediaRef = mediaCol.document()
            val chunks: List<String> = if (draft.inlineBase64.isEmpty() && draft.rawBytesFilePath.isNotBlank()) {
                MediaCodec.fileToBase64Chunks(draft.rawBytesFilePath).getOrThrow()
            } else {
                emptyList()
            }

            val mediaDoc = mapOf(
                "photoId" to photoId,
                "type" to draft.type,
                "title" to draft.title.trim().take(120),
                "mimeType" to draft.mimeType.take(80),
                "inlineBase64" to draft.inlineBase64,
                "chunkCount" to chunks.size,
                "externalUrl" to draft.externalUrl.trim().take(500),
                "durationSec" to draft.durationSec.coerceIn(0, 36000),
                "sizeBytes" to draft.sizeBytes.coerceIn(0L, 200_000_000L),
                "sortOrder" to idx.coerceIn(0, 500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            mediaRef.set(mediaDoc).await()

            chunks.forEachIndexed { chunkIdx, data ->
                onProgress("Saving ${draft.type} (${chunkIdx + 1}/${chunks.size})...")
                mediaRef.collection("chunks").document("c_$chunkIdx").set(
                    mapOf(
                        "index" to chunkIdx,
                        "data" to data,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        Result.success(photoId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.CREATE, "photos")
        Result.failure(e)
    }

    suspend fun deletePhoto(photoId: String): Result<Unit> = try {
        val mediaCol = photoAssetsCol.document(photoId).collection("media")
        val mediaDocs = runCatching { mediaCol.get().await().documents }.getOrDefault(emptyList())
        mediaDocs.forEach { mDoc ->
            val chunkDocs = runCatching {
                mDoc.reference.collection("chunks").get().await().documents
            }.getOrDefault(emptyList())
            chunkDocs.forEach { cDoc -> runCatching { cDoc.reference.delete().await() } }
            runCatching { mDoc.reference.delete().await() }
        }
        db.runBatch { batch ->
            batch.delete(photoAssetsCol.document(photoId))
            batch.delete(photosCol.document(photoId))
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.DELETE, "photos/$photoId")
        Result.failure(e)
    }

    suspend fun submitPayment(
        user: UserProfile,
        photo: PhotoListing,
        method: String,
        proofBase64: String,
        note: String
    ): Result<String> = try {
        val paymentRef = paymentsCol.document()
        val normalizedMethod = if (method == PaymentRequest.METHOD_EMONEY) {
            PaymentRequest.METHOD_EMONEY
        } else {
            PaymentRequest.METHOD_BOTIM
        }
        val payload = mapOf(
            "userId" to user.userId,
            "userName" to user.name.take(100),
            "referenceCode" to user.referenceCode.take(32),
            "photoId" to photo.id,
            "photoTitle" to photo.title.take(120),
            "amountAed" to photo.priceAed.coerceIn(0.0, 1_000_000.0),
            "method" to normalizedMethod,
            "proofBase64" to proofBase64,
            "note" to note.trim().take(300),
            "status" to PaymentRequest.STATUS_PENDING,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        paymentRef.set(payload).await()
        Result.success(paymentRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.CREATE, "payments")
        Result.failure(e)
    }

    suspend fun approvePaymentAndUnlock(payment: PaymentRequest): Result<Unit> = try {
        val paymentRef = paymentsCol.document(payment.id)
        val photoRef = photosCol.document(payment.photoId)
        val unlockId = "${payment.userId}_${payment.photoId}"
        val unlockRef = unlocksCol.document(unlockId)

        db.runTransaction { tx ->
            val existingUnlock = tx.get(unlockRef)
            val existingPhoto = tx.get(photoRef)

            tx.update(
                paymentRef,
                mapOf(
                    "status" to PaymentRequest.STATUS_APPROVED,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Exclusive buyer privacy: immediately hide from all other users & assign to this buyer!
            if (existingPhoto.exists()) {
                tx.update(
                    photoRef,
                    mapOf(
                        "published" to false,
                        "soldToUserId" to payment.userId,
                        "soldToUserName" to payment.userName.take(100),
                        "soldAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (existingUnlock.exists()) {
                tx.update(
                    unlockRef,
                    mapOf(
                        "unlocked" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                tx.set(
                    unlockRef,
                    mapOf(
                        "userId" to payment.userId,
                        "photoId" to payment.photoId,
                        "unlocked" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.UPDATE, "payments/${payment.id}")
        Result.failure(e)
    }

    suspend fun rejectPayment(paymentId: String): Result<Unit> = try {
        paymentsCol.document(paymentId)
            .update(
                mapOf(
                    "status" to PaymentRequest.STATUS_REJECTED,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logFirestoreError(e, OperationType.UPDATE, "payments/$paymentId")
        Result.failure(e)
    }

    companion object {
        const val ADMIN_EMAIL = "sardari1319@gmail.com"
        const val PAYMENT_CONFIG_DOC_ID = "paymentConfig"

        fun buildReferenceCode(uid: String): String {
            val clean = uid.replace(Regex("[^a-zA-Z0-9]"), "").uppercase(Locale.US)
            return "PL-${clean.take(6).padEnd(6, '0')}"
        }
    }
}
