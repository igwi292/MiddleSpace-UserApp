package com.middlespace.admin.ui.settings

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.AccountRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val arAnchorEnabled: Boolean = true,
    val guestbookEnabled: Boolean = true,
    val deletingAccount: Boolean = false,
)

sealed interface SettingsEvent {
    data class ShowSnackbar(val message: String) : SettingsEvent
}

class SettingsViewModel(
    private val preferences: NotificationPreferences,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            arAnchorEnabled = preferences.arAnchorEnabled,
            guestbookEnabled = preferences.guestbookEnabled,
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    fun setArAnchorEnabled(enabled: Boolean) {
        preferences.arAnchorEnabled = enabled
        _uiState.update { it.copy(arAnchorEnabled = enabled) }
    }

    fun setGuestbookEnabled(enabled: Boolean) {
        preferences.guestbookEnabled = enabled
        _uiState.update { it.copy(guestbookEnabled = enabled) }
    }

    /**
     * 계정 탈퇴. 성공 시 서버가 refresh 쿠키를 무효화하므로 별도 /logout/ 호출 없이
     * ApiClient.onLogout으로 로컬 상태를 정리한다 — SessionViewModel이 LoggedOut을
     * 감지해 그래프를 Guest로 되돌린다. ProfileViewModel과 동일한 패턴.
     */
    fun deleteAccount() {
        if (_uiState.value.deletingAccount) return
        _uiState.update { it.copy(deletingAccount = true) }
        viewModelScope.launch {
            accountRepository.deleteAccount()
                .onSuccess { ApiClient.onLogout() }
                .onFailure {
                    _uiState.update { it.copy(deletingAccount = false) }
                    _events.send(SettingsEvent.ShowSnackbar("탈퇴에 실패했습니다."))
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as Application
                SettingsViewModel(
                    preferences = NotificationPreferences(app),
                    accountRepository = AccountRepository(ApiClient.accountApi),
                )
            }
        }
    }
}
