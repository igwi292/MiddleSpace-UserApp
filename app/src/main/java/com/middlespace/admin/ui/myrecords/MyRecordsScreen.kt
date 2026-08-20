package com.middlespace.admin.ui.myrecords

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.middlespace.admin.data.model.StoreRecord
import com.middlespace.admin.ui.records.AiInsights
import com.middlespace.admin.ui.records.AnchorLocationRow
import com.middlespace.admin.ui.records.ReportBadge
import com.middlespace.admin.ui.records.StatusBadge
import com.middlespace.admin.ui.records.statusLabel
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BgGray = Color(0xFFF9FAFB)
private val TextPrimary = Color(0xFF111827)
private val TextSecondary = Color(0xFF374151)
private val TextMuted = Color(0xFF6B7280)
private val Indigo = Color(0xFF4F46E5)
private val Danger = Color(0xFFEF4444)

@Composable
fun MyRecordsScreen(
    modifier: Modifier = Modifier,
    viewModel: MyRecordsViewModel = viewModel(factory = MyRecordsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgGray),
    ) {
        Header(count = state.visibleRecords.size, phase = state.phase)

        DateFilterRow(
            from = state.fromDate,
            to = state.toDate,
            onFromChange = viewModel::setFromDate,
            onToChange = viewModel::setToDate,
            onReset = viewModel::resetDateFilter,
        )

        when (state.phase) {
            MyRecordsPhase.Loading -> CenteredMessage("불러오는 중...")
            MyRecordsPhase.NoStore -> NoStoreMessage()
            MyRecordsPhase.Error -> ErrorBlock(
                message = state.errorMessage ?: "오류가 발생했습니다.",
                onRetry = viewModel::load,
            )
            MyRecordsPhase.Loaded -> {
                if (state.visibleRecords.isEmpty()) {
                    CenteredMessage(
                        if (state.allRecords.isEmpty()) "기록이 없습니다."
                        else "선택한 날짜 범위에 해당하는 기록이 없습니다."
                    )
                } else {
                    RecordsGrid(
                        records = state.visibleRecords,
                        onSelect = viewModel::openRecord,
                    )
                }
            }
        }
    }

    state.selectedRecord?.let { record ->
        RecordDetailDialog(record = record, onDismiss = viewModel::closeRecord)
    }
}

// ---------------------------------------------------------------------------
// Header + count
// ---------------------------------------------------------------------------

@Composable
private fun Header(count: Int, phase: MyRecordsPhase) {
    Column(modifier = Modifier.padding(20.dp)) {
        Text(
            "우리 매장 기록",
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            "방문자가 남긴 기록을 훑어봅니다.",
            color = TextMuted,
            fontSize = 13.sp,
        )
        if (phase == MyRecordsPhase.Loaded) {
            Spacer(Modifier.height(6.dp))
            Text("총 ${count}건", color = TextMuted, fontSize = 12.sp)
        }
    }
}

// ---------------------------------------------------------------------------
// Date filter
// ---------------------------------------------------------------------------

