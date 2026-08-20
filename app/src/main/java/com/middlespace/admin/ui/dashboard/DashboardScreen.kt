package com.middlespace.admin.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.middlespace.admin.data.model.DashboardStats
import java.text.NumberFormat
import java.util.Locale

private val BgGray = Color(0xFFF9FAFB)
private val TextPrimary = Color(0xFF111827)
private val TextMuted = Color(0xFF6B7280)
private val Indigo = Color(0xFF4F46E5)
private val SubGreen = Color(0xFF16A34A) // green-600, matches spec's sub color
private val Danger = Color(0xFFEF4444)

@Composable
fun DashboardScreen(
    onLogout: () -> Unit,
    onNavigateToStores: () -> Unit,
    onNavigateToRecords: () -> Unit,
    onNavigateToMyRecords: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgGray)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "대시보드",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )

        when (state.phase) {
            DashboardPhase.Loading -> LoadingBlock()
            DashboardPhase.Error -> ErrorBlock(
                message = state.errorMessage ?: "오류가 발생했습니다.",
                onRetry = viewModel::load,
            )
            DashboardPhase.Loaded -> StatsGrid(stats = state.stats)
        }

        QuickNav(
            onNavigateToStores = onNavigateToStores,
            onNavigateToMyRecords = onNavigateToMyRecords,
            onNavigateToRecords = onNavigateToRecords,
            onNavigateToReports = onNavigateToReports,
            onNavigateToProfile = onNavigateToProfile,
            onNavigateToSettings = onNavigateToSettings,
        )

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = onLogout,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Danger),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("로그아웃", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }
    }
}

// ---------------------------------------------------------------------------
// Stats
// ---------------------------------------------------------------------------

@Composable
private fun StatsGrid(stats: DashboardStats?) {
    // stats == null case (partial response) is handled inside StatCard via (?: 0).
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = "전체 매장",
                value = stats?.totalStores,
                sub = monthlyIncrement("매장", stats?.monthlyNewStores),
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "활성 매장",
                value = stats?.activeStores,
                sub = null,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = "전체 기록",
                value = stats?.totalRecords,
                sub = monthlyIncrement("기록", stats?.monthlyNewRecords),
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "승인 대기 기록",
                value = stats?.pendingRecords,
                sub = null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: Int?,
    sub: String?,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, color = TextMuted, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            // (value ?? 0).toLocaleString('ko-KR') — spec §10.8
            Text(
                text = formatCount(value),
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (sub != null) {
                Spacer(Modifier.height(4.dp))
                Text(sub, color = SubGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

private fun formatCount(value: Int?): String =
    NumberFormat.getInstance(Locale.KOREAN).format((value ?: 0).toLong())

private fun monthlyIncrement(unit: String, delta: Int?): String? {
    val d = delta ?: 0
    if (d <= 0) return null
    return "이번 달 +${formatCount(d)}$unit"
}

// ---------------------------------------------------------------------------
// Loading / error
// ---------------------------------------------------------------------------

@Composable
private fun LoadingBlock() {
    Box(
        modifier = Modifier.fillMaxWidth().height(120.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("불러오는 중...", color = TextMuted, fontSize = 14.sp)
    }
}

@Composable
private fun ErrorBlock(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(message, color = Danger, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onRetry) {
                Text("다시 시도", color = Indigo, fontSize = 13.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Quick nav (temporary — should move to a bottom nav / drawer later)
// ---------------------------------------------------------------------------

@Composable
private fun QuickNav(
    onNavigateToStores: () -> Unit,
    onNavigateToMyRecords: () -> Unit,
    onNavigateToRecords: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("바로가기", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            NavRow("내 매장", onNavigateToStores)
            NavRow("우리 매장 기록", onNavigateToMyRecords)
            NavRow("기록 관리", onNavigateToRecords)
            NavRow("신고 관리", onNavigateToReports)
            NavRow("프로필", onNavigateToProfile)
            NavRow("설정", onNavigateToSettings)
        }
    }
}

@Composable
private fun NavRow(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Indigo),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
