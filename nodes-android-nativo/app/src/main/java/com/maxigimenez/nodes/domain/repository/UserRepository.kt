package com.maxigimenez.nodes.domain.repository

import com.maxigimenez.nodes.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun observeUserProfile(uid: String): Flow<UserProfile?>
    suspend fun getUserProfile(uid: String): UserProfile?
    suspend fun updateUserInfo(
        uid: String,
        firstName: String,
        lastName: String,
        email: String? = null
    )
    suspend fun uploadProfilePicture(userId: String, imageBytes: ByteArray): String
    suspend fun blockUser(currentUid: String, targetUid: String)
    suspend fun unblockUser(currentUid: String, targetUid: String)
}
