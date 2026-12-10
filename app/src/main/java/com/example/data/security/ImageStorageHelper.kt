package com.example.data.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageStorageHelper {
  /**
   * Encodes a picked gallery photo as a compact JPEG Base64 data URI
   * so product thumbnails and store QR codes sync seamlessly across devices via Firestore.
   */
  suspend fun encodePickedImageAsDataUri(
    context: Context,
    uri: Uri,
    maxDimension: Int = 480,
    maxBytes: Int = 180_000,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val inputBytes =
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("ছবি পড়া সম্ভব হয়নি")

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(inputBytes, 0, inputBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
          throw IllegalStateException("ছবির ফরম্যাট সমর্থিত নয়")
        }

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDimension * 2 ||
          bounds.outHeight / sampleSize > maxDimension * 2
        ) {
          sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded =
          BitmapFactory.decodeByteArray(inputBytes, 0, inputBytes.size, decodeOpts)
            ?: throw IllegalStateException("ছবি ডিকোড করা যায়নি")

        val largest = max(decoded.width, decoded.height)
        val scaled =
          if (largest > maxDimension) {
            val scale = maxDimension.toFloat() / largest.toFloat()
            val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
              if (it !== decoded) decoded.recycle()
            }
          } else {
            decoded
          }

        val baos = ByteArrayOutputStream()
        var quality = 78
        var jpegBytes: ByteArray
        try {
          do {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            jpegBytes = baos.toByteArray()
            quality -= 12
          } while (jpegBytes.size > maxBytes && quality >= 30)
        } finally {
          scaled.recycle()
        }

        if (jpegBytes.size > 250_000) {
          throw IllegalStateException("ছবির আকার অনেক বড়, অনুগ্রহ করে ছোট ছবি বেছে নিন")
        }

        "data:image/jpeg;base64," + Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
      }
    }
}
