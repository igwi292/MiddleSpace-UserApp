package com.example.middlespace

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.middlespace.core.ar.ArCoreSurfaceView
import com.example.middlespace.core.model.MarkerDefinition
import com.example.middlespace.core.model.Memory
import com.example.middlespace.core.model.MemoryAnchor
import com.example.middlespace.core.model.Place
import com.example.middlespace.core.model.ProjectedMemory
import com.example.middlespace.core.network.ApiClient
import com.example.middlespace.feature.entry.MainUiState
import com.example.middlespace.feature.entry.MainViewModel
import com.example.middlespace.feature.entry.MyMemory
import com.example.middlespace.feature.entry.QrScannerScreen
import com.example.middlespace.ui.theme.MiddleSpaceTheme
import com.example.middlespace.ui.theme.CafeBrown
import com.example.middlespace.ui.theme.CaramelAccent
import com.example.middlespace.ui.theme.CreamSurface
import com.example.middlespace.ui.theme.EspressoOverlay
import com.example.middlespace.ui.theme.MintSignal
import com.example.middlespace.ui.theme.OrbitBlue
import com.example.middlespace.ui.theme.SpaceBlack
import com.example.middlespace.ui.theme.SpaceSurface
import com.example.middlespace.ui.theme.TextSecondary
import com.example.middlespace.ui.theme.WarmSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val mainViewModel by viewModels<MainViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent {
            MiddleSpaceTheme { MiddleSpaceApp(mainViewModel) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        extractStoreSlug(intent?.data)?.let(mainViewModel::openStore)
    }

    companion object {
        fun extractStoreSlug(uri: Uri?): String? {
            val parts = uri?.pathSegments ?: return null
            val storeIndex = parts.indexOf("s")
            if (storeIndex < 0 || storeIndex + 1 >= parts.size) return null
            return parts[storeIndex + 1].takeIf { it.isNotBlank() }
        }
    }
}

private enum class AppDestination {
    HOME,
    QR,
    MY_MEMORIES,
}

@Composable
private fun MiddleSpaceApp(mainViewModel: MainViewModel) {
    val state by mainViewModel.state.collectAsState()
    val myMemories by mainViewModel.myMemories.collectAsState()
    var showAr by rememberSaveable(state.place?.id) { mutableStateOf(false) }
    var showLaunchScreen by rememberSaveable { mutableStateOf(true) }
    var destination by rememberSaveable { mutableStateOf(AppDestination.HOME) }

    LaunchedEffect(Unit) {
        delay(2_000)
        showLaunchScreen = false
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when {
            showLaunchScreen -> LaunchScreen()
            state.loading -> LoadingScreen()
            showAr -> ArScreen(
                state = state,
                onBack = { showAr = false },
                onCreate = mainViewModel::createMemory,
                onReport = mainViewModel::reportMemory,
            )
            state.place != null -> PlaceScreen(
                place = state.place!!,
                error = state.error,
                onOpenAr = { showAr = true },
                onBack = {
                    mainViewModel.closeStore()
                    destination = AppDestination.HOME
                },
            )
            destination == AppDestination.QR -> QrEntryScreen(
                error = state.error,
                onQrScanned = mainViewModel::openQr,
                onOpen = mainViewModel::openStore,
                onDismissError = mainViewModel::dismissError,
                onBack = {
                    mainViewModel.dismissError()
                    destination = AppDestination.HOME
                },
            )
            destination == AppDestination.MY_MEMORIES -> MyMemoriesScreen(
                memories = myMemories,
                onBack = { destination = AppDestination.HOME },
            )
            else -> HomeScreen(
                memoryCount = myMemories.size,
                onOpenQr = { destination = AppDestination.QR },
                onOpenMyMemories = { destination = AppDestination.MY_MEMORIES },
            )
        }
    }
}

