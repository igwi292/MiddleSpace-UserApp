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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun EmailVerifySentScreen(
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EmailVerifySentViewModel = viewModel(factory = EmailVerifySentViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    AuthScaffold {
        AuthCard(modifier = modifier) {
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
                    "인증 메일이 발송되었습니다",
                    color = AuthTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))

                val email = state.email
                Text(
                    text = if (!email.isNullOrBlank())
                        "$email 로 인증 링크를 보냈습니다."
                    else "가입하신 이메일 주소로 인증 링크를 보냈습니다.",
                    color = AuthTextSecondary,
                    fontSize = 13.sp,
                )
                Text(
                    text = "메일이 도착하지 않았다면 스팸함을 확인해주세요.",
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

                OutlinedButton(
                    onClick = viewModel::resend,
                    enabled = state.resendPhase != ResendPhase.Sending && !email.isNullOrBlank(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        when (state.resendPhase) {
                            ResendPhase.Sending -> "발송 중..."
                            else -> "인증 메일 다시 받기"
                        },
                        color = AuthIndigo,
                        fontSize = 13.sp,
                    )
                }

                // Inline feedback for the resend action — kept close to the
                // button so users don't miss it.
                val feedback: Pair<String, androidx.compose.ui.graphics.Color>? = when (state.resendPhase) {
                    ResendPhase.Sent -> "인증 메일이 다시 발송되었습니다." to AuthSuccess
                    ResendPhase.Failed -> "재발송에 실패했습니다. 잠시 후 다시 시도해주세요." to AuthDanger
                    else -> null
                }
                if (feedback != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(feedback.first, color = feedback.second, fontSize = 12.sp)
                }
            }
        }
    }
}

