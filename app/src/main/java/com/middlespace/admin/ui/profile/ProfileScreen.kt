package com.middlespace.admin.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.middlespace.admin.data.model.UserProfile

private val BgGray = Color(0xFFF9FAFB)
private val TextPrimary = Color(0xFF111827)
private val TextSecondary = Color(0xFF374151)
private val TextMuted = Color(0xFF6B7280)
private val InputBorder = Color(0xFFD1D5DB)
private val Indigo = Color(0xFF4F46E5)
private val Danger = Color(0xFFEF4444)
private val DangerSoft = Color(0xFFFEE2E2)
private val SuccessGreen = Color(0xFF16A34A)
private val SuccessGreenSoft = Color(0xFFDCFCE7)

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    // Danger-zone confirmation modal state lives in the composable so the
    // ViewModel doesn't have to know about UI concerns like "modal is open".
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is ProfileEvent.ShowSnackbar) {
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BgGray,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when (state.phase) {
            ProfilePhase.Loading -> CenteredMessage("불러오는 중...", Modifier.padding(padding))
            ProfilePhase.Error -> ErrorBlock(
                message = state.errorMessage ?: "오류가 발생했습니다.",
                onRetry = viewModel::load,
                modifier = Modifier.padding(padding),
            )
            ProfilePhase.Loaded -> state.profile?.let { profile ->
                LoadedContent(
                    state = state,
                    profile = profile,
                    onStartBasicEdit = viewModel::startBasicEdit,
                    onCancelBasicEdit = viewModel::cancelBasicEdit,
                    onBasicEmailChange = viewModel::onBasicEmailChange,
                    onBasicPhoneChange = viewModel::onBasicPhoneChange,
                    onSaveBasic = viewModel::saveBasicEdit,
                    onStartBusinessEdit = viewModel::startBusinessEdit,
                    onCancelBusinessEdit = viewModel::cancelBusinessEdit,
                    onBusinessNameChange = viewModel::onBusinessNameChange,
                    onBusinessNumberChange = viewModel::onBusinessNumberChange,
                    onSaveBusiness = viewModel::saveBusinessEdit,
                    onPasswordCurrent = viewModel::onPasswordCurrentChange,
                    onPasswordNext = viewModel::onPasswordNextChange,
                    onPasswordConfirm = viewModel::onPasswordConfirmChange,
                    onSubmitPassword = viewModel::submitPasswordChange,
                    onRequestDelete = { showDeleteDialog = true },
                    modifier = Modifier.padding(padding),
                )
            }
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
// Loaded content
// ---------------------------------------------------------------------------

@Composable
private fun LoadedContent(
    state: ProfileUiState,
    profile: UserProfile,
    onStartBasicEdit: () -> Unit,
    onCancelBasicEdit: () -> Unit,
    onBasicEmailChange: (String) -> Unit,
    onBasicPhoneChange: (String) -> Unit,
    onSaveBasic: () -> Unit,
    onStartBusinessEdit: () -> Unit,
    onCancelBusinessEdit: () -> Unit,
    onBusinessNameChange: (String) -> Unit,
    onBusinessNumberChange: (String) -> Unit,
    onSaveBusiness: () -> Unit,
    onPasswordCurrent: (String) -> Unit,
    onPasswordNext: (String) -> Unit,
    onPasswordConfirm: (String) -> Unit,
    onSubmitPassword: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "프로필",
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )

        BasicInfoCard(
            profile = profile,
            draft = state.basicDraft,
            saving = state.savingBasic,
            onStartEdit = onStartBasicEdit,
            onCancel = onCancelBasicEdit,
            onEmailChange = onBasicEmailChange,
            onPhoneChange = onBasicPhoneChange,
            onSave = onSaveBasic,
        )

        BusinessInfoCard(
            profile = profile,
            draft = state.businessDraft,
            saving = state.savingBusiness,
            onStartEdit = onStartBusinessEdit,
            onCancel = onCancelBusinessEdit,
            onNameChange = onBusinessNameChange,
            onNumberChange = onBusinessNumberChange,
            onSave = onSaveBusiness,
        )

        PasswordChangeCard(
            draft = state.passwordDraft,
            changing = state.changingPassword,
            errorMessage = state.passwordError,
            success = state.passwordSuccess,
            onCurrent = onPasswordCurrent,
            onNext = onPasswordNext,
            onConfirm = onPasswordConfirm,
            onSubmit = onSubmitPassword,
        )

        DangerZoneCard(onRequestDelete = onRequestDelete)

        Spacer(Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------------------
// Section: Basic info
// ---------------------------------------------------------------------------

@Composable
private fun BasicInfoCard(
    profile: UserProfile,
    draft: BasicDraft?,
    saving: Boolean,
    onStartEdit: () -> Unit,
    onCancel: () -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    SectionCard {
        SectionHeader(
            title = "기본 정보",
            trailing = {
                if (draft == null) {
                    TextButton(onClick = onStartEdit) {
                        Text("수정하기", color = Indigo, fontSize = 13.sp)
                    }
                }
            },
        )

        ReadonlyRow("닉네임", profile.nickname.ifBlank { "-" })

        if (draft == null) {
            ReadonlyRow("이메일", profile.email.ifBlank { "-" })
            ReadonlyRow("연락처", profile.phone.ifBlank { "-" })
        } else {
            LabeledField("이메일") {
                OutlinedTextField(
                    value = draft.email,
                    onValueChange = onEmailChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !saving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(8.dp),
                    colors = tailwindFieldColors(),
                )
            }
            LabeledField("연락처") {
                OutlinedTextField(
                    value = draft.phone,
                    onValueChange = onPhoneChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !saving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(8.dp),
                    colors = tailwindFieldColors(),
                )
            }
            Spacer(Modifier.height(4.dp))
            EditActionRow(saving = saving, onCancel = onCancel, onSave = onSave)
        }
    }
}

// ---------------------------------------------------------------------------
// Section: Business info
// ---------------------------------------------------------------------------

@Composable
private fun BusinessInfoCard(
    profile: UserProfile,
    draft: BusinessDraft?,
    saving: Boolean,
    onStartEdit: () -> Unit,
    onCancel: () -> Unit,
    onNameChange: (String) -> Unit,
    onNumberChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    val owner = profile.ownerProfile
    val hasOwner = owner != null

    SectionCard {
        SectionHeader(
            title = "사업자 정보",
            trailing = {
                if (draft == null) {
                    TextButton(onClick = onStartEdit) {
                        Text(
                            text = if (hasOwner) "수정하기" else "입력하기",
                            color = Indigo,
                            fontSize = 13.sp,
                        )
                    }
                }
            },
        )

        if (draft == null) {
            if (!hasOwner) {
                // spec §8.12 "owner_profile === null이면 미입력 표시"
                Text(
                    text = "사업자 정보가 아직 입력되지 않았습니다.",
                    color = TextMuted,
                    fontSize = 13.sp,
                )
            } else {
                ReadonlyRow("상호명", owner!!.businessName.ifBlank { "-" })
                ReadonlyRow("사업자번호", owner.businessRegistrationNumber.ifBlank { "-" })
            }
        } else {
            LabeledField("상호명") {
                OutlinedTextField(
                    value = draft.businessName,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !saving,
                    shape = RoundedCornerShape(8.dp),
                    colors = tailwindFieldColors(),
                )
            }
            LabeledField("사업자번호") {
                OutlinedTextField(
                    value = draft.businessRegistrationNumber,
                    onValueChange = onNumberChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !saving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    colors = tailwindFieldColors(),
                )
            }
            Spacer(Modifier.height(4.dp))
            EditActionRow(saving = saving, onCancel = onCancel, onSave = onSave)
        }
    }
}

// ---------------------------------------------------------------------------
// Section: Password change
// ---------------------------------------------------------------------------

@Composable
private fun PasswordChangeCard(
    draft: PasswordDraft,
    changing: Boolean,
    errorMessage: String?,
    success: Boolean,
    onCurrent: (String) -> Unit,
    onNext: (String) -> Unit,
    onConfirm: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    SectionCard {
        SectionHeader(title = "비밀번호 변경")

        if (success) {
            SuccessBanner("비밀번호가 성공적으로 변경되었습니다.")
            Spacer(Modifier.height(12.dp))
        }

        LabeledField("현재 비밀번호") {
            OutlinedTextField(
                value = draft.current,
                onValueChange = onCurrent,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !changing,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(8.dp),
                colors = tailwindFieldColors(),
            )
        }
        LabeledField("새 비밀번호") {
            OutlinedTextField(
                value = draft.next,
                onValueChange = onNext,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !changing,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(8.dp),
                colors = tailwindFieldColors(),
            )
        }
        LabeledField("새 비밀번호 확인") {
            OutlinedTextField(
                value = draft.confirm,
                onValueChange = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !changing,
                visualTransformation = PasswordVisualTransformation(),
                isError = errorMessage != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(8.dp),
                colors = tailwindFieldColors(),
            )
        }

        if (errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Text(errorMessage, color = Danger, fontSize = 12.sp)
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onSubmit,
            enabled = !changing,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Indigo),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (changing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            } else {
                Text("비밀번호 변경", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun SuccessBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(SuccessGreenSoft)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("✓", color = SuccessGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Text(message, color = SuccessGreen, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------------------------------------------------------------------------
// Section: Danger zone
// ---------------------------------------------------------------------------

@Composable
private fun DangerZoneCard(onRequestDelete: () -> Unit) {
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
    // spec §8.12: 확인 문구 "탈퇴합니다" 정확히 입력해야 버튼 활성화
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
                    colors = tailwindFieldColors(),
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
// Small building blocks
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
private fun SectionHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
private fun ReadonlyRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            color = TextMuted,
            fontSize = 13.sp,
            modifier = Modifier.width(88.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LabeledField(label: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun EditActionRow(
    saving: Boolean,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onCancel,
            enabled = !saving,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f),
        ) { Text("취소", fontSize = 14.sp) }

        Button(
            onClick = onSave,
            enabled = !saving,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Indigo),
            modifier = Modifier.weight(1f),
        ) {
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            } else {
                Text("저장", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun tailwindFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Indigo,
    unfocusedBorderColor = InputBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = Indigo,
    errorBorderColor = Danger,
    errorCursorColor = Danger,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
)

// ---------------------------------------------------------------------------
// Loading / error helpers
// ---------------------------------------------------------------------------

@Composable
private fun CenteredMessage(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = TextMuted, fontSize = 14.sp)
    }
}

@Composable
private fun ErrorBlock(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, color = Danger, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRetry) {
                Text("다시 시도", color = Indigo, fontSize = 13.sp)
            }
        }
    }
}

