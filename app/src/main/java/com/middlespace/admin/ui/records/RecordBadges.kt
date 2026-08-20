package com.middlespace.admin.ui.records

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.middlespace.admin.data.model.AiSentiment
import com.middlespace.admin.data.model.MemoryAnchor
import com.middlespace.admin.data.model.RecordStatus
import java.util.Locale

// Palette from spec §8.9 — shared across RecordsScreen and MyRecordsScreen
// so both screens render the same badge for the same status.

internal data class BadgeColors(val bg: Color, val fg: Color)

internal fun statusBadgeColors(status: RecordStatus): BadgeColors = when (status) {
    RecordStatus.PENDING  -> BadgeColors(Color(0xFFFEF9C3), Color(0xFF854D0E)) // yellow-100/800
    RecordStatus.APPROVED -> BadgeColors(Color(0xFFDCFCE7), Color(0xFF166534)) // green-100/800
    RecordStatus.HIDDEN   -> BadgeColors(Color(0xFFF3F4F6), Color(0xFF1F2937)) // gray-100/800
    RecordStatus.REJECTED -> BadgeColors(Color(0xFFFFEDD5), Color(0xFF9A3412)) // orange-100/800
    RecordStatus.DELETED  -> BadgeColors(Color(0xFFFEE2E2), Color(0xFF991B1B)) // red-100/800
}

internal fun statusLabel(status: RecordStatus): String = when (status) {
    RecordStatus.PENDING  -> "대기"
    RecordStatus.APPROVED -> "승인"
    RecordStatus.HIDDEN   -> "숨김"
    RecordStatus.REJECTED -> "거절"
    RecordStatus.DELETED  -> "삭제"
}

@Composable
internal fun StatusBadge(status: RecordStatus) {
    val (bg, fg) = statusBadgeColors(status)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(statusLabel(status), color = fg, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun ReportBadge(count: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFFFEE2E2)) // red-100
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = "🚨 신고 $count",
            color = Color(0xFF991B1B),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

// ---------------------------------------------------------------------------
// AI 분석 (키워드 + 감성)
// ---------------------------------------------------------------------------

private data class SentimentStyle(val dot: Color, val bg: Color, val label: String)

private fun sentimentStyle(sentiment: AiSentiment): SentimentStyle = when (sentiment) {
    AiSentiment.POSITIVE -> SentimentStyle(
        dot = Color(0xFF16A34A), bg = Color(0xFFDCFCE7), label = "긍정",
    )
    AiSentiment.NEUTRAL -> SentimentStyle(
        dot = Color(0xFF6B7280), bg = Color(0xFFF3F4F6), label = "중립",
    )
    AiSentiment.NEGATIVE -> SentimentStyle(
        dot = Color(0xFFDC2626), bg = Color(0xFFFEE2E2), label = "부정",
    )
}

/**
 * 방명록 카드에 AI 분석 결과를 시각적으로 강조해 보여주는 패널.
 *
 * 데모에서 "AI가 방명록을 분석했다"는 사실 자체가 관람 포인트라서
 * 그냥 칩만 늘어놓지 않고 얕은 인디고 컨테이너로 감싸고 "🤖 AI 분석"
 * 헤더를 붙여 시청자 눈에 바로 들어오도록 한다. 키워드도 감성도 모두
 * 없으면 아무것도 그리지 않아 분석 이전 방명록에는 방해가 되지 않는다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiInsights(
    keywords: List<String>?,
    sentiment: AiSentiment?,
    modifier: Modifier = Modifier,
) {
    val cleanKeywords = keywords?.filter { it.isNotBlank() }.orEmpty()
    if (cleanKeywords.isEmpty() && sentiment == null) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF5F3FF))                    // violet-50
            .border(1.dp, Color(0xFFDDD6FE), RoundedCornerShape(10.dp))  // violet-200
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "🤖 AI 분석",
                color = Color(0xFF5B21B6),                    // violet-800
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            sentiment?.let { SentimentPill(it) }
        }

        if (cleanKeywords.isNotEmpty()) {
            Spacer(Modifier.size(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                cleanKeywords.forEach { KeywordChip(it) }
            }
        }
    }
}

/**
 * AR 방명록임을 알리는 좌표 라인. anchor가 null이면 아무것도 그리지 않는다.
 * 소수점 첫째 자리까지만 노출 — 미터 단위 좌표라 한 자리 정도가 실제
 * 위치 감을 잡기에 충분하다.
 */
@Composable
internal fun AnchorLocationRow(
    anchor: MemoryAnchor?,
    modifier: Modifier = Modifier,
) {
    if (anchor == null) return
    Text(
        text = "📍 AR 위치 " + formatCoords(anchor),
        color = Color(0xFF6B7280), // gray-500
        fontSize = 11.sp,
        modifier = modifier,
    )
}

/**
 * Locale에 영향 받지 않도록 [Locale.US]로 포맷 — 사용자 언어가 유럽식이면
 * 콤마가 나올 수 있어 좌표 표기가 어색해진다.
 */
private fun formatCoords(anchor: MemoryAnchor): String =
    String.format(Locale.US, "x %.1f · y %.1f · z %.1f", anchor.x, anchor.y, anchor.z)

@Composable
private fun SentimentPill(sentiment: AiSentiment) {
    val style = sentimentStyle(sentiment)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(style.bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(style.dot),
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = style.label,
            color = style.dot,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun KeywordChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFFEEF2FF))       // indigo-50
            .border(1.dp, Color(0xFFC7D2FE), RoundedCornerShape(999.dp)) // indigo-200
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = "#$text",
            color = Color(0xFF3730A3),          // indigo-800
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
