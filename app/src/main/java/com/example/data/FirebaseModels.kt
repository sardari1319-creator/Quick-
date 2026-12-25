package com.example.data

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@Immutable
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val referenceCode: String = "",
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class PaymentConfig(
    @DocumentId val id: String = "",
    val botimNumber: String = "",
    val botimName: String = "",
    val eMoneyNumber: String = "",
    val eMoneyName: String = "",
    val instructions: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class PhotoListing(
    @DocumentId val id: String = "",
    val title: String = "",
    val area: String = "",
    val priceAed: Double = 0.0,
    val published: Boolean = true,
    val createdBy: String = "",
    val photoCount: Int = 1,
    val videoCount: Int = 0,
    val audioCount: Int = 0,
    val hasLocation: Boolean = true,
    val soldToUserId: String = "",
    val soldToUserName: String = "",
    val soldAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class PhotoAsset(
    @DocumentId val id: String = "",
    val photoId: String = "",
    val imageBase64: String = "",
    val locationDetails: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class FolderMediaItem(
    @DocumentId val id: String = "",
    val photoId: String = "",
    val type: String = TYPE_PHOTO,
    val title: String = "",
    val mimeType: String = "",
    val inlineBase64: String = "",
    val chunkCount: Int = 0,
    val externalUrl: String = "",
    val durationSec: Int = 0,
    val sizeBytes: Long = 0L,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val TYPE_PHOTO = "photo"
        const val TYPE_VIDEO = "video"
        const val TYPE_AUDIO = "audio"
    }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class MediaChunk(
    @DocumentId val id: String = "",
    val index: Int = 0,
    val data: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Immutable
data class DraftMediaAttachment(
    val localId: String,
    val type: String, // "photo" | "video" | "audio"
    val title: String,
    val mimeType: String,
    val inlineBase64: String = "",
    val rawBytesFilePath: String = "",
    val externalUrl: String = "",
    val durationSec: Int = 0,
    val sizeBytes: Long = 0L
)

@Keep
@Immutable
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val referenceCode: String = "",
    val photoId: String = "",
    val photoTitle: String = "",
    val amountAed: Double = 0.0,
    val method: String = METHOD_BOTIM,
    val proofBase64: String = "",
    val note: String = "",
    val status: String = STATUS_PENDING,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val METHOD_BOTIM = "botim"
        const val METHOD_EMONEY = "emoney"

        const val STATUS_PENDING = "pending"
        const val STATUS_APPROVED = "approved"
        const val STATUS_REJECTED = "rejected"
    }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class UnlockRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val photoId: String = "",
    val unlocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun PaymentRequest.methodDisplayName(): String = when (method.lowercase()) {
    PaymentRequest.METHOD_EMONEY -> "e& money"
    else -> "Botim"
}
