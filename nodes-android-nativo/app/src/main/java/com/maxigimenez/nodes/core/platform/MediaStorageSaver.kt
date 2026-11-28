package com.maxigimenez.nodes.core.platform

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.maxigimenez.nodes.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface MediaStorageSaver {
    suspend fun downloadAndSaveImage(imageUrl: String): Boolean
}

@Singleton
class AndroidMediaStorageSaver @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : MediaStorageSaver {

    override suspend fun downloadAndSaveImage(imageUrl: String): Boolean =
        withContext(ioDispatcher) {
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .allowHardware(false)
                .build()

            val result = context.imageLoader.execute(request)
            val bitmap = (result as? SuccessResult)?.drawable
                ?.let { it as? BitmapDrawable }
                ?.bitmap
                ?: return@withContext false

            saveBitmap(bitmap)
        }

    private fun saveBitmap(bitmap: Bitmap): Boolean {
        val displayName = "IMG_${System.currentTimeMillis()}.jpg"
        val collectionUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Download/Nodes")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        var insertedUri: Uri? = null
        return try {
            insertedUri = resolver.insert(collectionUri, contentValues) ?: return false
            resolver.openOutputStream(insertedUri)?.use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
            } ?: return false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(insertedUri, contentValues, null, null)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error guardando imagen en MediaStore", e)
            insertedUri?.let { resolver.delete(it, null, null) }
            false
        }
    }

    private companion object {
        const val TAG = "MediaStorageSaver"
    }
}
