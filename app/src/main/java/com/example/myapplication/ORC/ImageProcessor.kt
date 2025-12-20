package com.example.myapplication.ORC

// File: ImageProcessor.kt
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ImageProcessor {

    /**
     * 将Uri转换为Base64字符串
     */
    fun uriToBase64(context: Context, uri: Uri, maxSizeKB: Int = 1024): String {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val options = BitmapFactory.Options()
            options.inJustDecodeBounds = true
            BitmapFactory.decodeStream(inputStream, null, options)
            inputStream?.close()

            // 计算采样率
            val sampleSize = calculateSampleSize(options, maxSizeKB)

            val inputStream2 = context.contentResolver.openInputStream(uri)
            val options2 = BitmapFactory.Options()
            options2.inSampleSize = sampleSize

            val bitmap = BitmapFactory.decodeStream(inputStream2, null, options2)
            inputStream2?.close()

            bitmapToBase64(bitmap, maxSizeKB)
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    /**
     * Bitmap转Base64
     */
    private fun bitmapToBase64(bitmap: Bitmap?, maxSizeKB: Int): String {
        if (bitmap == null) return ""

        var quality = 90
        var outputStream: ByteArrayOutputStream

        do {
            outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            quality -= 10
        } while (outputStream.size() > maxSizeKB * 1024 && quality > 30)

        val bytes = outputStream.toByteArray()
        outputStream.close()

        return Base64.encodeToString(bytes, Base64.DEFAULT)
    }

    /**
     * 计算图片采样率
     */
    private fun calculateSampleSize(options: BitmapFactory.Options, maxSizeKB: Int): Int {
        val imageHeight = options.outHeight
        val imageWidth = options.outWidth
        var sampleSize = 1

        val maxPixels = maxSizeKB * 1024 * 8 // 估算

        while ((imageWidth * imageHeight) / (sampleSize * sampleSize) > maxPixels) {
            sampleSize *= 2
        }

        return sampleSize
    }

    /**
     * 保存图片到临时文件（可选）
     */
    fun saveBitmapToTempFile(context: Context, bitmap: Bitmap): File {
        val cacheDir = context.cacheDir
        val tempFile = File.createTempFile("ocr_temp_", ".jpg", cacheDir)

        FileOutputStream(tempFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, fos)
            fos.flush()
        }

        return tempFile
    }
}