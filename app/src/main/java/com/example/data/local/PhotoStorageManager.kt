package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import android.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "PhotoStorageManager"
private const val PHOTOS_DIR = "account_photos"
private const val CAMERA_CACHE_DIR = "camera_captures"
private const val MAX_DIMENSION_PX = 1920
private const val JPEG_QUALITY = 88

class PhotoStorageManager(private val context: Context) {

    private val appContext = context.applicationContext

    private fun photosDir(): File =
        File(appContext.filesDir, PHOTOS_DIR).apply { if (!exists()) mkdirs() }

    private fun cameraCacheDir(): File =
        File(appContext.cacheDir, CAMERA_CACHE_DIR).apply { if (!exists()) mkdirs() }

    fun createCameraCaptureFileAndUri(): Pair<File, Uri> {
        val file = File(cameraCacheDir(), "capture_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    suspend fun importPhotoFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                return@withContext null
            }

            val sampleSize = calculateSampleSize(
                boundsOptions.outWidth,
                boundsOptions.outHeight,
                MAX_DIMENSION_PX
            )
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val rotationDegrees = readExifRotation(uri)
            val orientedBitmap = rotateIfNeeded(decoded, rotationDegrees)
            val finalBitmap = downscaleIfNeeded(orientedBitmap, MAX_DIMENSION_PX)
            if (finalBitmap !== orientedBitmap && orientedBitmap !== decoded) {
                orientedBitmap.recycle()
            }
            if (finalBitmap !== decoded) {
                decoded.recycle()
            }

            val targetFile = File(photosDir(), "doc_${UUID.randomUUID()}.jpg")
            FileOutputStream(targetFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            finalBitmap.recycle()
            targetFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to import photo from uri: $uri", e)
            null
        }
    }

    suspend fun deletePhotoFile(filePath: String) = withContext(Dispatchers.IO) {
        try {
            if (filePath.isNotBlank()) {
                val file = File(filePath)
                if (file.exists() && file.parentFile?.name == PHOTOS_DIR) {
                    file.delete()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not delete photo file: $filePath", e)
        }
    }

    fun getShareableUri(filePath: String): Uri? {
        val file = File(filePath)
        if (!file.exists()) return null
        return FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
    }

    private fun readExifRotation(uri: Uri): Float {
        return try {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxCurrent = maxOf(bitmap.width, bitmap.height)
        if (maxCurrent <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxCurrent.toFloat()
        val newW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun calculateSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var halfW = width / 2
        var halfH = height / 2
        while ((halfW / inSampleSize) >= maxDim && (halfH / inSampleSize) >= maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }
}
