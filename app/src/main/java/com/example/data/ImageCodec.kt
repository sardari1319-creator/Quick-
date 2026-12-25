package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compresses picked gallery images safely to fit under Firestore's 1 MiB document
 * limit (and our 800,000 char security rule cap) without requiring any storage permissions.
 */
object ImageCodec {
    private const val MAX_DIMENSION_PX = 960
    private const val MAX_BASE64_CHARS = 650_000
    private val bitmapCache = LruCache<Int, ImageBitmap>(24)

    suspend fun encodeUriToBase64(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                } ?: return@withContext Result.failure(
                    IllegalStateException("Could not open selected image.")
                )

                val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext Result.failure(
                    IllegalStateException("Could not decode selected image.")
                )

                val scaled = scaleDownIfNeeded(rawBitmap, MAX_DIMENSION_PX)
                if (scaled !== rawBitmap) {
                    rawBitmap.recycle()
                }

                var current = scaled
                var encoded = ""
                var attempt = 0
                while (attempt < 3) {
                    var quality = 82
                    while (quality >= 38) {
                        val out = ByteArrayOutputStream()
                        current.compress(Bitmap.CompressFormat.JPEG, quality, out)
                        val candidate = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                        if (candidate.length <= MAX_BASE64_CHARS) {
                            encoded = candidate
                            break
                        }
                        quality -= 12
                    }
                    if (encoded.isNotEmpty()) break

                    // Still too large: shrink dimensions further and retry.
                    val nextMax = (max(current.width, current.height) * 0.72f).roundToInt().coerceAtLeast(360)
                    val smaller = scaleDownIfNeeded(current, nextMax)
                    if (smaller !== current) {
                        current.recycle()
                        current = smaller
                    }
                    attempt++
                }

                if (!current.isRecycled) {
                    current.recycle()
                }

                if (encoded.isEmpty() || encoded.length > MAX_BASE64_CHARS) {
                    return@withContext Result.failure(
                        IllegalStateException("Selected image is too large. Please pick a smaller image.")
                    )
                }

                Result.success(encoded)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        val key = base64.hashCode()
        bitmapCache.get(key)?.let { return it }
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            bitmap.asImageBitmap().also { bitmapCache.put(key, it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        if (largest > maxDim) {
            var half = largest / 2
            while (half / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val matrix = Matrix().apply { postScale(ratio, ratio) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