@Composable
private fun DateFilterRow(
    from: LocalDate?,
    to: LocalDate?,
    onFromChange: (LocalDate?) -> Unit,
    onToChange: (LocalDate?) -> Unit,
    onReset: () -> Unit,
) {
    var showFromPicker by rememberSaveable { mutableStateOf(false) }
    var showToPicker by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedButton(
            onClick = { showFromPicker = true },
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = from?.format(DateLabelFormat) ?: "시작일",
                fontSize = 12.sp,
                color = if (from == null) TextMuted else TextSecondary,
            )
        }
        Text("~", color = TextMuted, fontSize = 12.sp)
        OutlinedButton(
            onClick = { showToPicker = true },
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = to?.format(DateLabelFormat) ?: "종료일",
                fontSize = 12.sp,
                color = if (to == null) TextMuted else TextSecondary,
            )
        }
        if (from != null || to != null) {
            TextButton(onClick = onReset) {
                Text("초기화", color = Indigo, fontSize = 12.sp)
            }
        }
    }

    if (showFromPicker) {
        DateSelectionDialog(
            initial = from,
            onSelect = { date ->
                onFromChange(date)
                showFromPicker = false
            },
            onDismiss = { showFromPicker = false },
        )
    }
    if (showToPicker) {
        DateSelectionDialog(
            initial = to,
            onSelect = { date ->
                onToChange(date)
                showToPicker = false
            },
            onDismiss = { showToPicker = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateSelectionDialog(
    initial: LocalDate?,
    onSelect: (LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.let { it.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val picked = state.selectedDateMillis?.let {
                    Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                }
                onSelect(picked)
            }) { Text("확인", color = Indigo) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소", color = TextMuted) }
        },
    ) {
        DatePicker(state = state)
    }
}

// ---------------------------------------------------------------------------
// Grid + card
// ---------------------------------------------------------------------------

@Composable
private fun RecordsGrid(
    records: List<StoreRecord>,
    onSelect: (StoreRecord) -> Unit,
) {
    // Adaptive: 320dp minimum column width. On a typical phone (~360dp of
    // usable width) that renders one column; on tablets and foldables it
    // fills 2–3 columns automatically — no manual breakpoint handling.
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(records, key = { it.uuid }) { record ->
            RecordCard(record = record, onClick = { onSelect(record) })
        }
    }
}

@Composable
private fun RecordCard(record: StoreRecord, onClick: () -> Unit) {
    val reportCount = record.reportCount

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top: author + badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = record.authorNickname?.takeIf { it.isNotBlank() } ?: "익명",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (reportCount > 0) {
                    ReportBadge(count = reportCount)
                    Spacer(Modifier.padding(2.dp))
                }
                StatusBadge(status = record.status)
            }

            Spacer(Modifier.height(10.dp))

            // Content — spec §8.9 "내용(line-clamp-3)"
            Text(
                text = record.content,
                color = TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            AnchorLocationRow(
                anchor = record.anchor,
                modifier = Modifier.padding(top = 6.dp),
            )

            AiInsights(
                keywords = record.aiKeywords,
                sentiment = record.aiSentiment,
                modifier = Modifier.padding(top = 10.dp),
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = formatDate(record.createdAt),
                color = TextMuted,
                fontSize = 12.sp,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Detail modal
// ---------------------------------------------------------------------------

@Composable
private fun RecordDetailDialog(
    record: StoreRecord,
    onDismiss: () -> Unit,
) {
    val reportCount = record.reportCount

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = record.authorNickname?.takeIf { it.isNotBlank() } ?: "익명",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    StatusBadge(status = record.status)
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatDate(record.createdAt),
                    color = TextMuted,
                    fontSize = 12.sp,
                )

                Spacer(Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Cap the height so a very long body scrolls instead
                        // of pushing the close button off-screen.
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = record.content.ifBlank { "-" },
                        color = TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                    )
                }

                AnchorLocationRow(
                    anchor = record.anchor,
                    modifier = Modifier.padding(top = 12.dp),
                )

                AiInsights(
                    keywords = record.aiKeywords,
                    sentiment = record.aiSentiment,
                    modifier = Modifier.padding(top = 16.dp),
                )

                record.aiSummary?.takeIf { it.isNotBlank() }?.let { summary ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "AI 요약: $summary",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetaChip(label = "상태", value = statusLabel(record.status))
                    Spacer(Modifier.padding(4.dp))
                    MetaChip(label = "신고 수", value = "${reportCount}건")
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("닫기", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun MetaChip(label: String, value: String) {
    Column {
        Text(label, color = TextMuted, fontSize = 11.sp)
        Text(value, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------------------------------------------------------------------------
// Empty / error helpers
// ---------------------------------------------------------------------------

@Composable
private fun CenteredMessage(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = TextMuted, fontSize = 14.sp)
    }
}

@Composable
private fun NoStoreMessage() {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("등록된 매장이 없습니다.", color = TextPrimary, fontSize = 15.sp)
            Text(
                text = "먼저 '내 매장' 메뉴에서 매장을 등록해주세요.",
                color = TextMuted,
                fontSize = 12.sp,
            )
        }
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

private val DateLabelFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.KOREAN)

private fun formatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "-"
    return runCatching {
        OffsetDateTime.parse(iso).format(DateLabelFormat)
    }.getOrElse { "-" }
}
