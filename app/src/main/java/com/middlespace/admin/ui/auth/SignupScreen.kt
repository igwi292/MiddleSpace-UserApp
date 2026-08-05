package com.middlespace.admin.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SignupScreen(
    onSignupSuccess: (email: String) -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignupViewModel = viewModel(factory = SignupViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is SignupEvent.Success) onSignupSuccess(event.email)
        }
    }

    AuthScaffold {
        AuthCard(modifier = modifier) {
            // Card body scrolls so the form stays reachable when the IME
            // covers the lower fields.
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "회원가입",
                    color = AuthTextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "매장 관리자 계정을 만드세요.",
                    color = AuthTextMuted,
                    fontSize = 13.sp,
                )

                Spacer(Modifier.height(20.dp))

                AuthLabeledField("이메일 *", errorText = state.fieldErrors[SignupField.EMAIL]) {
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = viewModel::onEmailChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.fieldErrors.containsKey(SignupField.EMAIL),
                        placeholder = { Text("you@example.com", color = AuthTextMuted) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(8.dp),
                        colors = authFieldColors(),
                    )
                }

                Spacer(Modifier.height(12.dp))
                AuthLabeledField("닉네임 *", errorText = state.fieldErrors[SignupField.NICKNAME]) {
                    OutlinedTextField(
                        value = state.nickname,
                        onValueChange = viewModel::onNicknameChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.fieldErrors.containsKey(SignupField.NICKNAME),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(8.dp),
                        colors = authFieldColors(),
                    )
                }

                Spacer(Modifier.height(12.dp))
                AuthLabeledField("연락처 (선택)", errorText = state.fieldErrors[SignupField.PHONE]) {
                    OutlinedTextField(
                        value = state.phone,
                        onValueChange = viewModel::onPhoneChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.fieldErrors.containsKey(SignupField.PHONE),
                        placeholder = { Text("010-0000-0000", color = AuthTextMuted) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(8.dp),
                        colors = authFieldColors(),
                    )
                }

                Spacer(Modifier.height(12.dp))
                AuthLabeledField("비밀번호 *", errorText = state.fieldErrors[SignupField.PASSWORD]) {
                    OutlinedTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.fieldErrors.containsKey(SignupField.PASSWORD),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(8.dp),
                        colors = authFieldColors(),
                    )
                }

                Spacer(Modifier.height(12.dp))
                AuthLabeledField(
                    "비밀번호 확인 *",
                    errorText = state.fieldErrors[SignupField.PASSWORD_CONFIRM],
                ) {
                    OutlinedTextField(
                        value = state.passwordConfirm,
                        onValueChange = viewModel::onPasswordConfirmChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.fieldErrors.containsKey(SignupField.PASSWORD_CONFIRM),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        shape = RoundedCornerShape(8.dp),
                        colors = authFieldColors(),
                    )
                }

                Spacer(Modifier.height(16.dp))

                AgreementCheckbox(
                    label = "이용약관에 동의합니다 (필수)",
                    checked = state.agreedToTerms,
                    error = state.fieldErrors[SignupField.TERMS],
                    enabled = !state.isSubmitting,
                    onCheckedChange = viewModel::onTermsChange,
                )
                Spacer(Modifier.height(6.dp))
                AgreementCheckbox(
                    label = "개인정보처리방침에 동의합니다 (필수)",
                    checked = state.agreedToPrivacy,
                    error = state.fieldErrors[SignupField.PRIVACY],
                    enabled = !state.isSubmitting,
                    onCheckedChange = viewModel::onPrivacyChange,
                )

                if (state.generalError != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(state.generalError!!, color = AuthDanger, fontSize = 13.sp)
                }

                Spacer(Modifier.height(20.dp))

                AuthPrimaryButton(
                    text = "가입하기",
                    onClick = viewModel::submit,
                    enabled = state.canSubmit,
                    loading = state.isSubmitting,
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("이미 계정이 있으신가요?", color = AuthTextMuted, fontSize = 13.sp)
                    TextButton(onClick = onNavigateToLogin, enabled = !state.isSubmitting) {
                        Text("로그인", color = AuthIndigo, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AgreementCheckbox(
    label: String,
    checked: Boolean,
    error: String?,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = AuthIndigo,
                    uncheckedColor = AuthInputBorder,
                    checkmarkColor = androidx.compose.ui.graphics.Color.White,
                ),
            )
            Text(
                text = label,
                color = if (error != null) AuthDanger else AuthTextSecondary,
                fontSize = 13.sp,
            )
        }
        if (error != null) {
            Text(
                text = error,
                color = AuthDanger,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 48.dp),
            )
        }
    }
}
