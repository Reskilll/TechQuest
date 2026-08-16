package com.example.neuralforge.data.verification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

/**
 * Utility to encode captured image files into optimized Base64 JPEG data
 * for OpenRouter Multimodal Vision API calls.
 */
object ImageEncoder {

    /**
     * Reads the image from [imageUri], downsamples it to [maxDimension] to optimize network bandwidth,
     * compresses to JPEG quality 85, and returns the Base64 string.
     */
    fun toBase64Jpeg(context: Context, imageUri: Uri, maxDimension: Int = 1024): String? {
        return try {
            context.contentResolver.openInputStream(imageUri)?.use { inputStream ->
                val bitmap = BitmapFactory.decodeStream(inputStream) ?: return null
                val width = bitmap.width
                val height = bitmap.height
                val maxSide = maxOf(width, height)
                val scale = if (maxSide > maxDimension) maxDimension.toFloat() / maxSide else 1f

                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        bitmap,
                        (width * scale).toInt(),
                        (height * scale).toInt(),
                        true
                    )
                } else {
                    bitmap
                }

                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                val bytes = out.toByteArray()
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