@Composable
private fun LaunchScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandHeader()
        Spacer(Modifier.height(36.dp))
        CircularProgressIndicator(
            modifier = Modifier.size(34.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
        )
        Spacer(Modifier.height(18.dp))
        Text("Middle Space를 여는 중", style = MaterialTheme.typography.titleMedium)
        Text(
            "공간에 남겨진 이야기를 준비하고 있어요.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun LoadingScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandHeader()
        Spacer(Modifier.height(36.dp))
        CircularProgressIndicator(
            modifier = Modifier.size(34.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
        )
        Spacer(Modifier.height(18.dp))
        Text("공간을 불러오는 중", style = MaterialTheme.typography.titleMedium)
        Text(
            "매장과 AR 기록을 확인하고 있어요.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun HomeScreen(
    memoryCount: Int,
    onOpenQr: () -> Unit,
    onOpenMyMemories: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.weight(1f))
        StatusPill("YOUR SPACE STARTS HERE", MintSignal)
        Spacer(Modifier.height(18.dp))
        Text("공간의 이야기를\n만나보세요", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(12.dp))
        Text(
            "매장 QR을 스캔해 AR 공간에 들어가거나,\n이 기기에서 남긴 게시글을 확인할 수 있어요.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(36.dp))
        HomeActionCard(
            eyebrow = "ENTER SPACE",
            title = "QR 입력",
            description = "카메라로 매장 QR을 스캔합니다.",
            accent = OrbitBlue,
            onClick = onOpenQr,
        )
        Spacer(Modifier.height(14.dp))
        HomeActionCard(
            eyebrow = "MY MEMORIES · ${memoryCount.toString().padStart(2, '0')}",
            title = "내 게시글 보기",
            description = "이 앱에서 내가 남긴 기록을 봅니다.",
            accent = MintSignal,
            onClick = onOpenMyMemories,
        )
        Spacer(Modifier.weight(1f))
        Text(
            "게시글은 이 기기에 안전하게 보관됩니다.",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun HomeActionCard(
    eyebrow: String,
    title: String,
    description: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 19.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .background(accent.copy(alpha = 0.14f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(12.dp).background(accent, CircleShape))
            }
            Spacer(Modifier.size(16.dp))
            Column(Modifier.weight(1f)) {
                SectionLabel(eyebrow, accent)
                Spacer(Modifier.height(5.dp))
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(
                    description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text("›", color = accent, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun MyMemoriesScreen(memories: List<MyMemory>, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ 홈") }
            Spacer(Modifier.weight(1f))
            BrandHeader()
        }
        Spacer(Modifier.height(44.dp))
        SectionLabel("MY MEMORIES", MintSignal)
        Spacer(Modifier.height(10.dp))
        Text("내 게시글", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "이 기기에서 작성한 게시글 ${memories.size}개",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(28.dp))
        if (memories.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(12.dp).background(MintSignal, CircleShape))
                    Spacer(Modifier.height(14.dp))
                    Text("아직 남긴 게시글이 없어요", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "QR로 공간에 들어가 첫 기록을 남겨보세요.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        } else {
            memories.forEach { memory ->
                MyMemoryCard(memory)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun MyMemoryCard(memory: MyMemory) {
    val dateLabel = remember(memory.createdAtMillis) {
        SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA).format(Date(memory.createdAtMillis))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(memory.placeName, MintSignal)
                Spacer(Modifier.weight(1f))
                Text(dateLabel, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
            StatusPill(
                text = when (memory.status) {
                    "PENDING" -> "승인 대기"
                    "APPROVED" -> "게시 완료"
                    "REJECTED" -> "반려됨"
                    "HIDDEN" -> "숨김"
                    else -> memory.status
                },
                color = when (memory.status) {
                    "APPROVED" -> MintSignal
                    "PENDING" -> CaramelAccent
                    else -> WarmSignal
                },
            )
            Spacer(Modifier.height(14.dp))
            Text(memory.content, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            Text(
                "${memory.authorNickname} · ${memory.placeSlug}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun QrEntryScreen(
    error: String?,
    onQrScanned: (String) -> Unit,
    onOpen: (String) -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
) {
    val activity = LocalContext.current as ComponentActivity
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    var showManualInput by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }

    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        if (!hasPermission && !permissionRequested) {
            permissionRequested = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (hasPermission) {
        QrScannerScreen(
            error = error,
            onQrScanned = onQrScanned,
            onManualInput = { showManualInput = true },
            onBack = onBack,
        )
    } else AccessScreen(
        eyebrow = "CAMERA ACCESS",
        title = "QR로 공간을\n바로 열어보세요",
        description = "매장 QR을 인식하려면 카메라 권한이 필요합니다. 촬영된 영상은 저장되지 않아요.",
        primaryLabel = "카메라 권한 허용",
        onPrimary = { permissionLauncher.launch(Manifest.permission.CAMERA) },
        secondaryLabel = "코드로 직접 열기",
        onSecondary = { showManualInput = true },
        tertiaryLabel = "홈으로 돌아가기",
        onTertiary = onBack,
    )

    if (showManualInput) {
        ManualStoreDialog(
            error = error,
            onDismiss = { showManualInput = false },
            onOpen = onOpen,
            onDismissError = onDismissError,
        )
    }
}

@Composable
private fun ManualStoreDialog(
    error: String?,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
    onDismissError: () -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = SpaceSurface,
        title = {
            Column {
                SectionLabel("MANUAL ENTRY")
                Spacer(Modifier.height(8.dp))
                Text("카페 코드로 입장하기")
            }
        },
        text = {
            Column {
                Text(
                    "QR을 사용할 수 없다면 카페 코드나 방문자 링크를 입력하세요.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it; if (error != null) onDismissError() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("카페 코드 또는 방문자 링크") },
                    placeholder = { Text("예: ONTHEWALL-042") },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                )
                if (error != null) ErrorNotice(error, Modifier.padding(top = 12.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = { onOpen(slugFromInput(input)) },
                enabled = input.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("코드로 입장하기")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

private fun slugFromInput(input: String): String =
    runCatching { MainActivity.extractStoreSlug(input.toUri()) }.getOrNull() ?: input.trim()

@Composable
private fun BrandHeader(modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(CafeBrown, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("M", color = Color.White, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.size(12.dp))
        Column {
            Text(
                "MIDDLE SPACE",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                "AR MEMORY CAFE",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionLabel(
    text: String,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.36f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(7.dp).background(color, CircleShape))
            Spacer(Modifier.size(8.dp))
            Text(text, color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(18.dp)) {
            SectionLabel(label)
            Spacer(Modifier.height(14.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(3.dp))
            Text(
                description,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ErrorNotice(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
    ) {
        Text(
            message,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun AccessScreen(
    eyebrow: String,
    title: String,
    description: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
    tertiaryLabel: String? = null,
    onTertiary: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 26.dp, vertical = 22.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.weight(1f))
        Surface(
            modifier = Modifier.size(92.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(30.dp)
                        .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(9.dp).background(MintSignal, CircleShape))
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        SectionLabel(eyebrow)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(14.dp))
        Text(
            description,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onPrimary,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(18.dp),
        ) { Text(primaryLabel, style = MaterialTheme.typography.labelLarge) }
        Spacer(Modifier.height(10.dp))
        TextButton(
            onClick = onSecondary,
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text(secondaryLabel, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (tertiaryLabel != null) {
            TextButton(
                onClick = onTertiary,
                modifier = Modifier.fillMaxWidth().height(44.dp),
            ) { Text(tertiaryLabel, color = TextSecondary) }
        }
    }
}

@Composable
private fun PlaceScreen(
    place: Place,
    error: String?,
    onOpenAr: () -> Unit,
    onBack: () -> Unit,
) {
    val marker = place.marker
    val ready = marker?.coordinateFrame == "marker_local_v2"
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        BrandHeader()
        Spacer(Modifier.height(24.dp))
        CafeSpacePreview(place.name, place.representativeImageUrl)
        Spacer(Modifier.height(14.dp))
        StatusPill(
            text = if (ready) "AR 공간 준비 완료" else "진입점 마커 필요",
            color = if (ready) MintSignal else WarmSignal,
        )
        Spacer(Modifier.height(18.dp))
        Text(place.name, style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "${place.slug} · 이 공간에 남겨진 기록을 AR로 만나보세요.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(34.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                label = "공개 게시글",
                value = place.publicMemoryCount.toString().padStart(2, '0'),
                description = "공간에 고정됨",
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = "AR 마커",
                value = marker?.let { "V${it.version}" } ?: "—",
                description = marker?.let { "${(it.physicalWidthMeters * 100).roundToInt()}cm 기준" }
                    ?: "등록 필요",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(16.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.padding(20.dp)) {
                SectionLabel(if (ready) "공간 입장 안내" else "설정 필요")
                Spacer(Modifier.height(10.dp))
                Text(
                    if (ready) "마커가 화면에 충분히 보이도록 비춘 뒤, 원하는 위치를 눌러 기록을 남기세요."
                    else "이 매장은 아직 AR 마커가 없습니다. 관리자 콘솔에서 마커를 등록하면 공간을 열 수 있어요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (error != null) ErrorNotice(error, Modifier.padding(top = 14.dp))
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onOpenAr,
            enabled = ready,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(18.dp),
        ) { Text("AR 공간 입장", style = MaterialTheme.typography.labelLarge) }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) { Text("홈으로 돌아가기") }
    }
}

@Composable
private fun CafeSpacePreview(placeName: String, imageUrl: String) {
    var bitmap by remember(imageUrl) { mutableStateOf<Bitmap?>(null) }
    val api = remember { ApiClient() }
    LaunchedEffect(imageUrl) {
        bitmap = if (imageUrl.isBlank()) null else runCatching {
            withContext(Dispatchers.IO) { api.downloadImage(imageUrl) }
        }.getOrNull()
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFD9B892), Color(0xFF9A6A4B), EspressoOverlay),
                ),
                RoundedCornerShape(24.dp),
            )
            .border(1.dp, CaramelAccent.copy(alpha = 0.42f), RoundedCornerShape(24.dp)),
    ) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "$placeName 대표 이미지",
                modifier = Modifier.matchParentSize().clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(EspressoOverlay.copy(alpha = 0.24f), RoundedCornerShape(24.dp)),
            )
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
            color = EspressoOverlay.copy(alpha = 0.82f),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                Text("CAFE AR SPACE", color = CaramelAccent, style = MaterialTheme.typography.labelMedium)
                Text(placeName, color = CreamSurface, style = MaterialTheme.typography.titleMedium)
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(18.dp)
                .size(54.dp)
                .border(2.dp, CreamSurface.copy(alpha = 0.78f), RoundedCornerShape(17.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("AR", color = CreamSurface, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ArScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onCreate: (String, String, MemoryAnchor, (Boolean) -> Unit) -> Unit,
    onReport: (String, (Boolean) -> Unit) -> Unit,
) {
    val activity = LocalContext.current as ComponentActivity
    val marker = state.place?.marker ?: return
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }

    if (!hasPermission) {
        AccessScreen(
            eyebrow = "AR CAMERA",
            title = "마커 너머의\n기록을 만나보세요",
            description = "마커를 인식하고 기록을 공간에 고정하려면 카메라 권한이 필요합니다.",
            primaryLabel = "카메라 권한 허용",
            onPrimary = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            secondaryLabel = "매장으로 돌아가기",
            onSecondary = onBack,
        )
        return
    }

    MarkerLoader(marker) { bitmap ->
        if (bitmap == null) LoadingScreen()
        else ArCameraContent(state, marker, bitmap, onBack, onCreate, onReport)
    }
}

@Composable
private fun MarkerLoader(marker: MarkerDefinition, content: @Composable (Bitmap?) -> Unit) {
    var bitmap by remember(marker.id) { mutableStateOf<Bitmap?>(null) }
    var error by remember(marker.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(marker.id) {
        runCatching { withContext(Dispatchers.IO) { ApiClient().downloadMarker(marker) } }
            .onSuccess { bitmap = it }
            .onFailure { error = it.message ?: "마커 이미지를 받지 못했습니다." }
    }
    if (error != null) {
        Column(
            Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            SectionLabel("MARKER ERROR", MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(10.dp))
            Text("AR 마커를 준비하지 못했어요", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(14.dp))
            ErrorNotice(error!!)
        }
    } else content(bitmap)
}

@Composable
private fun ArCameraContent(
    state: MainUiState,
    marker: MarkerDefinition,
    bitmap: Bitmap,
    onBack: () -> Unit,
    onCreate: (String, String, MemoryAnchor, (Boolean) -> Unit) -> Unit,
    onReport: (String, (Boolean) -> Unit) -> Unit,
) {
    val activity = LocalContext.current as Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    var view by remember(marker.id) { mutableStateOf<ArCoreSurfaceView?>(null) }
    var trackingMessage by remember { mutableStateOf("ARCore를 준비하고 있습니다…") }
    var projected by remember { mutableStateOf<List<ProjectedMemory>>(emptyList()) }
    var placement by remember { mutableStateOf<MemoryAnchor?>(null) }
    var selectedMemory by remember { mutableStateOf<Memory?>(null) }
    var arError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, view) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> view?.onHostResume()
                Lifecycle.Event.ON_PAUSE -> view?.onHostPause()
                Lifecycle.Event.ON_DESTROY -> view?.close()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view?.onHostResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            view?.close()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                ArCoreSurfaceView(
                    activity = activity,
                    marker = marker,
                    markerBitmap = bitmap,
                    memories = state.memories,
                    listener = object : ArCoreSurfaceView.Listener {
                        override fun onTrackingMessage(message: String) { trackingMessage = message }
                        override fun onProjectedMemories(memories: List<ProjectedMemory>) { projected = memories }
                        override fun onPlacement(anchor: MemoryAnchor?) {
                            if (anchor == null) {
                                trackingMessage = "평면을 찾지 못했습니다. 마커 주변을 천천히 비춰 주세요."
                            } else placement = anchor
                        }
                        override fun onError(message: String) { arError = message }
                    },
                ).also { created -> view = created }
            },
            update = { it.updateMemories(state.memories) },
        )

        Box(
            Modifier.fillMaxSize().pointerInput(view) {
                detectTapGestures { position -> view?.requestPlacement(position.x, position.y) }
            },
        )

        projected.forEach { item ->
            key(item.memory.id) {
                val cardShape = RoundedCornerShape(16.dp)
                Surface(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = item.screenX - 60f
                            translationY = item.screenY - 30f
                        }
                        .widthIn(max = 190.dp)
                        .border(1.dp, CaramelAccent.copy(alpha = 0.58f), cardShape)
                        .clickable { selectedMemory = item.memory },
                    shape = cardShape,
                    color = SpaceBlack.copy(alpha = 0.88f),
                    shadowElevation = 10.dp,
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).background(MintSignal, CircleShape))
                            Spacer(Modifier.size(7.dp))
                            Text(
                                item.memory.authorNickname,
                                style = MaterialTheme.typography.labelMedium,
                                color = MintSignal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            item.memory.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            color = SpaceBlack.copy(alpha = 0.82f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) { Text("나가기", color = Color.White) }
                Box(
                    Modifier
                        .size(8.dp)
                        .background(
                            if (trackingMessage.startsWith("마커 추적 중")) MintSignal else WarmSignal,
                            CircleShape,
                        ),
                )
                Spacer(Modifier.size(10.dp))
                Text(
                    trackingMessage,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                )
            }
        }
        if (arError == null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(18.dp),
                color = SpaceBlack.copy(alpha = 0.82f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, CaramelAccent.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(42.dp).background(CaramelAccent, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text("+", color = Color.White, style = MaterialTheme.typography.headlineSmall) }
                    Spacer(Modifier.size(12.dp))
                    Text(
                        "화면을 눌러\n이 위치에 게시글 남기기",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
        if (arError != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(18.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.96f),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(
                    arError!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }

    placement?.let { anchor ->
        MemoryComposer(
            submitting = state.submitting,
            onDismiss = { placement = null },
            onSubmit = { nickname, text ->
                onCreate(nickname, text, anchor) { success -> if (success) placement = null }
            },
        )
    }
    selectedMemory?.let { memory ->
        MemoryDetail(
            memory,
            onDismiss = { selectedMemory = null },
            onReport = { onReport(memory.id) { success -> if (success) selectedMemory = null } },
        )
    }
}

@Composable
private fun MemoryComposer(
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    var nickname by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = SpaceSurface,
        title = {
            Column {
                SectionLabel("PIN A MEMORY", CafeBrown)
                Spacer(Modifier.height(8.dp))
                Text("이 위치에 게시글 남기기")
            }
        },
        text = {
            Column {
                Text(
                    "선택한 위치의 AR 앵커에 게시글이 고정됩니다.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    nickname,
                    { nickname = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("닉네임") },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    text,
                    { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("게시글 내용") },
                    placeholder = { Text("이 공간에서 기억하고 싶은 순간을 적어보세요.") },
                    shape = RoundedCornerShape(16.dp),
                    minLines = 4,
                    maxLines = 6,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(nickname.trim(), text.trim()) },
                enabled = nickname.isNotBlank() && text.isNotBlank() && !submitting,
                shape = RoundedCornerShape(14.dp),
            ) { Text(if (submitting) "저장 중…" else "이 위치에 저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
private fun MemoryDetail(memory: Memory, onDismiss: () -> Unit, onReport: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = SpaceSurface,
        title = {
            Column {
                SectionLabel("MEMORY", MintSignal)
                Spacer(Modifier.height(8.dp))
                Text(memory.authorNickname)
            }
        },
        text = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    memory.content,
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("닫기") } },
        dismissButton = {
            TextButton(
                onClick = onReport,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("신고하기") }
        },
    )
}
