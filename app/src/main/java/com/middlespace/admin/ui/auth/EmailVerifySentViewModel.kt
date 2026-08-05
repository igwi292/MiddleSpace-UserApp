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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ResendPhase { Idle, Sending, Sent, Failed }

data class EmailVerifySentUiState(
    val email: String? = null,
    val resendPhase: ResendPhase = ResendPhase.Idle,
)

class EmailVerifySentViewModel(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EmailVerifySentUiState(email = savedStateHandle[AppRoutes.ARG_EMAIL])
    )
    val uiState: StateFlow<EmailVerifySentUiState> = _uiState.asStateFlow()

    fun resend() {
        val email = _uiState.value.email?.trim()
        if (email.isNullOrEmpty() || _uiState.value.resendPhase == ResendPhase.Sending) return

        _uiState.update { it.copy(resendPhase = ResendPhase.Sending) }
        viewModelScope.launch {
            authRepository.resendVerificationEmail(email)
                .onSuccess { _uiState.update { it.copy(resendPhase = ResendPhase.Sent) } }
                .onFailure { _uiState.update { it.copy(resendPhase = ResendPhase.Failed) } }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                EmailVerifySentViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    authRepository = AuthRepository(ApiClient.authApi),
                )
            }
        }
    }
}
