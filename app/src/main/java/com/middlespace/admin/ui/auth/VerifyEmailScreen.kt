package com.middlespace.admin.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun VerifyEmailScreen(
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VerifyEmailViewModel = viewModel(factory = VerifyEmailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    AuthScaffold {
        AuthCard(modifier = modifier) {
            when (state.phase) {
                VerifyEmailPhase.Loading -> LoadingView()
                VerifyEmailPhase.Success -> ResultView(
                    iconChar = "✓",
                    iconColor = AuthSuccess,
                    iconBg = AuthSuccessSoft,
                    title = "이메일 인증 완료",
                    body = "이제 로그인하실 수 있습니다.",
                    onNavigateToLogin = onNavigateToLogin,
                )
                VerifyEmailPhase.Error -> ResultView(
                    iconChar = "✕",
                    iconColor = AuthDanger,
                    iconBg = Color(0xFFFEE2E2),
                    title = "이메일 인증 실패",
                    body = "링크가 만료되었거나 유효하지 않습니다. 새 인증 메일을 요청해주세요.",
                    onNavigateToLogin = onNavigateToLogin,
                )
                VerifyEmailPhase.Missing -> ResultView(
                    iconChar = "!",
                    iconColor = AuthWarning,
                    iconBg = AuthWarningSoft,
                    title = "유효한 링크가 아닙니다",
                    body = "이메일로 받은 인증 링크를 다시 눌러주세요.",
                    onNavigateToLogin = onNavigateToLogin,
                )
            }
        }
    }
}

@Composable
private fun LoadingView() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(36.dp),
            color = AuthIndigo,
            strokeWidth = 3.dp,
        )
        Spacer(Modifier.height(16.dp))
        Text("인증 처리 중...", color = AuthTextMuted, fontSize = 14.sp)
    }
}

@Composable
private fun ResultView(
    iconChar: String,
    iconColor: Color,
    iconBg: Color,
    title: String,
    body: String,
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
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(iconChar, color = iconColor, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = AuthTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(body, color = AuthTextSecondary, fontSize = 13.sp)

        Spacer(Modifier.height(24.dp))
        AuthPrimaryButton(text = "로그인하기", onClick = onNavigateToLogin)
    }
}
