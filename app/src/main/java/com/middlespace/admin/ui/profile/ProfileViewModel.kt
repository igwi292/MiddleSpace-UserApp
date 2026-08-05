package com.middlespace.admin.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.model.UserProfile
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.AccountRepository
import com.middlespace.admin.data.repository.ProfileRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProfilePhase { Loading, Loaded, Error }

data class BasicDraft(val email: String, val phone: String)
data class BusinessDraft(val businessName: String, val businessRegistrationNumber: String)
data class PasswordDraft(
    val current: String = "",
    val next: String = "",
    val confirm: String = "",
)

data class ProfileUiState(
    val phase: ProfilePhase = ProfilePhase.Loading,
    val profile: UserProfile? = null,

    /** Non-null exactly when the basic-info card is in edit mode. */
    val basicDraft: BasicDraft? = null,
    val savingBasic: Boolean = false,

    /** Non-null exactly when the business-info card is in edit mode. */
    val businessDraft: BusinessDraft? = null,
    val savingBusiness: Boolean = false,

    val passwordDraft: PasswordDraft = PasswordDraft(),
    val changingPassword: Boolean = false,
    /** True right after a successful password change — drives the green
     *  banner in the UI. Cleared on the next password field edit or when
     *  the ViewModel starts a new change attempt. */
    val passwordSuccess: Boolean = false,
    /** Client-side password validation error (mismatch, length, …). */
    val passwordError: String? = null,

    val deletingAccount: Boolean = false,

    val errorMessage: String? = null,
)

