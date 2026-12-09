package com.thodu.familyassist.ui

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.thodu.familyassist.R
import com.thodu.familyassist.util.Feedback
import com.thodu.familyassist.util.UpiParser
import com.thodu.familyassist.util.saveShareBitmap
import com.thodu.familyassist.util.toast
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Rounded viewfinder camera matching reference UI: auto-scans UPI QRs OR lets user tap Take Photo.
 */
@Composable
fun ScanScreen(
    onCaptured: (rawQr: String?, photoPath: String?) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(ThoduBg),
    ) {
        CurvedGreenHeader(
            title = stringResource(R.string.scan_title),
            icon = {
                Image(painterResource(R.drawable.ic_qr_scan), null, modifier = Modifier.size(30.dp))
            },
            onBack = onBack,
        )

        if (!hasPermission) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                Icon(Icons.Filled.CameraAlt, null, tint = ThoduMuted, modifier = Modifier.size(72.dp))
                Text(stringResource(R.string.camera_needed), fontSize = 20.sp, textAlign = TextAlign.Center)
                BigButton(
                    text = stringResource(R.string.allow_camera),
                    color = ThoduGreen,
                    onClick = { launcher.launch(Manifest.permission.CAMERA) },
                )
                GoBackButton(onClick = onBack)
                Spacer(Modifier.weight(1f))
            }
            return
        }

        val previewView = remember { PreviewView(context) }
        val handled = remember { AtomicBoolean(false) }

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.weight(0.3f))

            // Rounded square viewfinder with white border + green corner brackets
            val shape = RoundedCornerShape(28.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
                    .shadow(8.dp, shape)
                    .clip(shape)
                    .background(Color(0xFF141414))
                    .border(4.dp, Color.White, shape),
            ) {
                QrCameraPreview(
                    previewView = previewView,
                    handled = handled,
                    onQr = { raw ->
                        val bmp = previewView.bitmap
                        val path = bmp?.let { saveShareBitmap(context, it) }
                        Feedback.tap(context)
                        onCaptured(raw, path)
                    },
                )
                CornerBracketOverlay(Modifier.fillMaxSize())
            }

            // Hint pill card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFEAF5EE),
                border = BorderStroke(1.dp, Color(0xFFC2E2CD)),
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.QrCodeScanner, null, tint = ThoduGreenDark, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.scan_hint),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1B2B21),
                    )
                }
            }

            Spacer(Modifier.weight(0.5f))

            GradientActionPill(
                title = stringResource(R.string.take_photo),
                topColor = Color(0xFF1A9D45),
                bottomColor = ThoduGreenDark,
                leading = {
                    Icon(Icons.Filled.CameraAlt, null, tint = Color.White, modifier = Modifier.size(34.dp))
                },
                onClick = {
                    if (handled.compareAndSet(false, true)) {
                        val bmp = previewView.bitmap
                        val path = bmp?.let { saveShareBitmap(context, it) }
                        if (path != null) {
                            Feedback.tap(context)
                            onCaptured(null, path)
                        } else {
                            handled.set(false)
                        }
                    }
                },
            )
            GoBackButton(onClick = onBack)
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun QrCameraPreview(
    previewView: PreviewView,
    handled: AtomicBoolean,
    onQr: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnQr by rememberUpdatedState(onQr)

    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                try {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { proxy ->
                        analyze(proxy, scanner, handled, previewView) { raw ->
                            currentOnQr(raw)
                        }
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                } catch (e: Exception) {
                    Log.e("Thodu", "Camera start failed", e)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
        onDispose {
            try {
                providerFuture.get().unbindAll()
            } catch (_: Exception) {
            }
            executor.shutdown()
            scanner.close()
        }
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

@Volatile
private var lastNotUpiToast = 0L

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
private fun analyze(
    proxy: ImageProxy,
    scanner: BarcodeScanner,
    handled: AtomicBoolean,
    previewView: PreviewView,
    onQr: (String) -> Unit,
) {
    val mediaImage = proxy.image
    if (mediaImage == null || handled.get()) {
        proxy.close()
        return
    }
    val image = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
    scanner.process(image)
        .addOnSuccessListener { codes ->
            val raw = codes.firstNotNullOfOrNull { it.rawValue }
            if (raw != null) {
                if (UpiParser.parse(raw) != null) {
                    if (handled.compareAndSet(false, true)) previewView.post { onQr(raw) }
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastNotUpiToast > 4_000) {
                        lastNotUpiToast = now
                        previewView.post { toast(previewView.context, R.string.scan_not_upi_qr) }
                    }
                }
            }
        }
        .addOnCompleteListener { proxy.close() }
}
