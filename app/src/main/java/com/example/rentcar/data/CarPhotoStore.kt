package com.example.rentcar.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class CarPhotoStore(private val context: Context) {
    private val photoDirectory = File(context.cacheDir, "car_photos").apply { mkdirs() }

    fun createCameraFile(): File = File.createTempFile("camera_", ".jpg", photoDirectory)

    fun getFileUri(photoFile: File): Uri = FileProvider.getUriForFile(
        context, "${context.packageName}.fileprovider", photoFile
    )

    suspend fun cachePhoto(sourceUri: Uri): String = withContext(Dispatchers.IO) {
        val imageSource = ImageDecoder.createSource(context.contentResolver, sourceUri)
        val bitmap = ImageDecoder.decodeBitmap(imageSource) { decoder, imageInfo, _ ->
            val width = imageInfo.size.width
            val height = imageInfo.size.height
            val scaleFactor = 1600.0 / maxOf(width, height)
            if (scaleFactor < 1.0) {
                decoder.setTargetSize(
                    (width * scaleFactor).toInt().coerceAtLeast(1),
                    (height * scaleFactor).toInt().coerceAtLeast(1)
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val cachedPhoto = File.createTempFile("car_", ".jpg", photoDirectory)
        try {
            cachedPhoto.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)) }
            cachedPhoto.absolutePath
        } catch (e: Exception) {
            cachedPhoto.delete()
            throw e
        } finally {
            bitmap.recycle()
        }
    }
}
