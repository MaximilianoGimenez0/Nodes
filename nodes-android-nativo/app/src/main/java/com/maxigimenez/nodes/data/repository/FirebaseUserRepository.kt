package com.maxigimenez.nodes.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.maxigimenez.nodes.data.remote.FirebaseStorageDataSource
import com.maxigimenez.nodes.data.remote.dto.UserProfileDto
import com.maxigimenez.nodes.data.remote.dto.toDomain
import com.maxigimenez.nodes.domain.model.UserProfile
import com.maxigimenez.nodes.domain.repository.UserRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseUserRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storageDataSource: FirebaseStorageDataSource
) : UserRepository {

    private val usersCollection
        get() = firestore.collection(USERS_COLLECTION)

    override fun observeUserProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val listener = usersCollection.document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }
                val profile = snapshot?.toObject(UserProfileDto::class.java)
                    ?.toDomain(snapshot.id)
                trySend(profile)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun getUserProfile(uid: String): UserProfile? = try {
        val snapshot = usersCollection.document(uid).get().await()
        snapshot.toObject(UserProfileDto::class.java)?.toDomain(snapshot.id)
    } catch (_: Exception) {
        null
    }

    override suspend fun updateUserInfo(
        uid: String,
        firstName: String,
        lastName: String,
        email: String?
    ) {
        val updates = mutableMapOf<String, Any>(
            "id" to uid,
            "firstName" to firstName.trim(),
            "lastName" to lastName.trim()
        )
        if (!email.isNullOrBlank()) {
            updates["email"] = email.trim()
        }
        usersCollection.document(uid).set(updates, SetOptions.merge()).await()
    }

    override suspend fun uploadProfilePicture(userId: String, imageBytes: ByteArray): String {
        val downloadUrl = storageDataSource.uploadImage("profile_pictures/$userId", imageBytes)
        usersCollection.document(userId).update("profilePicture", downloadUrl).await()
        return downloadUrl
    }

    override suspend fun blockUser(currentUid: String, targetUid: String) {
        usersCollection.document(currentUid)
            .update("blockedUsers", FieldValue.arrayUnion(targetUid))
            .await()
    }

    override suspend fun unblockUser(currentUid: String, targetUid: String) {
        usersCollection.document(currentUid)
            .update("blockedUsers", FieldValue.arrayRemove(targetUid))
            .await()
    }

    private companion object {
        const val USERS_COLLECTION = "users"
    }
}
