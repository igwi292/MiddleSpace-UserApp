package com.middlespace.admin.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ForgotPasswordScreen(
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ForgotPasswordViewModel = viewModel(factory = ForgotPasswordViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    AuthScaffold {
        AuthCard(modifier = modifier) {
            if (state.sentTo == null) {
                InputView(
                    email = state.email,
                    isSubmitting = state.isSubmitting,
                    errorMessage = state.errorMessage,
                    onEmailChange = viewModel::onEmailChange,
                    onSubmit = viewModel::submit,
                    onNavigateToLogin = onNavigateToLogin,
                )
            } else {
                SentView(
                    email = state.sentTo!!,
                    onTryAnother = viewModel::resetToInput,
                    onNavigateToLogin = onNavigateToLogin,
                )
            }
        }
    }
}

@Composable
private fun InputView(
    email: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onEmailChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("비밀번호 재설정", color = AuthTextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            "가입하신 이메일 주소를 입력해주세요. 재설정 링크를 보내드립니다.",
            color = AuthTextMuted,
            fontSize = 13.sp,
        )

        Spacer(Modifier.height(20.dp))

        AuthLabeledField("이메일", errorText = errorMessage) {
            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !isSubmitting,
                isError = errorMessage != null,
                placeholder = { Text("you@example.com", color = AuthTextMuted) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                shape = RoundedCornerShape(8.dp),
                colors = authFieldColors(),
            )
        }

        Spacer(Modifier.height(20.dp))

        AuthPrimaryButton(
            text = "재설정 링크 보내기",
            onClick = onSubmit,
            enabled = email.isNotBlank(),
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
private fun SentView(
    email: String,
    onTryAnother: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(AuthSuccessSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text("✉", color = AuthSuccess, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "이메일을 확인해주세요",
            color = AuthTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "$email 로 재설정 링크를 보냈습니다.",
            color = AuthTextSecondary,
            fontSize = 13.sp,
        )
        Text(
            text = "메일이 오지 않으면 스팸함을 확인해주세요.",
            color = AuthTextMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp),
        )

        Spacer(Modifier.height(24.dp))

        AuthPrimaryButton(
            text = "로그인 페이지로",
            onClick = onNavigateToLogin,
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onTryAnother, modifier = Modifier.fillMaxWidth()) {
            Text("다른 이메일로 다시 요청", color = AuthIndigo, fontSize = 13.sp)
        }
    }
}
