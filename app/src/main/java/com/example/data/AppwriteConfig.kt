package com.example.data

object AppwriteConfig {
    const val ENDPOINT = "https://cloud.appwrite.io/v1"
    const val ALLOWED_HOST = "cloud.appwrite.io"
    const val PROJECT_ID = "6b276f07001c5b427e2f"
    const val DATABASE_ID = "6b27e8fe000b7476b67b"
    const val RESPONSE_FORMAT = "1.6.0"

    object Collections {
        const val USERS = "6b27e968003c2a93c103"
        const val PHOTOS = "6b2809a8003c4589a139"
        const val PAYMENTS = "6b282ffb003c06c8ed83"
        const val UNLOCKS = "6b28318a00078cd06ddd"
    }

    object Buckets {
        const val PHOTOS = "6b28037a003b99fac184"
        const val PROOFS = "payment_proofs_bucket"
    }

    object Functions {
        const val ADMIN_CREATE_USER = "6b2866700030f4ab6f24"
        const val ADMIN_SET_USER_STATUS = "adminSetUserStatus"
        const val ADMIN_DELETE_USER = "adminDeleteUser"
        const val ADMIN_APPROVE_PAYMENT = "6b2cbfb90010802c50f3"
        const val ADMIN_REJECT_PAYMENT = "adminRejectPayment"
    }

    const val MAX_PHOTO_BYTES = 12L * 1024L * 1024L
    const val MAX_PROOF_BYTES = 10L * 1024L * 1024L
    const val POLL_INTERVAL_MS = 15_000L
}
