package com.maxigimenez.nodes.feature.auth

import com.maxigimenez.nodes.R
import com.maxigimenez.nodes.core.common.AppError
import com.maxigimenez.nodes.core.common.AppException
import com.maxigimenez.nodes.core.common.UiText
import com.maxigimenez.nodes.domain.model.UserProfile
import com.maxigimenez.nodes.domain.repository.AuthRepository
import com.maxigimenez.nodes.feature.auth.login.LoginAction
import com.maxigimenez.nodes.feature.auth.login.LoginEffect
import com.maxigimenez.nodes.feature.auth.login.LoginViewModel
import com.maxigimenez.nodes.feature.auth.session.SessionState
import com.maxigimenez.nodes.feature.auth.session.SessionViewModel
import com.maxigimenez.nodes.feature.auth.signup.SignUpAction
import com.maxigimenez.nodes.feature.auth.signup.SignUpEffect
import com.maxigimenez.nodes.feature.auth.signup.SignUpViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelsTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `SessionViewModel transitions between Unauthenticated and Authenticated without blocking on FCM`() = runTest {
        val fcmGate = CompletableDeferred<Unit>()
        val fakeAuth = FakeAuthRepository(initialUid = null, fcmBlocker = fcmGate)
        val sessionVm = SessionViewModel(fakeAuth)

        assertEquals(SessionState.Unauthenticated, sessionVm.sessionState.value)

        fakeAuth.login("maxi@test.com", "secret123")
        assertEquals(SessionState.Authenticated("uid-1"), sessionVm.sessionState.value)

        fakeAuth.signOut()
        assertEquals(SessionState.Unauthenticated, sessionVm.sessionState.value)

        fcmGate.complete(Unit)
    }

    @Test
    fun `LoginViewModel validates invalid fields before calling repository`() {
        val fakeAuth = FakeAuthRepository()
        val vm = LoginViewModel(fakeAuth)

        vm.onAction(LoginAction.EmailChanged("invalid"))
        vm.onAction(LoginAction.PasswordChanged("123"))
        vm.onAction(LoginAction.SubmitLogin)

        val state = vm.uiState.value
        assertEquals(UiText.StringResource(R.string.validation_email_invalid), state.emailError)
        assertEquals(UiText.StringResource(R.string.validation_password_too_short), state.passwordError)
        assertNull(fakeAuth.lastLoginEmail)
    }

    @Test
    fun `LoginViewModel trims email and emits mapped error effect on failure`() = runTest {
        val fakeAuth = FakeAuthRepository(
            loginError = AppException(AppError.Auth.InvalidCredentials)
        )
        val vm = LoginViewModel(fakeAuth)

        vm.onAction(LoginAction.EmailChanged("  maxi@test.com  "))
        vm.onAction(LoginAction.PasswordChanged("wrongpass"))
        vm.onAction(LoginAction.SubmitLogin)

        assertEquals("maxi@test.com", fakeAuth.lastLoginEmail)
        assertFalse(vm.uiState.value.isLoading)
        val effect = vm.effects.first()
        assertEquals(
            LoginEffect.ShowMessage(UiText.StringResource(R.string.auth_error_invalid_credentials)),
            effect
        )
    }

    @Test
    fun `SignUpViewModel requires terms acceptance and reports collision error cleanly`() = runTest {
        val fakeAuth = FakeAuthRepository(
            signUpError = AppException(AppError.Auth.UserCollision)
        )
        val vm = SignUpViewModel(fakeAuth)

        vm.onAction(SignUpAction.EmailChanged("dup@test.com"))
        vm.onAction(SignUpAction.PasswordChanged("123456"))
        vm.onAction(SignUpAction.FirstNameChanged("Ana"))
        vm.onAction(SignUpAction.LastNameChanged("Perez"))
        vm.onAction(SignUpAction.SubmitSignUp)

        assertEquals(
            SignUpEffect.ShowMessage(UiText.StringResource(R.string.auth_terms_error)),
            vm.effects.first()
        )

        vm.onAction(SignUpAction.TermsAcceptedChanged(true))
        vm.onAction(SignUpAction.SubmitSignUp)

        assertEquals(
            SignUpEffect.ShowMessage(UiText.StringResource(R.string.auth_error_user_collision)),
            vm.effects.first()
        )
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `SignUpViewModel keeps submit disabled until all fields are filled and terms accepted`() {
        val vm = SignUpViewModel(FakeAuthRepository())

        assertFalse(vm.uiState.value.canSubmit)

        vm.onAction(SignUpAction.EmailChanged("ana@test.com"))
        assertFalse(vm.uiState.value.canSubmit)

        vm.onAction(SignUpAction.PasswordChanged("123456"))
        assertFalse(vm.uiState.value.canSubmit)

        vm.onAction(SignUpAction.FirstNameChanged("Ana"))
        assertFalse(vm.uiState.value.canSubmit)

        vm.onAction(SignUpAction.LastNameChanged("Perez"))
        assertFalse(vm.uiState.value.canSubmit)

        vm.onAction(SignUpAction.TermsAcceptedChanged(true))
        assertTrue(vm.uiState.value.canSubmit)

        vm.onAction(SignUpAction.FirstNameChanged("   "))
        assertFalse(vm.uiState.value.canSubmit)
    }

    @Test
    fun `successful signUp authenticates session immediately so navigation goes to Home`() = runTest {
        val fakeAuth = FakeAuthRepository(initialUid = null)
        val sessionVm = SessionViewModel(fakeAuth)
        val signUpVm = SignUpViewModel(fakeAuth)

        assertEquals(SessionState.Unauthenticated, sessionVm.sessionState.value)

        signUpVm.onAction(SignUpAction.EmailChanged("  nuevo@test.com "))
        signUpVm.onAction(SignUpAction.PasswordChanged("secret123"))
        signUpVm.onAction(SignUpAction.FirstNameChanged("Ana"))
        signUpVm.onAction(SignUpAction.LastNameChanged("Perez"))
        signUpVm.onAction(SignUpAction.TermsAcceptedChanged(true))
        signUpVm.onAction(SignUpAction.SubmitSignUp)

        assertEquals(SessionState.Authenticated("uid-signup"), sessionVm.sessionState.value)
        assertFalse(signUpVm.uiState.value.isLoading)
    }
}

class FakeAuthRepository(
    initialUid: String? = null,
    private val loginError: Exception? = null,
    private val signUpError: Exception? = null,
    private val deleteError: Exception? = null,
    private val fcmBlocker: CompletableDeferred<Unit>? = null
) : AuthRepository {

    val authUidFlow = MutableStateFlow(initialUid)
    var lastLoginEmail: String? = null

    override val currentUserId: String?
        get() = authUidFlow.value

    override fun observeAuthState(): Flow<String?> = authUidFlow

    override suspend fun login(email: String, password: String) {
        lastLoginEmail = email
        loginError?.let { throw it }
        authUidFlow.value = "uid-1"
    }

    override suspend fun signUp(
        email: String,
        password: String,
        firstName: String,
        lastName: String
    ): UserProfile {
        signUpError?.let { throw it }
        authUidFlow.value = "uid-signup"
        return UserProfile(
            id = "uid-signup",
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            email = email.trim()
        )
    }

    override suspend fun sendPasswordResetEmail(email: String) = Unit

    override suspend fun signOut() {
        authUidFlow.value = null
    }

    override suspend fun syncFcmToken() {
        fcmBlocker?.await()
    }

    override suspend fun saveFcmToken(userId: String, token: String) = Unit

    override suspend fun deleteAccount() {
        deleteError?.let { throw it }
        authUidFlow.value = null
    }
}
