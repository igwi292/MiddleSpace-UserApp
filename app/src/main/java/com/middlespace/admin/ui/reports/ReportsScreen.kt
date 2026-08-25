package com.middlespace.admin.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.middlespace.admin.data.model.RecordStatus
import com.middlespace.admin.data.model.Report
import com.middlespace.admin.data.model.ReportStatus
import com.middlespace.admin.data.repository.ReportFilter
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BgGray = Color(0xFFF7F0E6)
private val CardBorder = Color(0xFFE1D4C5)
private val TextPrimary = Color(0xFF2B211C)
private val TextSecondary = Color(0xFF6E5B50)
private val TextMuted = Color(0xFF806E63)
private val Indigo = Color(0xFF8C5A3C)
private val Danger = Color(0xFFE88361)
private val Success = Color(0xFF397C68)

@Composable
fun ReportsScreen(
    modifier: Modifier = Modifier,
    viewModel: ReportsViewModel = viewModel(factory = ReportsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Confirmation for delete lives in the composable per spec §8.11
    // ("window.confirm 확인"). Keeps the ViewModel free of UI concerns.
    var pendingDelete by remember { mutableStateOf<Report?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is ReportsEvent.ShowSnackbar) {
                snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BgGray,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Header()
            FilterRow(selected = state.filter, onSelect = viewModel::selectFilter)

            when (state.phase) {
                ReportsPhase.Loading -> CenteredMessage("불러오는 중...")
                ReportsPhase.Error -> ErrorBlock(
                    message = state.errorMessage ?: "오류가 발생했습니다.",
                    onRetry = viewModel::load,
                )
                ReportsPhase.Loaded -> {
                    if (state.reports.isEmpty()) {
                        CenteredMessage("표시할 신고가 없습니다.")
                    } else {
                        ReportsList(
                            reports = state.reports,
                            processingId = state.processingId,
                            onHide = viewModel::hideReportedMemory,
                            onRequestDelete = { pendingDelete = it },
                            onDismiss = viewModel::dismissReport,
                            onResolve = viewModel::resolveReport,
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("메모를 삭제하시겠습니까?", fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "삭제된 메모는 복구할 수 없으며, 삭제 후 해당 신고는 처리완료로 변경됩니다.",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteReportedMemory(target)
                    pendingDelete = null
                }) { Text("삭제", color = Danger, fontWeight = FontWeight.Medium) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("취소", color = TextMuted)
                }
            },
        )
    }
}

// ---------------------------------------------------------------------------
// Header + filters
// ---------------------------------------------------------------------------

@Composable
private fun Header() {
    Column(modifier = Modifier.padding(20.dp)) {
        Text(
            "신고 관리",
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "방문자가 접수한 신고를 검토하고 처리합니다.",
            color = TextMuted,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun FilterRow(
    selected: ReportFilter,
    onSelect: (ReportFilter) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        items(ReportFilter.entries.toList(), key = { it.name }) { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = { Text(filter.label, fontSize = 13.sp) },
                shape = RoundedCornerShape(999.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White,
                    labelColor = TextSecondary,
                    selectedContainerColor = Indigo,
                    selectedLabelColor = Color.White,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = filter == selected,
                    borderColor = CardBorder,
                    selectedBorderColor = Indigo,
                ),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// List + cards
// ---------------------------------------------------------------------------

@Composable
private fun ReportsList(
    reports: List<Report>,
    processingId: Int?,
    onHide: (Report) -> Unit,
    onRequestDelete: (Report) -> Unit,
    onDismiss: (Report) -> Unit,
    onResolve: (Report) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(reports, key = { it.id }) { report ->
            ReportCard(
                report = report,
                thisProcessing = processingId == report.id,
                globallyLocked = processingId != null,
                onHide = { onHide(report) },
                onDelete = { onRequestDelete(report) },
                onDismiss = { onDismiss(report) },
                onResolve = { onResolve(report) },
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportCard(
    report: Report,
    thisProcessing: Boolean,
    globallyLocked: Boolean,
    onHide: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onResolve: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Row 1: store name + report status
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = report.recordStoreName.ifBlank { "-" },
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ReportStatusBadge(status = report.status)
            }

            Spacer(Modifier.height(6.dp))

            // Reason
            Text(
                text = report.reason.ifBlank { "(신고 사유 없음)" },
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(Modifier.height(6.dp))

            // Memory content (truncated) + inline current-status marker
            Text(
                text = "메모: ${report.recordContent}",
                color = TextSecondary,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                RecordStatusChip(status = report.recordStatus)
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatDateTime(report.createdAt),
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            }

            // Actions only for pending reports.
            if (report.status == ReportStatus.PENDING) {
                Spacer(Modifier.height(12.dp))
                if (thisProcessing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = Indigo,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("처리 중...", color = TextMuted, fontSize = 12.sp)
                    }
                } else {
                    // spec §8.11: 메모가 이미 삭제/숨김이면 해당 액션 버튼 숨김
                    val isDeleted = report.recordStatus == RecordStatus.DELETED
                    val isHidden = report.recordStatus == RecordStatus.HIDDEN
                    val canHide = !isDeleted && !isHidden
                    val canDelete = !isDeleted

                    // 메모 조치가 필요 없다고 판단하면 [처리완료], 신고 자체를
                    // 부적절하다고 보면 [반려]. 나머지는 메모까지 손대는 2단계 액션.
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SmallAction(
                            label = "처리완료",
                            accent = Success,
                            enabled = !globallyLocked,
                            onClick = onResolve,
                        )
                        SmallAction(
                            label = "반려",
                            accent = Indigo,
                            enabled = !globallyLocked,
                            onClick = onDismiss,
                        )
                        if (canHide) {
                            SmallAction(
                                label = "메모 숨김",
                                accent = TextSecondary,
                                enabled = !globallyLocked,
                                onClick = onHide,
                            )
                        }
                        if (canDelete) {
                            SmallAction(
                                label = "메모 삭제",
                                accent = Danger,
                                enabled = !globallyLocked,
                                onClick = onDelete,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallAction(
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(6.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(label, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------------------------------------------------------------------------
// Badges
// ---------------------------------------------------------------------------

private data class BadgeColors(val bg: Color, val fg: Color)

private fun reportBadgeColors(status: ReportStatus): BadgeColors = when (status) {
    ReportStatus.PENDING   -> BadgeColors(Color(0xFFF2D7B6), Color(0xFF8C5A3C))
    ReportStatus.RESOLVED  -> BadgeColors(Color(0xFFDDEBE5), Color(0xFF397C68))
    ReportStatus.DISMISSED -> BadgeColors(Color(0xFFF2E7DA), Color(0xFF2B211C))
}

private fun reportStatusLabel(status: ReportStatus): String = when (status) {
    ReportStatus.PENDING   -> "대기"
    ReportStatus.RESOLVED  -> "처리완료"
    ReportStatus.DISMISSED -> "반려"
}

@Composable
private fun ReportStatusBadge(status: ReportStatus) {
    val (bg, fg) = reportBadgeColors(status)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(reportStatusLabel(status), color = fg, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

/** Smaller marker showing the underlying memory's current state so the
 *  operator understands why some action buttons are missing. */
@Composable
private fun RecordStatusChip(status: RecordStatus) {
    val label = when (status) {
        RecordStatus.PENDING  -> "메모: 대기"
        RecordStatus.APPROVED -> "메모: 승인"
        RecordStatus.HIDDEN   -> "메모: 숨김"
        RecordStatus.REJECTED -> "메모: 거절"
        RecordStatus.DELETED  -> "메모: 삭제"
    }
    Text(label, color = TextMuted, fontSize = 11.sp)
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

@Composable
private fun CenteredMessage(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = TextMuted, fontSize = 14.sp)
    }
}

@Composable
private fun ErrorBlock(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, color = Danger, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRetry) {
                Text("다시 시도", color = Indigo, fontSize = 13.sp)
            }
        }
    }
}

private val DateTimeFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.KOREAN)

private fun formatDateTime(iso: String?): String {
    if (iso.isNullOrBlank()) return "-"
    return runCatching {
        OffsetDateTime.parse(iso).format(DateTimeFormat)
    }.getOrElse { "-" }
}
