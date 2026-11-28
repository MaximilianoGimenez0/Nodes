package com.maxigimenez.nodes.domain.repository

import com.maxigimenez.nodes.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUserId: String?
    fun observeAuthState(): Flow<String?>
    suspend fun login(email: String, password: String)
    suspend fun signUp(
        email: String,
        password: String,
        firstName: String,
        lastName: String
    ): UserProfile
    suspend fun sendPasswordResetEmail(email: String)
    suspend fun signOut()
    suspend fun syncFcmToken()
    suspend fun saveFcmToken(userId: String, token: String)
    suspend fun deleteAccount()
}
