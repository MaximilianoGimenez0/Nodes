package com.maxigimenez.nodes.data.repository

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import com.maxigimenez.nodes.BuildConfig
import com.maxigimenez.nodes.core.common.AppError
import com.maxigimenez.nodes.core.common.AppException
import com.maxigimenez.nodes.data.remote.dto.toDto
import com.maxigimenez.nodes.domain.model.UserProfile
import com.maxigimenez.nodes.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions,
    private val messaging: FirebaseMessaging
) : AuthRepository {

    private val isAuthTransitioning = MutableStateFlow(false)

    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override fun observeAuthState(): Flow<String?> {
        val rawAuthFlow = callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                trySend(firebaseAuth.currentUser?.uid)
            }
            auth.addAuthStateListener(listener)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
        return combine(rawAuthFlow, isAuthTransitioning) { uid, transitioning ->
            uid to transitioning
        }
            .filter { (_, transitioning) -> !transitioning }
            .map { (uid, _) -> uid }
            .distinctUntilChanged()
    }

    override suspend fun login(email: String, password: String) {
        runAuthTransition {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
        }
    }

    override suspend fun signUp(
        email: String,
        password: String,
        firstName: String,
        lastName: String
    ): UserProfile = runAuthTransition {
        val cleanEmail = email.trim()
        val cleanFirstName = firstName.trim()
        val cleanLastName = lastName.trim()

        val authResult = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val user = authResult.user ?: throw IllegalStateException("empty uuid")

        val newProfile = UserProfile(
            id = user.uid,
            firstName = cleanFirstName,
            lastName = cleanLastName,
            email = cleanEmail,
            profilePicture = null,
            blockedUsers = emptyList()
        )

        try {
            firestore.collection(USERS_COLLECTION)
                .document(user.uid)
                .set(newProfile.toDto())
                .await()
        } catch (e: Exception) {
            withContext(NonCancellable) {
                try {
                    user.delete().await()
                } catch (deleteError: Exception) {
                    Log.w(TAG, "No se pudo revertir usuario huérfano tras fallo en Firestore", deleteError)
                    auth.signOut()
                }
            }
            throw e
        }

        newProfile
    }

    override suspend fun sendPasswordResetEmail(email: String) {
        runAuthCall {
            val actionCodeSettings = ActionCodeSettings.newBuilder()
                .setUrl(BuildConfig.PASSWORD_RESET_URL)
                .setHandleCodeInApp(false)
                .build()

            auth.sendPasswordResetEmail(email.trim(), actionCodeSettings).await()
        }
    }

    override suspend fun signOut() {
        isAuthTransitioning.value = true
        try {
            val userId = auth.currentUser?.uid
            if (userId != null) {
                try {
                    val token = messaging.token.await()
                    firestore.collection(USERS_COLLECTION)
                        .document(userId)
                        .collection(TOKENS_COLLECTION)
                        .document(token)
                        .delete()
                        .await()
                } catch (e: Exception) {
                    Log.w(TAG, "Error borrando token FCM al cerrar sesión", e)
                }
            }
            auth.signOut()
        } finally {
            isAuthTransitioning.value = false
        }
    }

    override suspend fun syncFcmToken() {
        val userId = auth.currentUser?.uid ?: return
        try {
            val token = messaging.token.await()
            saveFcmToken(userId, token)
        } catch (e: Exception) {
            Log.w(TAG, "Error al obtener token FCM actual", e)
        }
    }

    override suspend fun saveFcmToken(userId: String, token: String) {
        if (userId.isBlank() || token.isBlank()) return
        try {
            val tokenData = hashMapOf(
                "token" to token,
                "lastUsed" to System.currentTimeMillis()
            )
            firestore.collection(USERS_COLLECTION)
                .document(userId)
                .collection(TOKENS_COLLECTION)
                .document(token)
                .set(tokenData)
                .await()
        } catch (e: Exception) {
            Log.w(TAG, "Error guardando token FCM en Firestore", e)
        }
    }

    override suspend fun deleteAccount() {
        runAuthTransition {
            functions.getHttpsCallable("deleteUserAccount").call().await()
            auth.signOut()
        }
    }

    private suspend inline fun <T> runAuthTransition(block: () -> T): T {
        isAuthTransitioning.value = true
        return try {
            runAuthCall(block)
        } finally {
            isAuthTransitioning.value = false
        }
    }

    private suspend inline fun <T> runAuthCall(block: () -> T): T {
        return try {
            block()
        } catch (e: AppException) {
            throw e
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                throw AppException(AppError.Auth.Network, e)
            }
            throw e
        } catch (e: Exception) {
            throw AppException(mapFirebaseException(e), e)
        }
    }

    internal fun mapFirebaseException(exception: Exception): AppError = when (exception) {
        is TimeoutCancellationException,
        is FirebaseNetworkException -> AppError.Auth.Network
        is FirebaseAuthInvalidUserException -> AppError.Auth.InvalidUser
        is FirebaseAuthWeakPasswordException -> AppError.Auth.WeakPassword
        is FirebaseAuthInvalidCredentialsException -> {
            if (exception.errorCode == "ERROR_INVALID_EMAIL") {
                AppError.Auth.InvalidEmail
            } else {
                AppError.Auth.InvalidCredentials
            }
        }
        is FirebaseAuthUserCollisionException -> AppError.Auth.UserCollision
        is FirebaseTooManyRequestsException -> AppError.Auth.TooManyRequests
        is FirebaseAuthException -> when (exception.errorCode) {
            "ERROR_INVALID_EMAIL" -> AppError.Auth.InvalidEmail
            "ERROR_USER_DISABLED" -> AppError.Auth.UserDisabled
            "ERROR_TOO_MANY_REQUESTS" -> AppError.Auth.TooManyRequests
            "ERROR_OPERATION_NOT_ALLOWED" -> AppError.Auth.OperationNotAllowed
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_WRONG_PASSWORD" -> AppError.Auth.InvalidCredentials
            "ERROR_USER_NOT_FOUND" -> AppError.Auth.InvalidUser
            "ERROR_EMAIL_ALREADY_IN_USE" -> AppError.Auth.UserCollision
            "ERROR_WEAK_PASSWORD" -> AppError.Auth.WeakPassword
            "ERROR_NETWORK_REQUEST_FAILED" -> AppError.Auth.Network
            else -> AppError.Auth.Unknown(exception.localizedMessage)
        }
        is FirebaseFirestoreException -> AppError.Auth.SaveProfileFailed(
            exception.localizedMessage ?: exception.code.name
        )
        else -> AppError.Auth.Unknown(exception.localizedMessage)
    }

    private companion object {
        const val TAG = "FirebaseAuthRepository"
        const val USERS_COLLECTION = "users"
        const val TOKENS_COLLECTION = "tokens"
    }
}
