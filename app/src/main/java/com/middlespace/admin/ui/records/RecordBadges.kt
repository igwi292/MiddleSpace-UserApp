package com.middlespace.admin.ui.records

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.middlespace.admin.data.model.RecordStatus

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
