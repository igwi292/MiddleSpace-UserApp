package com.middlespace.admin.ui.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.AuthRepository
import com.middlespace.admin.ui.navigation.AppRoutes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ResetPasswordUiState(
    val password: String = "",
    val passwordConfirm: String = "",
    val isSubmitting: Boolean = false,
    /** Set when the token is missing from the deep-link URL — the screen
     *  should render an error banner and offer navigation back rather than
     *  a form. */
    val missingToken: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface ResetPasswordEvent {
    data object Success : ResetPasswordEvent
}

class ResetPasswordViewModel(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
) : ViewModel() {

    // The token arrives via query arg on the deep link. Read once at
    // construction — it never changes for the lifetime of this VM (Nav
    // gives each entry its own VM instance).
    private val token: String? = savedStateHandle[AppRoutes.ARG_TOKEN]

    private val _uiState = MutableStateFlow(
        ResetPasswordUiState(missingToken = token.isNullOrBlank())
    )
    val uiState: StateFlow<ResetPasswordUiState> = _uiState.asStateFlow()

    private val _events = Channel<ResetPasswordEvent>(Channel.BUFFERED)
    val events: Flow<ResetPasswordEvent> = _events.receiveAsFlow()

    fun onPasswordChange(v: String) {
        _uiState.update { it.copy(password = v, errorMessage = null) }
    }

    fun onPasswordConfirmChange(v: String) {
        _uiState.update { it.copy(passwordConfirm = v, errorMessage = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val activeToken = token
        if (activeToken.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "유효한 링크가 아닙니다.") }
            return
        }

        val validation = when {
            state.password.length < 8 -> "비밀번호는 8자 이상이어야 합니다."
            state.password != state.passwordConfirm -> "비밀번호가 일치하지 않습니다."
            else -> null
        }
        if (validation != null) {
            _uiState.update { it.copy(errorMessage = validation) }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            authRepository.confirmPasswordReset(activeToken, state.password)
                .onSuccess {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _events.send(ResetPasswordEvent.Success)
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = "재설정에 실패했습니다. 링크가 만료되었을 수 있습니다.",
                        )
                    }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ResetPasswordViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    authRepository = AuthRepository(ApiClient.authApi),
                )
            }
        }
    }
}
