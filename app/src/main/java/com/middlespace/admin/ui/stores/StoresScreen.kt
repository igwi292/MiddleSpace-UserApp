package com.middlespace.admin.ui.stores

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.middlespace.admin.data.model.CreateStoreRequest
import com.middlespace.admin.data.model.Store
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Tailwind-derived tokens; kept local to avoid pulling in a theme file yet.
private val BgGray = Color(0xFFF9FAFB)
private val CardBorder = Color(0xFFF3F4F6)
private val TextPrimary = Color(0xFF111827)
private val TextSecondary = Color(0xFF374151)
private val TextMuted = Color(0xFF6B7280)
private val InputBorder = Color(0xFFD1D5DB)
private val Indigo = Color(0xFF4F46E5)
private val IndigoSoft = Color(0xFFEEF2FF)
private val Danger = Color(0xFFEF4444)
private val GraySwitchTrack = Color(0xFFD1D5DB)

@Composable
fun StoresScreen(
    modifier: Modifier = Modifier,
    viewModel: StoresViewModel = viewModel(factory = StoresViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    // Modal visibility lives in the composable — the ViewModel only knows
    // about the network side (creating flag + create() call).
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is StoresEvent.ShowSnackbar) {
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BgGray,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state.phase) {
                StoresPhase.Loading -> CenteredMessage("불러오는 중...")
                StoresPhase.Empty -> EmptyState(onCreate = { showCreateDialog = true })
                StoresPhase.Error -> ErrorState(
                    message = state.errorMessage ?: "오류가 발생했습니다.",
                    onRetry = viewModel::load,
                )
                StoresPhase.Loaded -> state.store?.let { store ->
                    LoadedContent(
                        state = state,
                        store = store,
                        onStartEdit = viewModel::startEdit,
                        onCancelEdit = viewModel::cancelEdit,
                        onSaveEdit = viewModel::saveEdit,
                        onDraftName = viewModel::onDraftNameChange,
                        onDraftLocation = viewModel::onDraftLocationChange,
                        onDraftDescription = viewModel::onDraftDescriptionChange,
                        onToggleActive = viewModel::toggleActive,
                        onToggleRequireApproval = viewModel::toggleRequireApproval,
                        onCopy = { url ->
                            copyToClipboard(clipboard, url)
                            viewModel.notifyCopied(succeeded = true)
                        },
                        onDownloadQr = { url ->
                            val ok = enqueueDownload(context, url, store.slug)
                            if (ok) viewModel.notifyDownloadStarted()
                        },
                        onOpenPublicUrl = { url -> openUrl(context, url) },
                    )
                }
            }

            if (showCreateDialog) {
                CreateStoreDialog(
                    creating = state.creating,
                    onDismiss = { if (!state.creating) showCreateDialog = false },
                    onSubmit = { request ->
                        viewModel.create(request, onSuccess = { showCreateDialog = false })
                    },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Loaded layout
// ---------------------------------------------------------------------------

@Composable
private fun LoadedContent(
    state: StoresUiState,
    store: Store,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onDraftName: (String) -> Unit,
    onDraftLocation: (String) -> Unit,
    onDraftDescription: (String) -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onToggleRequireApproval: (Boolean) -> Unit,
    onCopy: (String) -> Unit,
    onDownloadQr: (String) -> Unit,
    onOpenPublicUrl: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "내 매장",
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )

        EditStoreCard(
            store = store,
            draft = state.draft,
            saving = state.savingEdit,
            onStartEdit = onStartEdit,
            onCancelEdit = onCancelEdit,
            onSaveEdit = onSaveEdit,
            onDraftName = onDraftName,
            onDraftLocation = onDraftLocation,
            onDraftDescription = onDraftDescription,
        )

        OperationSettingsCard(
            store = store,
            toggleInFlight = state.toggleInFlight,
            onToggleActive = onToggleActive,
            onToggleRequireApproval = onToggleRequireApproval,
        )

        MetaInfoCard(store = store)

        QrCard(
            store = store,
            onCopy = onCopy,
            onDownload = onDownloadQr,
            onOpenPublicUrl = onOpenPublicUrl,
        )
    }
}

// ---------------------------------------------------------------------------
// Edit card
// ---------------------------------------------------------------------------

@Composable
private fun EditStoreCard(
    store: Store,
    draft: EditDraft?,
    saving: Boolean,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onDraftName: (String) -> Unit,
    onDraftLocation: (String) -> Unit,
    onDraftDescription: (String) -> Unit,
) {
    val isEditing = draft != null
    val firstFieldFocus = remember { FocusRequester() }

    // spec §8.8 "편집 진입 시 firstInputRef.focus()"
    LaunchedEffect(isEditing) {
        if (isEditing) firstFieldFocus.requestFocus()
    }

    SectionCard {
        SectionHeader(
            title = "기본 정보",
            trailing = {
                if (!isEditing) {
                    TextButton(onClick = onStartEdit) {
                        Text("수정하기", color = Indigo, fontSize = 13.sp)
                    }
                }
            },
        )

        if (draft == null) {
            ReadonlyRow(label = "매장명", value = store.name.ifBlank { "-" })
            ReadonlyRow(label = "위치", value = store.location.ifBlank { "-" })
            ReadonlyRow(label = "매장 소개", value = store.description.ifBlank { "-" })
        } else {
            LabeledField("매장명") {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = onDraftName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(firstFieldFocus),
                    singleLine = true,
                    enabled = !saving,
                    shape = RoundedCornerShape(8.dp),
                    colors = tailwindFieldColors(),
                )
            }
            LabeledField("위치") {
                OutlinedTextField(
                    value = draft.location,
                    onValueChange = onDraftLocation,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !saving,
                    shape = RoundedCornerShape(8.dp),
                    colors = tailwindFieldColors(),
                )
            }
            LabeledField("매장 소개") {
                OutlinedTextField(
                    value = draft.description,
                    onValueChange = onDraftDescription,
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    enabled = !saving,
                    shape = RoundedCornerShape(8.dp),
                    colors = tailwindFieldColors(),
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onCancelEdit,
                    enabled = !saving,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f),
                ) { Text("취소", fontSize = 14.sp) }

                Button(
                    onClick = onSaveEdit,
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
    }
}

// ---------------------------------------------------------------------------
// Operation switches
// ---------------------------------------------------------------------------

@Composable
private fun OperationSettingsCard(
    store: Store,
    toggleInFlight: ToggleKind?,
    onToggleActive: (Boolean) -> Unit,
    onToggleRequireApproval: (Boolean) -> Unit,
) {
    SectionCard {
        SectionHeader(title = "운영 설정")

        SettingSwitchRow(
            title = "매장 공개",
            subtitle = "방문자에게 매장 페이지 노출 여부",
            checked = store.isActive,
            loading = toggleInFlight == ToggleKind.Active,
            enabled = toggleInFlight == null,
            onCheckedChange = onToggleActive,
        )
        SettingSwitchRow(
            title = "승인 후 공개",
            // spec §8.8: default true — reflect that when the field is absent
            subtitle = "방문자 기록을 승인해야 공개됩니다.",
            checked = store.requireApproval ?: true,
            loading = toggleInFlight == ToggleKind.RequireApproval,
            enabled = toggleInFlight == null,
            onCheckedChange = onToggleRequireApproval,
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    loading: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextMuted, fontSize = 12.sp)
        }
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(18.dp)
                    .padding(end = 8.dp),
                color = Indigo,
                strokeWidth = 2.dp,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Indigo,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = GraySwitchTrack,
                uncheckedBorderColor = GraySwitchTrack,
            ),
        )
    }
}

