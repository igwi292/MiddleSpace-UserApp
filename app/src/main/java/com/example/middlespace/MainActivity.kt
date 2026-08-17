package com.example.middlespace

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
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
import com.example.middlespace.feature.entry.QrScannerScreen
import com.example.middlespace.ui.theme.MiddleSpaceTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

@Composable
private fun MiddleSpaceApp(mainViewModel: MainViewModel) {
    val state by mainViewModel.state.collectAsState()
    var showAr by rememberSaveable(state.place?.id) { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when {
            state.loading -> LoadingScreen()
            state.place == null -> QrEntryScreen(
                error = state.error,
                onQrScanned = mainViewModel::openQr,
                onOpen = mainViewModel::openStore,
                onDismissError = mainViewModel::dismissError,
            )
            showAr -> ArScreen(
                state = state,
                onBack = { showAr = false },
                onCreate = mainViewModel::createMemory,
                onReport = mainViewModel::reportMemory,
            )
            else -> PlaceScreen(
                place = state.place!!,
                memoryCount = state.memories.size,
                error = state.error,
                onOpenAr = { showAr = true },
                onBack = mainViewModel::closeStore,
            )
        }
    }
}

@Composable
private fun LoadingScreen() = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    CircularProgressIndicator()
}

@Composable
private fun QrEntryScreen(
    error: String?,
    onQrScanned: (String) -> Unit,
    onOpen: (String) -> Unit,
    onDismissError: () -> Unit,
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
        )
    } else {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("QR 스캔을 위해 카메라 권한이 필요합니다", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text("권한을 허용하면 앱을 열자마자 매장 QR 카메라가 시작됩니다.")
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("카메라 권한 허용") }
            TextButton(onClick = { showManualInput = true }, modifier = Modifier.fillMaxWidth()) {
                Text("코드 직접 입력")
            }
        }
    }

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
        title = { Text("매장 코드 직접 입력") },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it; if (error != null) onDismissError() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("매장 코드 또는 링크") },
                    singleLine = true,
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onOpen(slugFromInput(input)) }, enabled = input.isNotBlank()) {
                Text("매장 열기")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

private fun slugFromInput(input: String): String =
    runCatching { MainActivity.extractStoreSlug(input.toUri()) }.getOrNull() ?: input.trim()

@Composable
private fun PlaceScreen(
    place: Place,
    memoryCount: Int,
    error: String?,
    onOpenAr: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(place.name, style = MaterialTheme.typography.headlineLarge)
        Text("매장 코드 · ${place.slug}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Text("네이티브 AR 메모 ${memoryCount}개")
        Spacer(Modifier.height(8.dp))
        Text(
            if (place.marker == null) "등록된 AR 마커가 없습니다. 사장님 콘솔에서 먼저 등록해 주세요."
            else "마커 v${place.marker.version} · ${(place.marker.physicalWidthMeters * 100).roundToInt()}cm",
        )
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onOpenAr,
            enabled = place.marker?.coordinateFrame == "marker_local_v2",
            modifier = Modifier.fillMaxWidth(),
        ) { Text("AR 시작") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("다른 매장") }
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
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("카메라 권한이 필요합니다", style = MaterialTheme.typography.headlineSmall)
            Text("ARCore가 이미지 마커를 인식할 수 있도록 카메라 권한을 허용해 주세요.")
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("카메라 권한 허용") }
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("돌아가기") }
        }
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
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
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
            Surface(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = item.screenX - 60f
                        translationY = item.screenY - 30f
                    }
                    .widthIn(max = 180.dp)
                    .clickable { selectedMemory = item.memory },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shadowElevation = 6.dp,
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(item.memory.authorNickname, style = MaterialTheme.typography.labelMedium)
                    Text(item.memory.content, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("나가기", color = Color.White) }
            Text(trackingMessage, color = Color.White, modifier = Modifier.weight(1f))
        }
        if (arError != null) {
            Text(
                arError!!,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .background(MaterialTheme.colorScheme.error)
                    .padding(12.dp),
            )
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
        title = { Text("이 위치에 메모 남기기") },
        text = {
            Column {
                OutlinedTextField(nickname, { nickname = it }, label = { Text("닉네임") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(text, { text = it }, label = { Text("메모") }, minLines = 3)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(nickname.trim(), text.trim()) },
                enabled = nickname.isNotBlank() && text.isNotBlank() && !submitting,
            ) { Text(if (submitting) "저장 중…" else "저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
private fun MemoryDetail(memory: Memory, onDismiss: () -> Unit, onReport: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(memory.authorNickname) },
        text = { Text(memory.content) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("닫기") } },
        dismissButton = { TextButton(onClick = onReport) { Text("신고") } },
    )
}
