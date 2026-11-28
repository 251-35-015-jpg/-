package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import kotlin.math.max
import kotlin.math.roundToInt

data class ProcessedVideoResult(
    val playableUri: String,
    val thumbnailDataUri: String,
    val durationSec: Long,
    val isLocalDeviceFile: Boolean
)

object VideoMediaUtil {

    private const val MAX_VIDEO_BYTES = 60L * 1024L * 1024L // 60 MB local video cap
    private const val MAX_THUMB_DIM_PX = 540
    private const val MAX_THUMB_CHARS = 180_000

    fun formatBanglaDuration(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val mins = safe / 60L
        val secs = safe % 60L
        val raw = "%d:%02d".format(mins, secs)
        return raw.toBanglaDigits()
    }

    fun formatMillisToBanglaTime(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        return formatBanglaDuration(totalSec)
    }

    fun isValidHttpsVideoUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val parsed = runCatching { URI.create(trimmed) }.getOrNull() ?: return false
        return parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
    }

    suspend fun importPickedVideoAndExtractMeta(
        context: Context,
        sourceUri: Uri
    ): Result<ProcessedVideoResult> = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(sourceUri).orEmpty()
            if (mime.isNotBlank() && !mime.startsWith("video/")) {
                error("অনুগ্রহ করে একটি বৈধ ভিডিও ফাইল (MP4/WebM) নির্বাচন করুন।")
            }

            val videoDir = File(context.filesDir, "bondhumela_videos").apply { mkdirs() }
            val ext = when {
                mime.contains("webm") -> "webm"
                mime.contains("3gpp") -> "3gp"
                else -> "mp4"
            }
            val destFile = File(videoDir, "vid_${System.currentTimeMillis()}.$ext")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_VIDEO_BYTES) {
                            destFile.delete()
                            error("ভিডিও ফাইলের আকার ৬০ মেগাবাইটের বেশি হওয়া যাবে না।")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: error("ভিডিও ফাইলটি পড়া সম্ভব হয়নি।")

            val (durationSec, thumbData) = extractMetadataFromFile(destFile.absolutePath)
            ProcessedVideoResult(
                playableUri = Uri.fromFile(destFile).toString(),
                thumbnailDataUri = thumbData,
                durationSec = durationSec,
                isLocalDeviceFile = true
            )
        }
    }

    private fun extractMetadataFromFile(filePath: String): Pair<Long, String> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val durationSec = ((durationMs + 500L) / 1000L).coerceIn(0L, 3600L)

            val frame = retriever.getFrameAtTime(
                if (durationMs > 1000L) 500_000L else 0L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )
            val thumbData = if (frame != null) {
                compressBitmapToDataUri(frame)
            } else {
                ""
            }
            durationSec to thumbData
        } catch (_: Exception) {
            0L to ""
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun compressBitmapToDataUri(bitmap: Bitmap): String {
        val scale = MAX_THUMB_DIM_PX.toFloat() / max(bitmap.width, bitmap.height).toFloat()
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                true
            ).also { if (it != bitmap) bitmap.recycle() }
        } else {
            bitmap
        }
        var quality = 74
        var encoded: String
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            encoded = "data:image/jpeg;base64,$b64"
            quality -= 12
        } while (encoded.length > MAX_THUMB_CHARS && quality >= 30)
        scaled.recycle()
        return if (encoded.length <= MAX_THUMB_CHARS) encoded else ""
    }
}
