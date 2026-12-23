package com.example.data

object AppwriteConfig {
    const val ENDPOINT = "https://cloud.appwrite.io/v1"
    const val ALLOWED_HOST = "cloud.appwrite.io"
    const val PROJECT_ID = "6b276f07001c5b427e2f"
    const val DATABASE_ID = "6b27e8fe000b7476b67b"
    const val RESPONSE_FORMAT = "1.6.0"

    object Collections {
        const val USERS = "users"
        const val PHOTOS = "photos"
        const val PAYMENTS = "payments"
        const val UNLOCKS = "unlocks"
    }

    object Buckets {
        const val PHOTOS = "photos_bucket"
        const val PROOFS = "payment_proofs_bucket"
    }

    object Functions {
        const val ADMIN_CREATE_USER = "adminCreateUser"
        const val ADMIN_SET_USER_STATUS = "adminSetUserStatus"
        const val ADMIN_DELETE_USER = "adminDeleteUser"
        const val ADMIN_APPROVE_PAYMENT = "adminApprovePayment"
        const val ADMIN_REJECT_PAYMENT = "adminRejectPayment"
    }

    const val MAX_PHOTO_BYTES = 12L * 1024L * 1024L
    const val MAX_PROOF_BYTES = 10L * 1024L * 1024L
    const val POLL_INTERVAL_MS = 15_000L
}
