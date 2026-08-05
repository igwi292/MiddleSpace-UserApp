package com.middlespace.admin.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.AuthErrorKind
import com.middlespace.admin.data.repository.AuthRepository
import com.middlespace.admin.data.repository.toAuthErrorKind
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
) {
    val canSubmit: Boolean
        get() = !isLoading && email.isNotBlank() && password.isNotBlank()
}

sealed interface LoginEvent {
    data object Success : LoginEvent
}

class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // Channel over SharedFlow because success is a single, non-replayable
    // navigation trigger — if the user rotates back to this screen we do
    // NOT want the previous Success to re-fire.
    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun submit() {
        val current = _uiState.value
        if (!current.canSubmit) return

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            authRepository.login(current.email.trim(), current.password)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                    _events.send(LoginEvent.Success)
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.toAuthErrorKind().toUserMessage(),
                        )
                    }
                }
        }
    }

    /** Spec §8.1: single unified copy on any failure. Kept in the ViewModel so
     *  copy changes don't require touching the composable. */
    private fun AuthErrorKind.toUserMessage(): String = when (this) {
        AuthErrorKind.InvalidCredentials,
        is AuthErrorKind.Unknown,
        AuthErrorKind.Network -> "이메일 또는 비밀번호가 올바르지 않습니다."
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                LoginViewModel(
                    authRepository = AuthRepository(ApiClient.authApi),
                )
            }
        }
    }
}
