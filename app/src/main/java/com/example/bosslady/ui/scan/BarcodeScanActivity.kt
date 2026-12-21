package com.example.bosslady.ui.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.bosslady.BossLadyApplication
import com.example.bosslady.domain.parseRupeesToPaise
import com.example.bosslady.domain.preferredPrintedCode
import com.example.bosslady.ui.theme.BossLadyTheme
import com.example.bosslady.ui.theme.ThemeMode
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val OCR_WAIT_MS = 5_000L

class BarcodeScanActivity : ComponentActivity() {
    private val sessionItems = mutableListOf<ScannedBillItem>()
    private var scanError: String? = null
    private var productCode: String? = null
    private val productMode: Boolean
        get() = intent.getBooleanExtra(EXTRA_PRODUCT_MODE, false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let { state ->
            sessionItems.clear()
            sessionItems += readScannedItems(state)
            scanError = readScanError(state)
            productCode = state.getString(EXTRA_PRODUCT_CODE)
        }
        enableEdgeToEdge()
        setContent {
            val themeMode by (application as BossLadyApplication).settings.themeMode
                .collectAsState(ThemeMode.SYSTEM)
            BossLadyTheme(themeMode = themeMode) {
                ScanSessionScreen(
                    productMode = productMode,
                    onSaved = ::recordSaved,
                    onOneOff = ::recordOneOff,
                    onProductCode = { code ->
                        productCode = code
                        finish()
                    },
                    onError = { message ->
                        scanError = message
                        finish()
                    },
                    onFinish = { finish() },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putAll(scanBundle(sessionItems.toList(), scanError))
        productCode?.let { outState.putString(EXTRA_PRODUCT_CODE, it) }
    }

    override fun finish() {
        val result = Intent()
        if (productMode) {
            productCode?.let { result.putExtra(EXTRA_PRODUCT_CODE, it) }
            scanError?.let { result.putExtra("error", it) }
        } else {
            writeScanResult(result, sessionItems.toList(), scanError)
        }
        setResult(RESULT_OK, result)
        super.finish()
    }

    private fun recordSaved(code: String) {
        val index = sessionItems.indexOfFirst { it.unitPricePaise == null && it.code.equals(code, ignoreCase = true) }
        if (index >= 0) {
            val current = sessionItems[index]
            sessionItems[index] = current.copy(quantity = current.quantity + 1)
        } else {
            sessionItems += ScannedBillItem(code, 1)
        }
    }

    private fun recordOneOff(code: String, pricePaise: Long, saveProduct: Boolean) {
        sessionItems += ScannedBillItem(code, 1, pricePaise, saveProduct)
    }
}

@Composable
private fun ScanSessionScreen(
    productMode: Boolean,
    onSaved: (String) -> Unit,
    onOneOff: (String, Long, Boolean) -> Unit,
    onProductCode: (String) -> Unit,
    onError: (String) -> Unit,
    onFinish: () -> Unit,
) {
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
            onError("Allow the camera to scan barcodes.")
        }
    }
    var added by remember { mutableIntStateOf(0) }
    var lastCode by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<String?>(null) }
    var pendingPrice by remember { mutableStateOf("") }
    var pendingError by remember { mutableStateOf<String?>(null) }
    var savePendingProduct by remember { mutableStateOf(true) }
    var unmatchedBarcode by remember { mutableStateOf<String?>(null) }
    var printedCode by remember { mutableStateOf<String?>(null) }
    var lastAddedAt by remember { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()

    fun stopOcrWait() {
        unmatchedBarcode = null
        printedCode = null
    }

    fun addSaved(code: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastAddedAt < 1_200L) return
        lastAddedAt = now
        onSaved(code)
        ScanBeep.play()
        lastCode = code
        added += 1
        stopOcrWait()
    }

    fun onScan(barcode: String?, ocr: String?) {
        if (pending != null) return
        val barcodeCode = barcode?.trim().orEmpty()
        val ocrText = ocr?.trim().orEmpty()
        if (barcodeCode.isEmpty() && ocrText.isEmpty()) return
        scope.launch {
            if (pending != null) return@launch
            val barcodeMatch = barcodeCode.takeIf { it.isNotEmpty() }?.let { app.repository.findSavedProduct(it) }
            val ocrMatch = ocrText.takeIf { it.isNotEmpty() }?.let { raw ->
                app.repository.findProductFromOcr(raw)
                    ?: preferredPrintedCode(raw)?.let { app.repository.findSavedProduct(it) }
            }
            val printed = preferredPrintedCode(ocrText)
            if (productMode) {
                if (printed != null) {
                    ScanBeep.play()
                    onProductCode(printed)
                    return@launch
                }
                if (barcodeCode.isNotEmpty() && unmatchedBarcode == null) unmatchedBarcode = barcodeCode
                return@launch
            }
            val match = barcodeMatch ?: ocrMatch
            if (match != null) {
                addSaved(match.code)
                return@launch
            }
            printed?.let { printedCode = it }
            if (barcodeCode.isNotEmpty() && unmatchedBarcode == null) unmatchedBarcode = barcodeCode
        }
    }

