package com.middlespace.admin.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ResetPasswordScreen(
    onResetSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ResetPasswordViewModel = viewModel(factory = ResetPasswordViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is ResetPasswordEvent.Success) onResetSuccess()
        }
    }

    AuthScaffold {
        AuthCard(modifier = modifier) {
            if (state.missingToken) {
                MissingTokenView(onNavigateToLogin = onNavigateToLogin)
            } else {
                FormView(
                    password = state.password,
                    passwordConfirm = state.passwordConfirm,
                    isSubmitting = state.isSubmitting,
                    errorMessage = state.errorMessage,
                    onPasswordChange = viewModel::onPasswordChange,
                    onPasswordConfirmChange = viewModel::onPasswordConfirmChange,
                    onSubmit = viewModel::submit,
                    onNavigateToLogin = onNavigateToLogin,
                )
            }
        }
    }
}

@Composable
private fun FormView(
    password: String,
    passwordConfirm: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onPasswordChange: (String) -> Unit,
    onPasswordConfirmChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("새 비밀번호 설정", color = AuthTextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("새로운 비밀번호를 입력해주세요.", color = AuthTextMuted, fontSize = 13.sp)

        Spacer(Modifier.height(20.dp))

        AuthLabeledField("새 비밀번호") {
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !isSubmitting,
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

        AuthLabeledField("새 비밀번호 확인", errorText = errorMessage) {
            OutlinedTextField(
                value = passwordConfirm,
                onValueChange = onPasswordConfirmChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !isSubmitting,
                isError = errorMessage != null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                shape = RoundedCornerShape(8.dp),
                colors = authFieldColors(),
            )
        }

        Spacer(Modifier.height(20.dp))

        AuthPrimaryButton(
            text = "비밀번호 재설정",
            onClick = onSubmit,
            enabled = password.isNotBlank() && passwordConfirm.isNotBlank(),
            loading = isSubmitting,
        )

        Spacer(Modifier.height(8.dp))

        TextButton(
            onClick = onNavigateToLogin,
            enabled = !isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("로그인으로 돌아가기", color = AuthIndigo, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MissingTokenView(onNavigateToLogin: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(AuthWarningSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text("!", color = AuthWarning, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "유효한 링크가 아닙니다",
            color = AuthTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "이메일로 받은 재설정 링크를 다시 눌러주세요.",
            color = AuthTextSecondary,
            fontSize = 13.sp,
        )

        Spacer(Modifier.height(24.dp))

        AuthPrimaryButton(text = "로그인 페이지로", onClick = onNavigateToLogin)
    }
}
