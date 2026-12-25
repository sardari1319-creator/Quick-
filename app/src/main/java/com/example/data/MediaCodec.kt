package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

/**
 * Handles free-tier Firestore media storage (video & audio chunking + local temp caching)
 * and compact AAC voice note recording without requiring paid Firebase Storage.
 */
object MediaCodec {
    // 480 KB raw bytes -> ~640 KB Base64 string (safely below 750 KB rule cap & 1 MiB doc cap).
    const val CHUNK_RAW_BYTES = 480_000
    const val MAX_CHUNKS = 20 // ~9.6 MB max raw size per video/audio file inside free Firestore.
    const val MAX_MEDIA_BYTES = CHUNK_RAW_BYTES.toLong() * MAX_CHUNKS
    const val INLINE_MAX_BYTES = 480_000L

    suspend fun copyUriToDraft(
        context: Context,
        uri: Uri,
        type: String,
        fallbackTitle: String
    ): Result<DraftMediaAttachment> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)
                ?: if (type == FolderMediaItem.TYPE_VIDEO) "video/mp4" else "audio/mp4"
            val displayName = queryDisplayName(context, uri) ?: fallbackTitle
            val ext = extensionForMime(mimeType, type)
            val cacheDir = File(context.cacheDir, "draft_media").apply { mkdirs() }
            val tempFile = File(cacheDir, "${UUID.randomUUID()}.$ext")

            var totalBytes = 0L
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_MEDIA_BYTES) {
                            tempFile.delete()
                            return@withContext Result.failure(
                                IllegalStateException(
                                    "File is too large for free storage (max ${formatFileSize(MAX_MEDIA_BYTES)}). Pick a shorter clip or paste a link."
                                )
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext Result.failure(
                IllegalStateException("Could not open selected file.")
            )

            if (totalBytes == 0L) {
                tempFile.delete()
                return@withContext Result.failure(IllegalStateException("Selected file is empty."))
            }

            val durationSec = readDurationSeconds(tempFile.absolutePath)
            val inlineBase64 = if (totalBytes <= INLINE_MAX_BYTES) {
                Base64.encodeToString(tempFile.readBytes(), Base64.NO_WRAP)
            } else {
                ""
            }

            Result.success(
                DraftMediaAttachment(
                    localId = UUID.randomUUID().toString(),
                    type = type,
                    title = displayName.substringBeforeLast(".").take(100).ifBlank { fallbackTitle },
                    mimeType = mimeType,
                    inlineBase64 = inlineBase64,
                    rawBytesFilePath = if (inlineBase64.isEmpty()) tempFile.absolutePath else "",
                    durationSec = durationSec,
                    sizeBytes = totalBytes
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fileToBase64Chunks(filePath: String): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val file = File(filePath)
            if (!file.exists()) {
                return@withContext Result.failure(IllegalStateException("Media file not found."))
            }
            val chunks = mutableListOf<String>()
            FileInputStream(file).use { input ->
                val buffer = ByteArray(CHUNK_RAW_BYTES)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    val slice = if (read == buffer.size) buffer else buffer.copyOf(read)
                    chunks += Base64.encodeToString(slice, Base64.NO_WRAP)
                    if (chunks.size > MAX_CHUNKS) {
                        return@withContext Result.failure(
                            IllegalStateException("Media exceeds maximum free chunk count.")
                        )
                    }
                }
            }
            Result.success(chunks)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun materializeMediaToCacheFile(
        context: Context,
        media: FolderMediaItem,
        chunks: List<MediaChunk>
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val cacheDir = File(context.cacheDir, "folder_media").apply { mkdirs() }
            val ext = extensionForMime(media.mimeType, media.type)
            val target = File(cacheDir, "${media.photoId}_${media.id}.$ext")
            if (target.exists() && target.length() > 0L) {
                return@withContext Result.success(target)
            }

            FileOutputStream(target).use { out ->
                if (media.inlineBase64.isNotBlank()) {
                    out.write(Base64.decode(media.inlineBase64, Base64.DEFAULT))
                } else {
                    chunks.sortedBy { it.index }.forEach { chunk ->
                        out.write(Base64.decode(chunk.data, Base64.DEFAULT))
                    }
                }
            }
            Result.success(target)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun readDurationSeconds(path: String): Int {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            (ms / 1000L).toInt().coerceIn(0, 36000)
        } catch (_: Exception) {
            0
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return String.format(Locale.US, "%d:%02d", m, s)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun extensionForMime(mime: String, type: String): String {
        val lower = mime.lowercase(Locale.US)
        return when {
            lower.contains("mp4") -> "mp4"
            lower.contains("webm") -> "webm"
            lower.contains("3gpp") -> "3gp"
            lower.contains("mpeg") || lower.contains("mp3") -> "mp3"
            lower.contains("ogg") -> "ogg"
            lower.contains("wav") -> "wav"
            lower.contains("aac") -> "aac"
            type == FolderMediaItem.TYPE_VIDEO -> "mp4"
            type == FolderMediaItem.TYPE_AUDIO -> "m4a"
            else -> "jpg"
        }
    }
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun start(): Result<Unit> {
        return try {
            stopAndDiscard()
            val dir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(48_000)
                setAudioSamplingRate(22_050)
                setAudioChannels(1)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = r
            outputFile = file
            startTimeMs = System.currentTimeMillis()
            Result.success(Unit)
        } catch (e: Exception) {
            stopAndDiscard()
            Result.failure(e)
        }
    }

    fun stopAndBuildDraft(title: String = "Voice Note"): Result<DraftMediaAttachment> {
        val file = outputFile
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
        return try {
            recorder?.apply {
                stop()
                release()
            }
            recorder = null
            outputFile = null

            if (file == null || !file.exists() || file.length() == 0L) {
                return Result.failure(IllegalStateException("Recording was too short. Please try again."))
            }
            val size = file.length()
            if (size > MediaCodec.MAX_MEDIA_BYTES) {
                file.delete()
                return Result.failure(IllegalStateException("Voice note is too long. Please record a shorter clip."))
            }
            val inlineBase64 = if (size <= MediaCodec.INLINE_MAX_BYTES) {
                val out = ByteArrayOutputStream()
                file.inputStream().use { it.copyTo(out) }
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            } else {
                ""
            }
            Result.success(
                DraftMediaAttachment(
                    localId = UUID.randomUUID().toString(),
                    type = FolderMediaItem.TYPE_AUDIO,
                    title = title,
                    mimeType = "audio/mp4",
                    inlineBase64 = inlineBase64,
                    rawBytesFilePath = if (inlineBase64.isEmpty()) file.absolutePath else "",
                    durationSec = MediaCodec.readDurationSeconds(file.absolutePath).takeIf { it > 0 } ?: elapsedSec,
                    sizeBytes = size
                )
            )
        } catch (e: Exception) {
            stopAndDiscard()
            Result.failure(e)
        }
    }

    fun stopAndDiscard() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}
