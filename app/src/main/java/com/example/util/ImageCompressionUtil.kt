package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object ImageCompressionUtil {

    private const val MAX_RAW_BYTES = 15 * 1024 * 1024 // 15 MB input cap
    private const val MAX_DIMENSION_PX = 720
    private const val MAX_ENCODED_CHARS = 240_000
    private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"

    private val bitmapCache = object : LruCache<Int, ImageBitmap>(48) {}

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun compressImageToDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty()
                if (mime.isNotBlank() && !mime.startsWith("image/")) {
                    error("অনুগ্রহ করে শুধুমাত্র ছবি (JPG/PNG/WebP) নির্বাচন করুন।")
                }

                val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_RAW_BYTES) {
                            error("ছবির সাইজ ১৫ মেগাবাইটের বেশি হওয়া যাবে না।")
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: error("ছবি পড়া সম্ভব হয়নি।")

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    error("অবৈধ ছবির ফরম্যাট।")
                }

                var sampleSize = 1
                val maxSide = max(bounds.outWidth, bounds.outHeight)
                while (maxSide / sampleSize > MAX_DIMENSION_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                    ?: error("ছবি ডিকোড করা যায়নি।")

                val scale = MAX_DIMENSION_PX.toFloat() / max(decoded.width, decoded.height).toFloat()
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).roundToInt().coerceAtLeast(1),
                        (decoded.height * scale).roundToInt().coerceAtLeast(1),
                        true
                    ).also { if (it != decoded) decoded.recycle() }
                } else {
                    decoded
                }

                var quality = 76
                var encodedString: String
                do {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    encodedString = "$DATA_URI_PREFIX$b64"
                    quality -= 12
                } while (encodedString.length > MAX_ENCODED_CHARS && quality >= 28)

                scaled.recycle()

                if (encodedString.length > MAX_ENCODED_CHARS) {
                    error("ছবিটি কমপ্রেস করার পরেও অনেক বড় রয়েছে। অনুগ্রহ করে অন্য ছবি দিন।")
                }
                encodedString
            }
        }

    fun decodeDataUriToImageBitmap(data: String): ImageBitmap? {
        if (!data.startsWith("data:image")) return null
        val key = data.hashCode()
        bitmapCache.get(key)?.let { return it }
        return try {
            val commaIndex = data.indexOf(',')
            if (commaIndex == -1) return null
            val b64 = data.substring(commaIndex + 1)
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            bmp.asImageBitmap().also { bitmapCache.put(key, it) }
        } catch (_: Exception) {
            null
        }
    }
}
