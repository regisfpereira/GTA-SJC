package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageUtils {
    private const val MAX_DIMENSION = 640
    private const val INITIAL_JPEG_QUALITY = 60
    private const val MAX_DATA_URL_BYTES = 700_000
    private const val DATA_URL_PREFIX = "data:image/jpeg;base64,"

    suspend fun compressUriToDataUrl(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > MAX_DIMENSION * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@withContext null

            var working = scaleToMax(decoded, MAX_DIMENSION)
            if (working != decoded) decoded.recycle()

            var quality = INITIAL_JPEG_QUALITY
            var dataUrl: String? = null

            while (quality >= 20) {
                val out = ByteArrayOutputStream()
                working.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val encoded = DATA_URL_PREFIX + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= MAX_DATA_URL_BYTES) {
                    dataUrl = encoded
                    break
                }
                if (quality > 30) {
                    quality -= 10
                } else {
                    val smaller = scaleToMax(working, (max(working.width, working.height) * 0.75f).toInt().coerceAtLeast(240))
                    if (smaller != working) {
                        working.recycle()
                        working = smaller
                    } else {
                        quality -= 10
                    }
                }
            }
            working.recycle()
            dataUrl?.takeIf { it.length <= MAX_DATA_URL_BYTES }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleToMax(bitmap: Bitmap, maxDim: Int): Bitmap {
        val currentMax = max(bitmap.width, bitmap.height)
        if (currentMax <= maxDim || currentMax <= 0) return bitmap
        val scale = maxDim.toFloat() / currentMax.toFloat()
        val matrix = Matrix().apply { postScale(scale, scale) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun decodeDataUrlToImageBitmap(raw: String?): ImageBitmap? {
        if (raw.isNullOrBlank()) return null
        return try {
            val base64Part = raw.substringAfter("base64,", raw)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
