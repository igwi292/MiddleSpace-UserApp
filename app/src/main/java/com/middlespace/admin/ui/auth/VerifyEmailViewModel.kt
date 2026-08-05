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

enum class VerifyEmailPhase { Missing, Loading, Success, Error }

data class VerifyEmailUiState(
    val phase: VerifyEmailPhase = VerifyEmailPhase.Loading,
)

class VerifyEmailViewModel(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val token: String? = savedStateHandle[AppRoutes.ARG_TOKEN]

    private val _uiState = MutableStateFlow(
        VerifyEmailUiState(
            phase = if (token.isNullOrBlank()) VerifyEmailPhase.Missing
                    else VerifyEmailPhase.Loading,
        )
    )
    val uiState: StateFlow<VerifyEmailUiState> = _uiState.asStateFlow()

    init {
        if (!token.isNullOrBlank()) verify()
    }

    private fun verify() {
        val activeToken = token ?: return
        viewModelScope.launch {
            authRepository.verifyEmail(activeToken)
                .onSuccess { _uiState.update { it.copy(phase = VerifyEmailPhase.Success) } }
                .onFailure { _uiState.update { it.copy(phase = VerifyEmailPhase.Error) } }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                VerifyEmailViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    authRepository = AuthRepository(ApiClient.authApi),
                )
            }
        }
    }
}
