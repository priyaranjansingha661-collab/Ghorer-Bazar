package com.example.data.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageStorageHelper {
  suspend fun savePickedImageToInternalStorage(
    context: Context,
    uri: Uri,
    folderName: String = "product_images",
  ): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.filesDir, folderName)
        if (!dir.exists()) dir.mkdirs()

        val inputBytes =
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("ছবি পড়া সম্ভব হয়নি")

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(inputBytes, 0, inputBytes.size, options)

        val maxDim = 900
        var sampleSize = 1
        while (options.outWidth / sampleSize > maxDim || options.outHeight / sampleSize > maxDim) {
          sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap =
          BitmapFactory.decodeByteArray(inputBytes, 0, inputBytes.size, decodeOptions)
            ?: throw IllegalStateException("ছবি ডিকোড করা যায়নি")

        val file = File(dir, "img_${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { out ->
          bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        bitmap.recycle()
        file.absolutePath
      }
    }

  fun deleteImageFileIfLocal(path: String) {
    if (path.isBlank()) return
    runCatching {
      val file = File(path)
      if (file.exists() &&
        (file.absolutePath.contains("product_images") || file.absolutePath.contains("payment_qr"))
      ) {
        file.delete()
      }
    }
  }
}
