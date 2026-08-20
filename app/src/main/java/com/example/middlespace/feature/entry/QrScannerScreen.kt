package com.example.middlespace.feature.entry

import android.annotation.SuppressLint
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.example.middlespace.ui.theme.CafeBrown
import com.example.middlespace.ui.theme.CaramelAccent
import com.example.middlespace.ui.theme.CreamSurface
import com.example.middlespace.ui.theme.EspressoText
import com.example.middlespace.ui.theme.MintSignal
import com.example.middlespace.ui.theme.OrbitBlue
import com.example.middlespace.ui.theme.SpaceBlack
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@SuppressLint("UnsafeOptInUsageError")
@Composable
fun QrScannerScreen(
    error: String?,
    onQrScanned: (String) -> Unit,
    onManualInput: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanDelivered = remember { AtomicBoolean(false) }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAllPotentialBarcodes()
                .build(),
        )
    }

    DisposableEffect(previewView, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val analyzer = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        analyzer.setAnalyzer(executor) { imageProxy ->
            if (scanDelivered.get()) {
                imageProxy.close()
                return@setAnalyzer
            }
            val mediaImage = imageProxy.image
            if (mediaImage == null) {
                imageProxy.close()
                return@setAnalyzer
            }
            val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(input)
                .addOnSuccessListener { barcodes ->
                    val rawValue = barcodes.firstNotNullOfOrNull { it.rawValue?.takeIf(String::isNotBlank) }
                    if (rawValue != null && scanDelivered.compareAndSet(false, true)) {
                        onQrScanned(rawValue)
                    }
                }
                .addOnCompleteListener { imageProxy.close() }
        }

        providerFuture.addListener({
            runCatching {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analyzer,
                )
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            analyzer.clearAnalyzer()
            runCatching { if (providerFuture.isDone) providerFuture.get().unbindAll() }
            scanner.close()
            executor.shutdown()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(SpaceBlack.copy(alpha = 0.34f)))
        Canvas(Modifier.align(Alignment.Center).size(270.dp)) {
            val corner = size.minDimension * 0.18f
            val stroke = 6.dp.toPx()
            val maxX = size.width
            val maxY = size.height
            drawLine(OrbitBlue, start = androidx.compose.ui.geometry.Offset(0f, corner), end = androidx.compose.ui.geometry.Offset(0f, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(OrbitBlue, start = androidx.compose.ui.geometry.Offset(0f, 0f), end = androidx.compose.ui.geometry.Offset(corner, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(OrbitBlue, start = androidx.compose.ui.geometry.Offset(maxX - corner, 0f), end = androidx.compose.ui.geometry.Offset(maxX, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(OrbitBlue, start = androidx.compose.ui.geometry.Offset(maxX, 0f), end = androidx.compose.ui.geometry.Offset(maxX, corner), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(OrbitBlue, start = androidx.compose.ui.geometry.Offset(0f, maxY - corner), end = androidx.compose.ui.geometry.Offset(0f, maxY), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(OrbitBlue, start = androidx.compose.ui.geometry.Offset(0f, maxY), end = androidx.compose.ui.geometry.Offset(corner, maxY), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(OrbitBlue, start = androidx.compose.ui.geometry.Offset(maxX - corner, maxY), end = androidx.compose.ui.geometry.Offset(maxX, maxY), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(OrbitBlue, start = androidx.compose.ui.geometry.Offset(maxX, maxY), end = androidx.compose.ui.geometry.Offset(maxX, maxY - corner), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(
                MintSignal.copy(alpha = 0.9f),
                start = androidx.compose.ui.geometry.Offset(28.dp.toPx(), maxY / 2f),
                end = androidx.compose.ui.geometry.Offset(maxX - 28.dp.toPx(), maxY / 2f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            color = SpaceBlack.copy(alpha = 0.82f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(MintSignal, CircleShape))
                    Spacer(Modifier.size(9.dp))
                    Text(
                        "MIDDLE SPACE",
                        modifier = Modifier.weight(1f),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    TextButton(onClick = onBack) { Text("홈", color = Color.White) }
                }
                Spacer(Modifier.size(4.dp))
                Text("매장 QR을 비춰 주세요", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text(
                    "인식되면 공간을 자동으로 열어요.",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp),
            color = CreamSurface.copy(alpha = 0.98f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CaramelAccent.copy(alpha = 0.62f)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    "코드를 직접 입력할 수도 있어요",
                    color = EspressoText,
                    style = MaterialTheme.typography.labelLarge,
                )
                if (error != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                TextButton(onClick = onManualInput, modifier = Modifier.fillMaxWidth()) {
                    Text("카페 코드로 입장하기  →", color = CafeBrown)
                }
            }
        }
    }
}
