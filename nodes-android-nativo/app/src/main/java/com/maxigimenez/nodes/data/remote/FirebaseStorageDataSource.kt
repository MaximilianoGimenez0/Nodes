package com.maxigimenez.nodes.data.remote

import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseStorageDataSource @Inject constructor(
    private val storage: FirebaseStorage
) {
    suspend fun uploadImage(folder: String, imageBytes: ByteArray): String {
        val fileRef = storage.reference.child("$folder/${UUID.randomUUID()}.jpg")
        fileRef.putBytes(imageBytes).await()
        return fileRef.downloadUrl.await().toString()
    }
}
