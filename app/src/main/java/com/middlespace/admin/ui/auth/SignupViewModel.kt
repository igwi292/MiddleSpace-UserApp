package com.middlespace.admin.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.middlespace.admin.data.model.SignupRequest
import com.middlespace.admin.data.network.ApiClient
import com.middlespace.admin.data.repository.AuthFieldErrorParser
import com.middlespace.admin.data.repository.AuthRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Keys used both by the client-side validator and the server-side error
 * merge. Kept aligned with wire names (spec §10.4) so a server error like
 * `{"agreed_to_terms": ["..."]}` lands on the right field without extra
 * mapping.
 */
object SignupField {
    const val EMAIL = "email"
    const val NICKNAME = "nickname"
    const val PHONE = "phone"
    const val PASSWORD = "password"
    const val PASSWORD_CONFIRM = "password_confirm"
    const val TERMS = "agreed_to_terms"
    const val PRIVACY = "agreed_to_privacy"
}

data class SignupUiState(
    val email: String = "",
    val nickname: String = "",
    val phone: String = "",
    val password: String = "",
    val passwordConfirm: String = "",
    val agreedToTerms: Boolean = false,
    val agreedToPrivacy: Boolean = false,
    val isSubmitting: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val generalError: String? = null,
) {
    val canSubmit: Boolean
        get() = !isSubmitting &&
                email.isNotBlank() &&
                nickname.isNotBlank() &&
                password.isNotBlank() &&
                passwordConfirm.isNotBlank() &&
                agreedToTerms &&
                agreedToPrivacy
}

sealed interface SignupEvent {
    /** Fired once after a successful signup. Payload is the trimmed email so
     *  the caller can route to /email-verify-sent?email=<email>. */
    data class Success(val email: String) : SignupEvent
}

class SignupViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignupUiState())
    val uiState: StateFlow<SignupUiState> = _uiState.asStateFlow()

    private val _events = Channel<SignupEvent>(Channel.BUFFERED)
    val events: Flow<SignupEvent> = _events.receiveAsFlow()

    // Field setters — each one also clears its own field error so the red
    // helper text disappears the moment the user starts fixing it.
    fun onEmailChange(v: String) = clearFieldAnd(SignupField.EMAIL) { copy(email = v) }
    fun onNicknameChange(v: String) = clearFieldAnd(SignupField.NICKNAME) { copy(nickname = v) }
    fun onPhoneChange(v: String) = clearFieldAnd(SignupField.PHONE) { copy(phone = v) }
    fun onPasswordChange(v: String) = clearFieldAnd(SignupField.PASSWORD) { copy(password = v) }
    fun onPasswordConfirmChange(v: String) =
        clearFieldAnd(SignupField.PASSWORD_CONFIRM) { copy(passwordConfirm = v) }
    fun onTermsChange(v: Boolean) = clearFieldAnd(SignupField.TERMS) { copy(agreedToTerms = v) }
    fun onPrivacyChange(v: Boolean) = clearFieldAnd(SignupField.PRIVACY) { copy(agreedToPrivacy = v) }

    private inline fun clearFieldAnd(field: String, mutate: SignupUiState.() -> SignupUiState) {
        _uiState.update {
            val next = it.mutate()
            next.copy(
                fieldErrors = if (it.fieldErrors.containsKey(field))
                    it.fieldErrors - field
                else it.fieldErrors,
                generalError = null,
            )
        }
    }

    fun submit() {
        val state = _uiState.value
        val clientErrors = validate(state)
        if (clientErrors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = clientErrors, generalError = null) }
            return
        }

        _uiState.update {
            it.copy(isSubmitting = true, fieldErrors = emptyMap(), generalError = null)
        }
        viewModelScope.launch {
            authRepository.signup(
                SignupRequest(
                    email = state.email.trim(),
                    nickname = state.nickname.trim(),
                    phone = state.phone.trim().takeIf { it.isNotEmpty() },
                    password = state.password,
                    agreedToTerms = state.agreedToTerms,
                    agreedToPrivacy = state.agreedToPrivacy,
                )
            )
                .onSuccess {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _events.send(SignupEvent.Success(email = state.email.trim()))
                }
                .onFailure { throwable ->
                    val serverErrors = AuthFieldErrorParser.parse(throwable)
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            fieldErrors = serverErrors,
                            generalError = if (serverErrors.isEmpty())
                                "회원가입에 실패했습니다. 잠시 후 다시 시도해주세요."
                            else null,
                        )
                    }
                }
        }
    }

    private fun validate(state: SignupUiState): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        val emailPattern = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        if (state.email.isBlank() || !emailPattern.matches(state.email.trim())) {
            errors[SignupField.EMAIL] = "올바른 이메일 주소를 입력해주세요."
        }
        if (state.nickname.trim().length < 2) {
            errors[SignupField.NICKNAME] = "닉네임은 2자 이상이어야 합니다."
        }
        if (state.password.length < 8) {
            errors[SignupField.PASSWORD] = "비밀번호는 8자 이상이어야 합니다."
        }
        if (state.password != state.passwordConfirm) {
            errors[SignupField.PASSWORD_CONFIRM] = "비밀번호가 일치하지 않습니다."
        }
        if (!state.agreedToTerms) {
            errors[SignupField.TERMS] = "이용약관에 동의해주세요."
        }
        if (!state.agreedToPrivacy) {
            errors[SignupField.PRIVACY] = "개인정보처리방침에 동의해주세요."
        }
        return errors
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                SignupViewModel(AuthRepository(ApiClient.authApi))
            }
        }
    }
}