// ---------------------------------------------------------------------------
// Meta card (read-only)
// ---------------------------------------------------------------------------

@Composable
private fun MetaInfoCard(store: Store) {
    SectionCard {
        SectionHeader(title = "매장 정보")
        ReadonlyRow(label = "사업자번호", value = store.businessNumber.ifBlank { "-" })
        ReadonlyRow(label = "등록일", value = formatDate(store.createdAt))
    }
}

// ---------------------------------------------------------------------------
// QR card
// ---------------------------------------------------------------------------

@Composable
private fun QrCard(
    store: Store,
    onCopy: (String) -> Unit,
    onDownload: (String) -> Unit,
    onOpenPublicUrl: (String) -> Unit,
) {
    SectionCard {
        SectionHeader(title = "QR 코드")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(160.dp) // w-40 h-40
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .border(1.dp, CardBorder, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (store.qrUrl.isNotBlank()) {
                    AsyncImage(
                        model = store.qrUrl,
                        contentDescription = "매장 QR 코드",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                    )
                } else {
                    Text("QR 없음", color = TextMuted, fontSize = 12.sp)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatBlock("스캔 수", "${store.qrScanCount ?: 0} 회")
                StatBlock("마지막 스캔", formatDateTime(store.qrLastScannedAt))
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val publicUrl = store.publicUrl
            OutlinedButton(
                onClick = { publicUrl?.let(onOpenPublicUrl) },
                enabled = !publicUrl.isNullOrBlank(),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f),
            ) { Text("방문자 화면", fontSize = 13.sp) }

            Button(
                onClick = { onDownload(store.qrUrl) },
                enabled = store.qrUrl.isNotBlank(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Indigo),
                modifier = Modifier.weight(1f),
            ) { Text("다운로드", fontSize = 13.sp) }
        }

        Spacer(Modifier.height(12.dp))

        CopyableUrlRow(
            label = "방문자 페이지 URL",
            url = store.publicUrl,
            onCopy = onCopy,
        )
        Spacer(Modifier.height(8.dp))
        CopyableUrlRow(
            label = "QR 리다이렉트 URL",
            url = store.qrRedirectUrl,
            onCopy = onCopy,
        )
    }
}

