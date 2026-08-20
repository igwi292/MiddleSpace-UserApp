package com.middlespace.admin.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.middlespace.admin.BuildConfig

private val BgGray = Color(0xFFF9FAFB)
private val TextPrimary = Color(0xFF111827)
private val TextSecondary = Color(0xFF374151)
private val TextMuted = Color(0xFF6B7280)
private val InputBorder = Color(0xFFD1D5DB)
private val Indigo = Color(0xFF4F46E5)
private val Danger = Color(0xFFEF4444)
private val DangerSoft = Color(0xFFFEE2E2)

@Composable
fun SettingsScreen(
    onNavigateToProfile: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is SettingsEvent.ShowSnackbar) {
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BgGray,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "설정",
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
            )

            AccountSection(onNavigateToProfile = onNavigateToProfile)

            NotificationSection(
                arAnchorEnabled = state.arAnchorEnabled,
                guestbookEnabled = state.guestbookEnabled,
                onArAnchorChange = viewModel::setArAnchorEnabled,
                onGuestbookChange = viewModel::setGuestbookEnabled,
            )

            AppInfoSection()

            OtherSection(
                onLogout = onLogout,
                onRequestDelete = { showDeleteDialog = true },
            )

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            deleting = state.deletingAccount,
            onDismiss = { if (!state.deletingAccount) showDeleteDialog = false },
            onConfirm = { viewModel.deleteAccount() },
        )
    }
}

// ---------------------------------------------------------------------------
// Section: 계정 관리
// ---------------------------------------------------------------------------

@Composable
private fun AccountSection(onNavigateToProfile: () -> Unit) {
    SectionCard {
        SectionHeader(title = "계정 관리")
        NavRow(
            label = "프로필 편집",
            description = "닉네임, 이메일, 연락처, 사업자 정보",
            onClick = onNavigateToProfile,
        )
        RowDivider()
        // 비밀번호 변경 UI는 프로필 화면 안에 있으므로 동일 경로로 이동
        NavRow(
            label = "비밀번호 변경",
            description = "프로필 화면에서 진행합니다",
            onClick = onNavigateToProfile,
        )
    }
}

// ---------------------------------------------------------------------------
// Section: 알림 설정
// ---------------------------------------------------------------------------

@Composable
private fun NotificationSection(
    arAnchorEnabled: Boolean,
    guestbookEnabled: Boolean,
    onArAnchorChange: (Boolean) -> Unit,
    onGuestbookChange: (Boolean) -> Unit,
) {
    SectionCard {
        SectionHeader(title = "알림 설정")
        ToggleRow(
            label = "AR 앵커 알림",
            description = "새 AR 앵커가 등록되면 푸시로 알려드립니다",
            checked = arAnchorEnabled,
            onCheckedChange = onArAnchorChange,
        )
        RowDivider()
        ToggleRow(
            label = "방명록 알림",
            description = "방문자가 방명록을 남기면 알림을 받습니다",
            checked = guestbookEnabled,
            onCheckedChange = onGuestbookChange,
        )
    }
}

// ---------------------------------------------------------------------------
// Section: 앱 정보
// ---------------------------------------------------------------------------

@Composable
private fun AppInfoSection() {
    SectionCard {
        SectionHeader(title = "앱 정보")
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("앱 버전", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Text(BuildConfig.VERSION_NAME, color = TextMuted, fontSize = 13.sp)
        }
    }
}

// ---------------------------------------------------------------------------
// Section: 기타 (로그아웃 / 탈퇴)
// ---------------------------------------------------------------------------

@Composable
private fun OtherSection(
    onLogout: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    SectionCard {
        SectionHeader(title = "기타")
        Button(
            onClick = onLogout,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Indigo),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("로그아웃", fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Danger, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "위험 구역",
                color = Danger,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "계정을 탈퇴하면 매장, 기록, 신고 등 모든 데이터가 삭제되며 복구할 수 없습니다.",
                color = TextSecondary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onRequestDelete,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("계정 탈퇴", color = Danger, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun DeleteAccountDialog(
    deleting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var confirmText by rememberSaveable { mutableStateOf("") }
    val requiredPhrase = "탈퇴합니다"
    val canConfirm = confirmText == requiredPhrase && !deleting

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = !deleting,
            dismissOnClickOutside = !deleting,
        ),
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Danger, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("계정 탈퇴", color = Danger, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "탈퇴 시 모든 데이터가 삭제되며 복구할 수 없습니다.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "계속하려면 아래에 '탈퇴합니다'를 정확히 입력해주세요.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(requiredPhrase, color = TextMuted) },
                    singleLine = true,
                    enabled = !deleting,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Danger,
                        unfocusedBorderColor = InputBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = Danger,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                    ),
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !deleting,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("취소", fontSize = 14.sp) }

                    Button(
                        onClick = onConfirm,
                        enabled = canConfirm,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Danger,
                            disabledContainerColor = DangerSoft,
                            disabledContentColor = Danger.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (deleting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("탈퇴하기", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Reusable pieces
// ---------------------------------------------------------------------------

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp), content = content)
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        color = TextPrimary,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun NavRow(
    label: String,
    description: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (description != null) {
                Spacer(Modifier.height(2.dp))
                Text(description, color = TextMuted, fontSize = 12.sp)
            }
        }
        Text("›", color = TextMuted, fontSize = 20.sp)
    }
}

@Composable
private fun ToggleRow(
    label: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (description != null) {
                Spacer(Modifier.height(2.dp))
                Text(description, color = TextMuted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Indigo,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFCBD5E1),
                uncheckedBorderColor = Color(0xFFCBD5E1),
            ),
        )
    }
}

@Composable
private fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFFE5E7EB)),
    )
}
