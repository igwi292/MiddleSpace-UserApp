package com.middlespace.admin.ui.records

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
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
import com.middlespace.admin.data.model.StoreRecord
import com.middlespace.admin.data.repository.RecordFilter
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BgGray = Color(0xFFF9FAFB)
private val CardBorder = Color(0xFFF3F4F6)
private val TextPrimary = Color(0xFF111827)
private val TextSecondary = Color(0xFF374151)
private val TextMuted = Color(0xFF6B7280)
private val Indigo = Color(0xFF4F46E5)
private val Danger = Color(0xFFEF4444)

// spec §8.10: 신고된 행: bg-red-50/30 hover:bg-red-50/50
// bg-red-50 = #FEF2F2. /30 → alpha ≈ 0.3 over the card background.
private val ReportedRowTint = Color(0xFFFEF2F2).copy(alpha = 0.5f)

@Composable
fun RecordsScreen(
    modifier: Modifier = Modifier,
    viewModel: RecordsViewModel = viewModel(factory = RecordsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is RecordsEvent.ShowSnackbar) {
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
            FilterRow(
                selected = state.filter,
                onSelect = viewModel::selectFilter,
            )

            when (state.phase) {
                RecordsPhase.Loading -> CenteredMessage("불러오는 중...")
                RecordsPhase.Error -> ErrorBlock(
                    message = state.errorMessage ?: "오류가 발생했습니다.",
                    onRetry = viewModel::load,
                )
                RecordsPhase.Loaded -> {
                    if (state.records.isEmpty()) {
                        CenteredMessage("표시할 기록이 없습니다.")
                    } else {
                        RecordsList(
                            records = state.records,
                            actionInFlight = state.actionInFlight,
                            onApprove = viewModel::approve,
                            onHide = viewModel::hide,
                            onDelete = viewModel::delete,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Header / filters
// ---------------------------------------------------------------------------

@Composable
private fun Header() {
    Column(modifier = Modifier.padding(20.dp)) {
        Text(
            "기록 관리",
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "방문자 기록을 검토하고 승인/숨김/삭제 처리합니다.",
            color = TextMuted,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun FilterRow(
    selected: RecordFilter,
    onSelect: (RecordFilter) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        items(RecordFilter.entries.toList(), key = { it.name }) { filter ->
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
// List
// ---------------------------------------------------------------------------

@Composable
private fun RecordsList(
    records: List<StoreRecord>,
    actionInFlight: String?,
    onApprove: (String) -> Unit,
    onHide: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(records, key = { it.uuid }) { record ->
            RecordCard(
                record = record,
                actionInFlight = actionInFlight == record.uuid,
                enabled = actionInFlight == null,
                onApprove = { onApprove(record.uuid) },
                onHide = { onHide(record.uuid) },
                onDelete = { onDelete(record.uuid) },
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun RecordCard(
    record: StoreRecord,
    actionInFlight: Boolean,
    enabled: Boolean,
    onApprove: () -> Unit,
    onHide: () -> Unit,
    onDelete: () -> Unit,
) {
    val isReported = record.reportCount > 0
    val containerColor = if (isReported) ReportedRowTint else Color.White

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Row 1: author (owner scope는 항상 단일 매장이라 매장명은 생략)
            //         + 신고 뱃지 + 상태 뱃지
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = record.authorNickname?.takeIf { it.isNotBlank() } ?: "익명",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isReported) {
                    ReportBadge(count = record.reportCount)
                    Spacer(Modifier.size(6.dp))
                }
                StatusBadge(status = record.status)
            }

            Spacer(Modifier.height(8.dp))

            // Row 2: content (truncated)
            Text(
                text = record.content,
                color = TextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            // AR 위치 라인 — anchor null이면 아무 것도 안 그림
            AnchorLocationRow(
                anchor = record.anchor,
                modifier = Modifier.padding(top = 4.dp),
            )

            // Row 3: AI 결과 (감성 + 키워드) — 비어 있으면 아무것도 그리지 않음
            AiInsights(
                keywords = record.aiKeywords,
                sentiment = record.aiSentiment,
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(Modifier.height(8.dp))

            // Row 4: date
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatDate(record.createdAt),
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            }

            // Row 5: conditional actions.
            val canApprove = record.status != RecordStatus.APPROVED && !record.isDeleted
            val canHide    = record.status != RecordStatus.HIDDEN   && !record.isDeleted
            val canDelete  = !record.isDeleted
            val anyAction  = canApprove || canHide || canDelete

            if (anyAction) {
                Spacer(Modifier.height(10.dp))
                if (actionInFlight) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (canApprove) {
                            SmallAction("승인", accent = Color(0xFF16A34A), enabled = enabled, onClick = onApprove)
                        }
                        if (canHide) {
                            SmallAction("숨김", accent = TextMuted, enabled = enabled, onClick = onHide)
                        }
                        if (canDelete) {
                            SmallAction("삭제", accent = Danger, enabled = enabled, onClick = onDelete)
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
// Loading / error / empty helpers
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

// ---------------------------------------------------------------------------
// Formatting
// ---------------------------------------------------------------------------

private fun formatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "-"
    return runCatching {
        OffsetDateTime.parse(iso)
            .format(DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.KOREAN))
    }.getOrElse { "-" }
}