@Composable
private fun CopyableUrlRow(
    label: String,
    url: String?,
    onCopy: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(IndigoSoft)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = url?.takeIf { it.isNotBlank() } ?: "-",
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { url?.takeIf { it.isNotBlank() }?.let(onCopy) },
                enabled = !url.isNullOrBlank(),
            ) {
                Text("복사", color = Indigo, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
private fun StatBlock(label: String, value: String) {
    Column {
        Text(label, color = TextMuted, fontSize = 11.sp)
        Text(value, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun tailwindFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Indigo,
    unfocusedBorderColor = InputBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = Indigo,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
)

// ---------------------------------------------------------------------------
// Empty / loading / error
// ---------------------------------------------------------------------------

@Composable
private fun CenteredMessage(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = TextMuted, fontSize = 14.sp)
    }
}

@Composable
private fun EmptyState(onCreate: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(IndigoSoft),
                contentAlignment = Alignment.Center,
            ) { Text("🏪", fontSize = 24.sp) }
            Spacer(Modifier.height(12.dp))
            Text("등록된 매장이 없습니다.", color = TextPrimary, fontSize = 15.sp)
            Text(
                text = "매장을 등록하고 방문자 기록을 관리해보세요.",
                color = TextMuted,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onCreate,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Indigo),
            ) { Text("새 매장 등록", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }
    }
}

// ---------------------------------------------------------------------------
// Create-store modal
// ---------------------------------------------------------------------------

@Composable
private fun CreateStoreDialog(
    creating: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (CreateStoreRequest) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var businessNumber by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    // Validation is opt-in until the user first hits 등록하기 — spec §8.8
    // "클라이언트 검증 (필수 필드 trim)". Prevents red errors on the very
    // first render before the user has typed anything.
    var showValidation by rememberSaveable { mutableStateOf(false) }

    val nameError = if (showValidation && name.isBlank()) "매장명을 입력해주세요." else null
    val locationError = if (showValidation && location.isBlank()) "주소를 입력해주세요." else null

    val trySubmit: () -> Unit = {
        showValidation = true
        val n = name.trim()
        val l = location.trim()
        if (n.isNotEmpty() && l.isNotEmpty()) {
            onSubmit(
                CreateStoreRequest(
                    name = n,
                    location = l,
                    description = description.trim(),
                    businessNumber = businessNumber.trim(),
                )
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = !creating,
            dismissOnClickOutside = !creating,
        ),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("새 매장 등록", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("매장 정보를 입력해주세요.", color = TextMuted, fontSize = 12.sp)

                Spacer(Modifier.height(16.dp))

                DialogField(
                    label = "매장명 *",
                    value = name,
                    onValueChange = { name = it },
                    enabled = !creating,
                    errorText = nameError,
                    singleLine = true,
                )
                DialogField(
                    label = "주소 *",
                    value = location,
                    onValueChange = { location = it },
                    enabled = !creating,
                    errorText = locationError,
                    singleLine = true,
                )
                DialogField(
                    label = "사업자번호",
                    value = businessNumber,
                    onValueChange = { businessNumber = it },
                    enabled = !creating,
                    singleLine = true,
                )
                DialogField(
                    label = "매장 소개",
                    value = description,
                    onValueChange = { description = it },
                    enabled = !creating,
                    singleLine = false,
                    minHeightDp = 96,
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !creating,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text("취소", fontSize = 14.sp) }

                    Button(
                        onClick = trySubmit,
                        enabled = !creating,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (creating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("등록하기", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    errorText: String? = null,
    singleLine: Boolean = true,
    minHeightDp: Int = 0,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .let { if (minHeightDp > 0) it.height(minHeightDp.dp) else it },
            singleLine = singleLine,
            enabled = enabled,
            isError = errorText != null,
            shape = RoundedCornerShape(8.dp),
            colors = tailwindFieldColors(),
        )
        if (errorText != null) {
            Spacer(Modifier.height(4.dp))
            Text(errorText, color = Danger, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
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

// ---------------------------------------------------------------------------
// Platform helpers
// ---------------------------------------------------------------------------

private fun copyToClipboard(clipboard: ClipboardManager, text: String) {
    clipboard.setText(AnnotatedString(text))
}

private fun openUrl(context: Context, url: String) {
    if (url.isBlank()) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun enqueueDownload(context: Context, url: String, storeSlug: String): Boolean {
    if (url.isBlank()) return false
    val dm = ContextCompat.getSystemService(context, DownloadManager::class.java) ?: return false
    val req = DownloadManager.Request(Uri.parse(url))
        .setTitle("QR 코드")
        .setDescription(storeSlug)
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(
            Environment.DIRECTORY_DOWNLOADS,
            "qr-${storeSlug.ifBlank { "store" }}.png",
        )
    return runCatching { dm.enqueue(req) }.isSuccess
}

private fun formatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "-"
    return runCatching {
        OffsetDateTime.parse(iso)
            .format(DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.KOREAN))
    }.getOrElse { "-" }
}

private fun formatDateTime(iso: String?): String {
    if (iso.isNullOrBlank()) return "기록 없음"
    return runCatching {
        OffsetDateTime.parse(iso)
            .format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.KOREAN))
    }.getOrElse { "-" }
}