sealed interface ProfileEvent {
    data class ShowSnackbar(val message: String) : ProfileEvent
}

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events: Flow<ProfileEvent> = _events.receiveAsFlow()

    init { load() }

    fun load() {
        _uiState.update { it.copy(phase = ProfilePhase.Loading, errorMessage = null) }
        viewModelScope.launch {
            profileRepository.fetch()
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            phase = ProfilePhase.Loaded,
                            profile = profile,
                            basicDraft = null,
                            businessDraft = null,
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            phase = ProfilePhase.Error,
                            errorMessage = "프로필을 불러오지 못했습니다.",
                        )
                    }
                }
        }
    }

    // ---------------------------------------------------------------------
    // Basic info edit (email / phone)
    // ---------------------------------------------------------------------

    fun startBasicEdit() {
        val profile = _uiState.value.profile ?: return
        _uiState.update {
            it.copy(basicDraft = BasicDraft(profile.email, profile.phone))
        }
    }

    fun cancelBasicEdit() {
        _uiState.update { it.copy(basicDraft = null) }
    }

    fun onBasicEmailChange(v: String) = updateBasicDraft { copy(email = v) }
    fun onBasicPhoneChange(v: String) = updateBasicDraft { copy(phone = v) }

    private inline fun updateBasicDraft(mutate: BasicDraft.() -> BasicDraft) {
        _uiState.update { state ->
            state.basicDraft?.let { state.copy(basicDraft = it.mutate()) } ?: state
        }
    }

    fun saveBasicEdit() {
        val state = _uiState.value
        val profile = state.profile ?: return
        val draft = state.basicDraft ?: return

        _uiState.update { it.copy(savingBasic = true) }
        viewModelScope.launch {
            profileRepository.updateBasic(
                // Only send fields that actually changed — matches the JS
                // (spec §4.5) which sends only edited fields.
                email = draft.email.trim().takeIf { it != profile.email },
                phone = draft.phone.trim().takeIf { it != profile.phone },
            )
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(profile = updated, basicDraft = null, savingBasic = false)
                    }
                    _events.send(ProfileEvent.ShowSnackbar("기본 정보가 저장되었습니다."))
                }
                .onFailure {
                    _uiState.update { it.copy(savingBasic = false) }
                    _events.send(ProfileEvent.ShowSnackbar("저장에 실패했습니다."))
                }
        }
    }

    // ---------------------------------------------------------------------
    // Business info edit
    // ---------------------------------------------------------------------

    fun startBusinessEdit() {
        val profile = _uiState.value.profile ?: return
        val owner = profile.ownerProfile
        _uiState.update {
            it.copy(
                businessDraft = BusinessDraft(
                    businessName = owner?.businessName.orEmpty(),
                    businessRegistrationNumber = owner?.businessRegistrationNumber.orEmpty(),
                )
            )
        }
    }

    fun cancelBusinessEdit() {
        _uiState.update { it.copy(businessDraft = null) }
    }

    fun onBusinessNameChange(v: String) = updateBusinessDraft { copy(businessName = v) }
    fun onBusinessNumberChange(v: String) =
        updateBusinessDraft { copy(businessRegistrationNumber = v) }

    private inline fun updateBusinessDraft(mutate: BusinessDraft.() -> BusinessDraft) {
        _uiState.update { state ->
            state.businessDraft?.let { state.copy(businessDraft = it.mutate()) } ?: state
        }
    }

    fun saveBusinessEdit() {
        val state = _uiState.value
        val draft = state.businessDraft ?: return

        _uiState.update { it.copy(savingBusiness = true) }
        viewModelScope.launch {
            profileRepository.updateOwner(
                businessName = draft.businessName.trim(),
                businessRegistrationNumber = draft.businessRegistrationNumber.trim(),
            )
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(profile = updated, businessDraft = null, savingBusiness = false)
                    }
                    _events.send(ProfileEvent.ShowSnackbar("사업자 정보가 저장되었습니다."))
                }
                .onFailure {
                    _uiState.update { it.copy(savingBusiness = false) }
                    _events.send(ProfileEvent.ShowSnackbar("저장에 실패했습니다."))
                }
        }
    }

    // ---------------------------------------------------------------------
    // Password change
    // ---------------------------------------------------------------------

    fun onPasswordCurrentChange(v: String) = updatePassword { copy(current = v) }
    fun onPasswordNextChange(v: String) = updatePassword { copy(next = v) }
    fun onPasswordConfirmChange(v: String) = updatePassword { copy(confirm = v) }

    private inline fun updatePassword(mutate: PasswordDraft.() -> PasswordDraft) {
        _uiState.update {
            it.copy(
                passwordDraft = it.passwordDraft.mutate(),
                // Any keystroke dismisses the previous success banner and
                // clears any leftover validation error.
                passwordSuccess = false,
                passwordError = null,
            )
        }
    }

    fun submitPasswordChange() {
        val state = _uiState.value
        if (state.changingPassword) return

        val d = state.passwordDraft
        val validationError = when {
            d.current.isBlank() -> "현재 비밀번호를 입력해주세요."
            d.next.length < 8 -> "새 비밀번호는 8자 이상이어야 합니다."
            d.next != d.confirm -> "새 비밀번호가 일치하지 않습니다."
            d.next == d.current -> "새 비밀번호가 현재 비밀번호와 동일합니다."
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(passwordError = validationError, passwordSuccess = false) }
            return
        }

        _uiState.update { it.copy(changingPassword = true, passwordError = null, passwordSuccess = false) }
        viewModelScope.launch {
            accountRepository.changePassword(d.current, d.next)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            changingPassword = false,
                            passwordDraft = PasswordDraft(),  // reset fields per spec
                            passwordSuccess = true,
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            changingPassword = false,
                            passwordError = "비밀번호 변경에 실패했습니다. 현재 비밀번호를 확인해주세요.",
                        )
                    }
                }
        }
    }

    // ---------------------------------------------------------------------
    // Account deletion
    // ---------------------------------------------------------------------

    /**
     * Irreversible. On success we DON'T call /logout/ — the server already
     * invalidated the refresh cookie when it deleted the account. Instead we
     * call [ApiClient.onLogout] to clear local state (token + cookie jar)
     * and emit LoggedOut, which SessionViewModel picks up to swap the whole
     * navigation graph back to the login flow.
     */
    fun deleteAccount() {
        if (_uiState.value.deletingAccount) return
        _uiState.update { it.copy(deletingAccount = true) }
        viewModelScope.launch {
            accountRepository.deleteAccount()
                .onSuccess {
                    // Fire-and-forget — the graph swap will unmount this
                    // ViewModel; no further state update needed.
                    ApiClient.onLogout()
                }
                .onFailure {
                    _uiState.update { it.copy(deletingAccount = false) }
                    _events.send(ProfileEvent.ShowSnackbar("탈퇴에 실패했습니다."))
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    profileRepository = ProfileRepository(ApiClient.profileApi),
                    accountRepository = AccountRepository(ApiClient.accountApi),
                )
            }
        }
    }
}
