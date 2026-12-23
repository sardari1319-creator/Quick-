package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class UserAccount(
    val id: String,
    val name: String,
    val email: String,
    val labels: List<String> = emptyList()
) {
    val isAdmin: Boolean
        get() = labels.any { it.equals("admin", ignoreCase = true) }
}

@Immutable
data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val active: Boolean
)

@Immutable
data class PhotoItem(
    val id: String,
    val name: String,
    val location: String,
    val price: Double,
    val imageUrl: String,
    val storagePath: String
)

@Immutable
data class PaymentRequest(
    val id: String,
    val uid: String,
    val photoId: String,
    val price: Double,
    val storagePath: String,
    val proofUrl: String,
    val status: String
) {
    val isPending: Boolean get() = status.equals("pending", ignoreCase = true)
    val isApproved: Boolean get() = status.equals("approved", ignoreCase = true)
    val isRejected: Boolean get() = status.equals("rejected", ignoreCase = true)
}

@Immutable
data class UnlockRecord(
    val id: String,
    val uid: String,
    val photoId: String,
    val unlocked: Boolean
)

@Immutable
data class UploadedImagePayload(
    val bytes: ByteArray,
    val fileName: String,
    val mimeType: String
)

class AppwriteException(
    override val message: String,
    val statusCode: Int = 0
) : Exception(message)
