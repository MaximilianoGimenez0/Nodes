package com.maxigimenez.nodes.feature.auth.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maxigimenez.nodes.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SessionState {
    data object Loading : SessionState
    data class Authenticated(val userId: String) : SessionState
    data object Unauthenticated : SessionState
}

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _sessionState = MutableStateFlow<SessionState>(
        authRepository.currentUserId
            ?.let { SessionState.Authenticated(it) }
            ?: SessionState.Loading
    )
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.observeAuthState()
                .distinctUntilChanged()
                .collect { uid ->
                    if (uid != null) {
                        _sessionState.value = SessionState.Authenticated(uid)
                        launch { authRepository.syncFcmToken() }
                    } else {
                        _sessionState.value = SessionState.Unauthenticated
                    }
                }
        }
    }
}
