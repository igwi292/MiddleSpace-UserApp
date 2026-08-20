package com.middlespace.admin.ui.anchors

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.middlespace.admin.data.model.Anchor
import kotlin.math.roundToInt

// StoresScreen과 톤 맞춘 로컬 팔레트.
private val BgGray = Color(0xFFF9FAFB)
private val TextPrimary = Color(0xFF111827)
private val TextSecondary = Color(0xFF374151)
private val TextMuted = Color(0xFF6B7280)
private val InputBorder = Color(0xFFD1D5DB)
private val Indigo = Color(0xFF4F46E5)
private val IndigoSoft = Color(0xFFEEF2FF)
private val Danger = Color(0xFFEF4444)
private val GridLine = Color(0xFFE5E7EB)
private val GridBg = Color(0xFFF9FAFB)
private val OriginColor = Color(0xFF6366F1)

private data class TypeMeta(
    val key: String,
    val label: String,
    val emoji: String,
    val color: Color,
)

private val TYPES = listOf(
    TypeMeta(AnchorType.MENU, "메뉴판", "📋", Color(0xFF4F46E5)),
    TypeMeta(AnchorType.COUPON, "쿠폰", "🎟️", Color(0xFFF97316)),
    TypeMeta(AnchorType.NOTICE, "공지", "📢", Color(0xFF10B981)),
    TypeMeta(AnchorType.NPC, "NPC", "🤖", Color(0xFF8B5CF6)),
)

private fun metaFor(type: String): TypeMeta =
    TYPES.firstOrNull { it.key == type }
        ?: TypeMeta(AnchorType.CUSTOM, "커스텀", "📍", Color(0xFF64748B))

