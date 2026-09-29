package com.example.service.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max

/**
 * High-performance image compression and thumbnail generation utility.
 * Reduces memory pressure and prevents OutOfMemory errors when capturing/loading receipts.
 */
object ImageCompressionHelper {
  private const val TAG = "ImageCompression"
  private const val MAX_IMAGE_DIMENSION = 1280
  private const val MAX_THUMBNAIL_DIMENSION = 256
  private const val COMPRESSION_QUALITY = 80
  private const val THUMBNAIL_QUALITY = 70

  fun compressImage(
    context: Context,
    sourceUri: Uri,
    outputFile: File,
    maxDimension: Int = MAX_IMAGE_DIMENSION,
    quality: Int = COMPRESSION_QUALITY
  ): Boolean {
    return try {
      val options = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
      }

      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        BitmapFactory.decodeStream(input, null, options)
      } ?: return false

      val origWidth = options.outWidth
      val origHeight = options.outHeight
      if (origWidth <= 0 || origHeight <= 0) return false

      // Calculate sample size
      var inSampleSize = 1
      val maxOrig = max(origWidth, origHeight)
      while (maxOrig / (inSampleSize * 2) >= maxDimension) {
        inSampleSize *= 2
      }

      val decodeOptions = BitmapFactory.Options().apply {
        this.inSampleSize = inSampleSize
        inPreferredConfig = Bitmap.Config.RGB_565 // 16-bit color halves memory usage
      }

      val decodedBitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
        BitmapFactory.decodeStream(input, null, decodeOptions)
      } ?: return false

      // Correct orientation if needed
      val rotatedBitmap = fixOrientation(context, sourceUri, decodedBitmap)

      // Scale down if still larger than maxDimension
      val finalBitmap = if (rotatedBitmap.width > maxDimension || rotatedBitmap.height > maxDimension) {
        val scale = maxDimension.toFloat() / max(rotatedBitmap.width, rotatedBitmap.height)
        val targetWidth = (rotatedBitmap.width * scale).toInt()
        val targetHeight = (rotatedBitmap.height * scale).toInt()
        val scaled = Bitmap.createScaledBitmap(rotatedBitmap, targetWidth, targetHeight, true)
        if (scaled != rotatedBitmap) rotatedBitmap.recycle()
        scaled
      } else {
        rotatedBitmap
      }

      // Write to destination file
      outputFile.parentFile?.mkdirs()
      FileOutputStream(outputFile).use { out ->
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
      }
      finalBitmap.recycle()
      true
    } catch (e: Exception) {
      Log.e(TAG, "Failed to compress image: ${e.message}", e)
      false
    }
  }

  suspend fun compressAndSaveImage(
    context: Context,
    sourceUri: Uri,
    outputFile: File,
    maxDimension: Int = MAX_IMAGE_DIMENSION,
    quality: Int = COMPRESSION_QUALITY
  ): Boolean = withContext(Dispatchers.IO) {
    compressImage(context, sourceUri, outputFile, maxDimension, quality)
  }

  suspend fun generateThumbnail(
    sourceFile: File,
    thumbnailFile: File
  ): Boolean = withContext(Dispatchers.IO) {
    if (!sourceFile.exists()) return@withContext false
    try {
      val options = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
      }
      BitmapFactory.decodeFile(sourceFile.absolutePath, options)

      val maxOrig = max(options.outWidth, options.outHeight)
      var inSampleSize = 1
      while (maxOrig / (inSampleSize * 2) >= MAX_THUMBNAIL_DIMENSION) {
        inSampleSize *= 2
      }

      val decodeOptions = BitmapFactory.Options().apply {
        this.inSampleSize = inSampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
      }

      val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions) ?: return@withContext false
      val scale = MAX_THUMBNAIL_DIMENSION.toFloat() / max(bitmap.width, bitmap.height)
      val targetWidth = (bitmap.width * scale).toInt().coerceAtLeast(1)
      val targetHeight = (bitmap.height * scale).toInt().coerceAtLeast(1)

      val thumb = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
      if (thumb != bitmap) bitmap.recycle()

      thumbnailFile.parentFile?.mkdirs()
      FileOutputStream(thumbnailFile).use { out ->
        thumb.compress(Bitmap.CompressFormat.JPEG, THUMBNAIL_QUALITY, out)
      }
      thumb.recycle()
      true
    } catch (e: Exception) {
      Log.e(TAG, "Failed to generate thumbnail: ${e.message}", e)
      false
    }
  }

  private fun fixOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
    var orientation = ExifInterface.ORIENTATION_NORMAL
    try {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        val exif = ExifInterface(stream)
        orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
      }
    } catch (e: Exception) {
      Log.w(TAG, "Could not determine EXIF orientation: ${e.message}")
    }

    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      else -> return bitmap
    }

    return try {
      val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
      if (rotated != bitmap) bitmap.recycle()
      rotated
    } catch (e: Exception) {
      bitmap
    }
  }
}
