package com.middlespace.admin.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.network.TokenStore
import com.middlespace.admin.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SessionState {
    /** App just launched — waiting on the restore-session call to complete. */
    data object Loading : SessionState
    data object Authenticated : SessionState
    data object Unauthenticated : SessionState
}

/**
 * Kotlin equivalent of the React AuthContext (spec §5).
 *
 * Responsibilities:
 *  - On construction, try to restore the previous session via the HttpOnly
 *    refresh cookie. This is the "새로고침 시 refresh 쿠키로 재발급" path.
 *  - After the initial restore, keep [state] in sync with:
 *      · [TokenStore.tokenFlow] — non-null token means we're logged in.
 *        This is how LoginViewModel's success bubbles up without a direct
 *        coupling between the two ViewModels.
 *      · [ApiClient.sessionEvents] — LoggedOut fires from either a manual
 *        logout OR the Authenticator's onRefreshFailed. Either way we
 *        transition to Unauthenticated.
 *
 * The observation flows are started AFTER the restore attempt finishes so
 * the initial null value in TokenStore.tokenFlow can't flip us to
 * Unauthenticated before restore even has a chance.
 */
class SessionViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val restored = authRepository.restoreSession().isSuccess
            android.util.Log.d("Session", "restored=$restored, token=${TokenStore.get()?.take(12)}")
            _state.value = if (restored) SessionState.Authenticated
                           else SessionState.Unauthenticated

            // Now safe to react to token changes coming from login flows.
            launch {
                TokenStore.tokenFlow.collect { token ->
                    if (token != null && _state.value != SessionState.Authenticated) {
                        _state.value = SessionState.Authenticated
                    }
                    // Deliberately NOT flipping to Unauthenticated on null:
                    // sessionEvents is the single source of truth for logout,
                    // otherwise a transient null between refresh + set would
                    // cause the whole auth graph to unmount.
                }
            }
            launch {
                ApiClient.sessionEvents.collect { event ->
                    if (event is ApiClient.SessionEvent.LoggedOut) {
                        _state.value = SessionState.Unauthenticated
                    }
                }
            }
        }
    }

    /** Manual logout — hits /logout/ then relies on ApiClient.onLogout to
     *  emit LoggedOut, which the observer above turns into Unauthenticated. */
    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            // Belt-and-suspenders: if the emit was missed for any reason,
            // set the state directly. (StateFlow dedups equal values.)
            _state.value = SessionState.Unauthenticated
        }
    }

    fun logoutAllDevices() {
        viewModelScope.launch {
            authRepository.logoutAll()
            _state.value = SessionState.Unauthenticated
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                SessionViewModel(
                    authRepository = AuthRepository(ApiClient.authApi),
                )
            }
        }
    }
}