private data class DragState(
    val id: String,
    val offset: Offset,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnchorPlacementScreen(
    storeName: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AnchorPlacementViewModel = viewModel(factory = AnchorPlacementViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // 서버에서 온 에러를 스낵바로 노출 후 클리어.
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BgGray,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = storeName?.takeIf { it.isNotBlank() } ?: "AR 콘텐츠 관리",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!storeName.isNullOrBlank()) {
                            Text("AR 콘텐츠 관리", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            TypeChipsRow(
                selected = state.selectedType,
                onSelect = viewModel::selectType,
            )

            PlacementArea(
                anchors = state.anchors,
                selectedType = state.selectedType,
                onEmptyTap = { xM, zM -> viewModel.placeAt(xM, zM) },
                onMarkerTap = viewModel::startEdit,
                onMarkerMoved = { id, xM, zM -> viewModel.move(id, xM, zM) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            HorizontalDivider(color = Color(0xFFE5E7EB))

            AnchorListSection(
                anchors = state.anchors,
                isLoading = state.isLoading,
                onItemClick = viewModel::startEdit,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }

        if (state.isSheetOpen) {
            AnchorSheet(
                editing = state.editing,
                pendingPosition = state.pendingPosition,
                onDismiss = viewModel::dismissSheet,
                onSave = viewModel::save,
                onDelete = viewModel::delete,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 타입 선택 칩
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeChipsRow(
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TYPES.forEach { meta ->
            FilterChip(
                selected = selected == meta.key,
                onClick = { onSelect(meta.key) },
                label = { Text("${meta.emoji} ${meta.label}", fontSize = 13.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = IndigoSoft,
                    selectedLabelColor = Indigo,
                ),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 배치 영역
// ---------------------------------------------------------------------------

@Composable
private fun PlacementArea(
    anchors: List<Anchor>,
    selectedType: String,
    onEmptyTap: (Float, Float) -> Unit,
    onMarkerTap: (Anchor) -> Unit,
    onMarkerMoved: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var dragState by remember { mutableStateOf<DragState?>(null) }
    val density = LocalDensity.current
    val markerSizeDp = 40.dp
    val markerPx = with(density) { markerSizeDp.toPx() }
    val hitRadiusPx = with(density) { 28.dp.toPx() }

    Column(modifier = modifier.padding(vertical = 12.dp)) {
        // 힌트 라인
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("매장 상공에서 내려다본 평면", color = TextSecondary, fontSize = 12.sp)
            Text("${ROOM_SIZE_M.toInt()}m × ${ROOM_SIZE_M.toInt()}m", color = TextMuted, fontSize = 11.sp)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(GridBg)
                .border(1.dp, GridLine, RoundedCornerShape(12.dp))
                .onSizeChanged { canvasSize = it }
                // 부모에서 모든 제스처를 처리한다 — 자식 마커에는 pointerInput을
                // 달지 않아 부모가 힛테스트로 tap/drag를 분배한다. 자식이 이벤트를
                // 소비하지 않으므로 마커 위 탭도 부모에게 도달한다.
                .pointerInput(anchors, canvasSize, selectedType) {
                    if (canvasSize == IntSize.Zero) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val hit = anchors.firstOrNull { a ->
                            val p = meterToScreen(a.anchorX, a.anchorZ, canvasSize)
                            (p - down.position).getDistance() < hitRadiusPx
                        }
                        // 슬롭 넘기 전까지는 tap 후보. 넘으면 hit 마커 드래그 시작.
                        val dragStartChange = awaitTouchSlopOrCancellation(down.id) { c, _ ->
                            c.consume()
                        }
                        if (dragStartChange == null) {
                            // TAP — 마커 위면 편집, 아니면 배치
                            if (hit != null) {
                                onMarkerTap(hit)
                            } else {
                                val (xM, zM) = screenToMeter(down.position, canvasSize)
                                onEmptyTap(xM, zM)
                            }
                            return@awaitEachGesture
                        }
                        if (hit == null) {
                            // 빈 곳 드래그는 무시.
                            return@awaitEachGesture
                        }
                        // 드래그 진행 — 라이브로 마커 위치 갱신.
                        dragState = DragState(hit.id, dragStartChange.position)
                        var last = dragStartChange.position
                        val ok = drag(dragStartChange.id) { change ->
                            change.consume()
                            last = change.position
                            dragState = DragState(hit.id, last)
                        }
                        val settled = last.clampToBox(canvasSize)
                        dragState = null
                        if (ok) {
                            val (xM, zM) = screenToMeter(settled, canvasSize)
                            onMarkerMoved(hit.id, xM, zM)
                        }
                    }
                },
        ) {
            // 격자 + 원점
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val cell = w / ROOM_SIZE_M
                var x = cell
                while (x < w) {
                    drawLine(
                        color = GridLine,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f,
                    )
                    x += cell
                }
                var y = cell
                while (y < h) {
                    drawLine(
                        color = GridLine,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f,
                    )
                    y += cell
                }
                // 중앙 + 마커
                val cx = w / 2f
                val cy = h / 2f
                val arm = cell * 0.4f
                drawLine(OriginColor, Offset(cx - arm, cy), Offset(cx + arm, cy), 3f)
                drawLine(OriginColor, Offset(cx, cy - arm), Offset(cx, cy + arm), 3f)
                drawCircle(OriginColor, radius = 4f, center = Offset(cx, cy))
            }

            // 마커 (자식은 pointerInput 없음 — 이벤트 전부 부모가 처리)
            if (canvasSize != IntSize.Zero) {
                anchors.forEach { anchor ->
                    key(anchor.id) {
                        val meta = metaFor(anchor.anchorType)
                        val basePos = meterToScreen(anchor.anchorX, anchor.anchorZ, canvasSize)
                        val livePos = if (dragState?.id == anchor.id) dragState!!.offset else basePos
                        val halfPx = (markerPx / 2f).roundToInt()
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = livePos.x.roundToInt() - halfPx,
                                        y = livePos.y.roundToInt() - halfPx,
                                    )
                                }
                                .size(markerSizeDp)
                                .clip(CircleShape)
                                .background(meta.color)
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(meta.emoji, fontSize = 18.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "빈 곳을 탭하면 선택된 타입의 앵커를 추가합니다. " +
                "마커를 탭하면 편집, 드래그하면 위치가 저장됩니다.",
            color = TextMuted,
            fontSize = 11.sp,
        )
    }
}

// ---------------------------------------------------------------------------
// 하단 목록
// ---------------------------------------------------------------------------

@Composable
private fun AnchorListSection(
    anchors: List<Anchor>,
    isLoading: Boolean,
    onItemClick: (Anchor) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("배치된 앵커", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${anchors.size}개", color = TextMuted, fontSize = 12.sp)
        }

        if (isLoading && anchors.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = Indigo, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            }
            return
        }

        if (anchors.isEmpty()) {
            Text(
                text = "아직 배치된 앵커가 없습니다.",
                color = TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
            )
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            items(anchors, key = { it.id }) { anchor ->
                val meta = metaFor(anchor.anchorType)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(anchor.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                // 리스트 항목 탭은 즉시 편집으로 — 스크롤 슬롭보다 짧으면 탭.
                                val moved = awaitTouchSlopOrCancellation(down.id) { c, _ -> c.consume() }
                                if (moved == null) onItemClick(anchor)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(meta.color),
                        contentAlignment = Alignment.Center,
                    ) { Text(meta.emoji, fontSize = 14.sp) }
                    Spacer(Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = anchor.title.ifBlank { meta.label },
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = formatCoords(anchor.anchorX, anchor.anchorZ),
                            color = TextMuted,
                            fontSize = 11.sp,
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFFF3F4F6))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 편집/입력 시트
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnchorSheet(
    editing: Anchor?,
    pendingPosition: Pair<Float, Float>?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // 편집 대상이 바뀔 때만 입력 필드를 초기화하도록 key로 rememberSaveable을 감싼다.
    val keyId = editing?.id ?: "new"
    var title by rememberSaveable(keyId) { mutableStateOf(editing?.title.orEmpty()) }
    var body by rememberSaveable(keyId) { mutableStateOf(editing?.body.orEmpty()) }

    val (xM, zM) = when {
        editing != null -> editing.anchorX to editing.anchorZ
        pendingPosition != null -> pendingPosition
        else -> 0f to 0f
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = if (editing != null) "앵커 편집" else "새 앵커",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatCoords(xM, zM),
                color = TextMuted,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("제목") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = tailwindFieldColors(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("본문") },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(120.dp),
                colors = tailwindFieldColors(),
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (editing != null) {
                    OutlinedButton(
                        onClick = { onDelete(editing.id) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
                    ) { Text("삭제", fontSize = 14.sp) }
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = { onDismiss() },
                    shape = RoundedCornerShape(8.dp),
                ) { Text("취소", fontSize = 14.sp) }
                Button(
                    onClick = { onSave(title, body) },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo),
                ) { Text("저장", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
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
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
)

// ---------------------------------------------------------------------------
// 좌표 변환 (화면 ↔ 미터)
// ---------------------------------------------------------------------------

private fun screenToMeter(pos: Offset, size: IntSize): Pair<Float, Float> {
    val xM = (pos.x / size.width - 0.5f) * ROOM_SIZE_M
    val zM = (pos.y / size.height - 0.5f) * ROOM_SIZE_M
    return xM to zM
}

private fun meterToScreen(xM: Float, zM: Float, size: IntSize): Offset {
    val x = (xM / ROOM_SIZE_M + 0.5f) * size.width
    val y = (zM / ROOM_SIZE_M + 0.5f) * size.height
    return Offset(x, y)
}

private fun Offset.clampToBox(size: IntSize): Offset = Offset(
    x = x.coerceIn(0f, size.width.toFloat()),
    y = y.coerceIn(0f, size.height.toFloat()),
)

private fun formatCoords(xM: Float, zM: Float): String =
    "x %.1fm · z %.1fm".format(xM, zM)
