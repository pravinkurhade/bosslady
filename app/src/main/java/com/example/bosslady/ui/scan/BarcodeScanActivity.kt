package com.example.bosslady.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.bosslady.BossLadyApplication
import com.example.bosslady.ui.theme.BossLadyTheme
import com.example.bosslady.ui.theme.ThemeMode
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.launch

class BarcodeScanActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        if (ScanBus.onCode == null) {
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            val themeMode by (application as BossLadyApplication).settings.themeMode
                .collectAsState(ThemeMode.SYSTEM)
            BossLadyTheme(themeMode = themeMode) {
                ScanSessionScreen(onFinish = { finish() })
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) ScanBus.clear()
        super.onDestroy()
    }
}

@Composable
private fun ScanSessionScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BossLadyApplication
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) granted = true else {
            ScanBus.onError?.invoke("Allow the camera to scan barcodes.")
            onFinish()
        }
    }
    var added by remember { mutableIntStateOf(0) }
    var lastCode by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<String?>(null) }
    var pendingPrice by remember { mutableStateOf("") }
    var pendingError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val seenAt = remember { mutableMapOf<String, Long>() }

    fun accept(raw: String) {
        val code = raw.trim()
        if (code.isEmpty() || pending != null) return
        val now = SystemClock.elapsedRealtime()
        val previous = seenAt[code] ?: 0L
        if (now - previous < 1_200L) return
        seenAt[code] = now
        scope.launch {
            val product = app.repository.findProduct(code)
            if (pending != null) return@launch
            if (product == null) {
                pending = code
                pendingPrice = ""
                pendingError = null
            } else {
                ScanBus.onCode?.invoke(code)
                lastCode = product.code
                added += 1
            }
        }
    }

    if (!granted) {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Camera access is needed to scan barcodes.", color = Color.White, textAlign = TextAlign.Center)
                Button(onClick = { permission.launch(Manifest.permission.CAMERA) }) { Text("Allow camera") }
                TextButton(onClick = onFinish) { Text("Cancel") }
            }
        }
        return
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        BarcodeCamera(onCode = ::accept, modifier = Modifier.fillMaxSize())
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onFinish) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Scan barcodes", color = Color.White, style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xCC07110E))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (lastCode == null) "Point at a barcode. The camera stays open."
                else "Added $lastCode",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
            if (added > 0) {
                Text(
                    if (added == 1) "1 added" else "$added added",
                    color = Color(0xFFE4C57A),
                )
            }
            Button(onClick = onFinish, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Done")
            }
        }
    }

    pending?.let { code ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Price for $code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This code is not saved. The price is only for this bill.")
                    OutlinedTextField(
                        value = pendingPrice,
                        onValueChange = { pendingPrice = it },
                        label = { Text("Price") },
                        prefix = { Text("₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    pendingError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val saved = ScanBus.onOneOff?.invoke(code, pendingPrice) == true
                    if (saved) {
                        lastCode = code
                        added += 1
                        pending = null
                    } else {
                        pendingError = "Enter a price for $code"
                    }
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun BarcodeCamera(onCode: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            val previewView = PreviewView(viewContext).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(viewContext)
            cameraProviderFuture.addListener({
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setResolutionSelector(
                        ResolutionSelector.Builder().setResolutionStrategy(
                            ResolutionStrategy(
                                Size(1280, 720),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            ),
                        ).build(),
                    )
                    .build()
                analysis.setAnalyzer(executor, FrameAnalyzer(onCode))
                provider.unbindAll()
                provider.bindToLifecycle(
                    context as LifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis,
                )
            }, ContextCompat.getMainExecutor(viewContext))
            previewView
        },
        onRelease = {
            executor.shutdown()
            val future = ProcessCameraProvider.getInstance(it.context)
            future.addListener({ future.get().unbindAll() }, ContextCompat.getMainExecutor(it.context))
        },
    )
}

private class FrameAnalyzer(
    private val onCode: (String) -> Unit,
) : ImageAnalysis.Analyzer {
    private val scanner = BarcodeScanning.getClient()
    private val main = Handler(Looper.getMainLooper())

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(image: ImageProxy) {
        val media = image.image
        if (media == null) {
            image.close()
            return
        }
        val input = InputImage.fromMediaImage(media, image.imageInfo.rotationDegrees)
        scanner.process(input)
            .addOnSuccessListener { barcodes ->
                val value = barcodes.firstNotNullOfOrNull { it.rawValue?.trim()?.takeIf(String::isNotEmpty) }
                if (value != null) main.post { onCode(value) }
            }
            .addOnCompleteListener { image.close() }
    }
}