    LaunchedEffect(unmatchedBarcode) {
        val barcode = unmatchedBarcode ?: return@LaunchedEffect
        delay(OCR_WAIT_MS)
        if (unmatchedBarcode == barcode && pending == null) {
            if (productMode) {
                val code = printedCode ?: barcode
                ScanBeep.play()
                onProductCode(code)
            } else {
                pending = printedCode ?: barcode
                pendingPrice = ""
                pendingError = null
                savePendingProduct = true
                stopOcrWait()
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
        BarcodeCamera(
            onScan = ::onScan,
            modifier = Modifier.fillMaxSize(),
        )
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
            Text(
                if (productMode) "Scan product code" else "Scan barcodes",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
            )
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
                when {
                    unmatchedBarcode != null && productMode -> "Keep the barcode and printed code in view."
                    unmatchedBarcode != null -> "No saved match yet. Keep the barcode and printed code in view."
                    lastCode == null && productMode -> "Point at the tag. The code field will fill from barcode or OCR."
                    lastCode == null -> "Point at the tag. Barcode and printed code are both checked."
                    else -> "Added $lastCode"
                },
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
                    Text("This code is not saved. Enter the price for this bill.")
                    OutlinedTextField(
                        value = pendingPrice,
                        onValueChange = { pendingPrice = it },
                        label = { Text("Price") },
                        prefix = { Text("₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = savePendingProduct,
                                role = Role.Checkbox,
                                onValueChange = { savePendingProduct = it },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = savePendingProduct,
                            onCheckedChange = null,
                        )
                        Text("Save this product")
                    }
                    pendingError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val paise = parseRupeesToPaise(pendingPrice)
                    if (paise != null) {
                        onOneOff(code, paise, savePendingProduct)
                        ScanBeep.play()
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
private fun BarcodeCamera(
    onScan: (String?, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val latestOnScan = rememberUpdatedState(onScan)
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
                analysis.setAnalyzer(
                    executor,
                    FrameAnalyzer(
                        onScan = { barcode, ocr -> latestOnScan.value(barcode, ocr) },
                    ),
                )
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
    private val onScan: (String?, String?) -> Unit,
) : ImageAnalysis.Analyzer {
    private val scanner = BarcodeScanning.getClient()
    private val main = Handler(Looper.getMainLooper())
    private var recognizer: TextRecognizer? = null

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(image: ImageProxy) {
        val media = image.image
        if (media == null) {
            image.close()
            return
        }
        val input = InputImage.fromMediaImage(media, image.imageInfo.rotationDegrees)
        val barcodeValue = AtomicReference<String?>(null)
        try {
            scanner.process(input)
                .addOnSuccessListener { barcodes ->
                    barcodeValue.set(
                        barcodes.firstNotNullOfOrNull { it.rawValue?.trim()?.takeIf(String::isNotEmpty) },
                    )
                }
                .addOnCompleteListener {
                    val textRecognizer = textRecognizer()
                    if (textRecognizer == null) {
                        main.post { onScan(barcodeValue.get(), null) }
                        image.close()
                        return@addOnCompleteListener
                    }
                    try {
                        recognizePrintedCode(textRecognizer, media, image.imageInfo.rotationDegrees) { raw ->
                            main.post { onScan(barcodeValue.get(), raw.takeIf { it.isNotEmpty() }) }
                            image.close()
                        }
                    } catch (_: Exception) {
                        main.post { onScan(barcodeValue.get(), null) }
                        image.close()
                    }
                }
        } catch (_: Exception) {
            image.close()
        }
    }

    private fun recognizePrintedCode(
        textRecognizer: TextRecognizer,
        media: android.media.Image,
        rotationDegrees: Int,
        onDone: (String) -> Unit,
    ) {
        val rotations = listOf(
            rotationDegrees,
            (rotationDegrees + 90) % 360,
            (rotationDegrees + 180) % 360,
            (rotationDegrees + 270) % 360,
        )
        val collected = StringBuilder()
        fun next(index: Int) {
            if (index >= rotations.size) {
                onDone(collected.toString().trim())
                return
            }
            val rotated = InputImage.fromMediaImage(media, rotations[index])
            textRecognizer.process(rotated)
                .addOnSuccessListener { text ->
                    val raw = text.text.trim()
                    if (raw.isNotEmpty()) {
                        if (collected.isNotEmpty()) collected.append('\n')
                        collected.append(raw)
                    }
                }
                .addOnCompleteListener {
                    if (preferredPrintedCode(collected.toString()) != null) {
                        onDone(collected.toString().trim())
                    } else {
                        next(index + 1)
                    }
                }
        }
        next(0)
    }

    private fun textRecognizer(): TextRecognizer? {
        recognizer?.let { return it }
        return runCatching {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }.getOrNull().also { recognizer = it }
    }
}
