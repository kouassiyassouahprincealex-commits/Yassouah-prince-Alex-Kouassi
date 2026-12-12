package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageUtils {
  private const val MAX_DIMENSION_PX = 480
  private const val MAX_BASE64_LENGTH = 140_000

  suspend fun encodeUriToBase64(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
      try {
        val resolver = context.applicationContext.contentResolver
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val maxDim = max(boundsOptions.outWidth, boundsOptions.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > MAX_DIMENSION_PX * 2) {
          sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded =
          resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
          } ?: return@withContext null

        val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
        if (scaled != decoded) decoded.recycle()

        var quality = 78
        var encoded = compressToBase64(scaled, quality)
        while (encoded.length > MAX_BASE64_LENGTH && quality > 30) {
          quality -= 12
          encoded = compressToBase64(scaled, quality)
        }
        scaled.recycle()
        if (encoded.length <= MAX_BASE64_LENGTH) encoded else null
      } catch (_: Exception) {
        null
      }
    }

  fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    return try {
      val bytes = Base64.decode(base64, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
      null
    }
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= maxEdge && height <= maxEdge) return bitmap
    val ratio = width.toFloat() / height.toFloat()
    val targetWidth: Int
    val targetHeight: Int
    if (width >= height) {
      targetWidth = maxEdge
      targetHeight = (maxEdge / ratio).toInt().coerceAtLeast(1)
    } else {
      targetHeight = maxEdge
      targetWidth = (maxEdge * ratio).toInt().coerceAtLeast(1)
    }
    return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
  }

  private fun compressToBase64(bitmap: Bitmap, quality: Int): String {
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
  }
}
