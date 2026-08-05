package com.middlespace.admin.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ForgotPasswordUiState(
    val email: String = "",
    val isSubmitting: Boolean = false,
    /** Non-null after a successful send — switches the card to the "sent"
     *  confirmation view. Keeps the address the user submitted so we can
     *  echo it back. */
    val sentTo: String? = null,
    val errorMessage: String? = null,
)

class ForgotPasswordViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChange(v: String) {
        _uiState.update { it.copy(email = v, errorMessage = null) }
    }

    fun submit() {
        val state = _uiState.value
        val email = state.email.trim()
        if (state.isSubmitting || email.isEmpty()) return

        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            authRepository.requestPasswordReset(email)
                .onSuccess {
                    _uiState.update { it.copy(isSubmitting = false, sentTo = email) }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            // spec doesn't dictate a message here; keep it
                            // ambiguous so we don't confirm whether the email
                            // exists (enumeration protection).
                            errorMessage = "요청을 처리할 수 없습니다. 잠시 후 다시 시도해주세요.",
                        )
                    }
                }
        }
    }

    /** Reset back to input state — e.g. user wants to try a different email. */
    fun resetToInput() {
        _uiState.update { it.copy(sentTo = null, errorMessage = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ForgotPasswordViewModel(AuthRepository(ApiClient.authApi))
            }
        }
    }
}
