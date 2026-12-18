package mx.lia.app.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import mx.lia.app.ui.theme.Lia
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Genera e imprime un código QR real escaneable para LIA-####. */
@Composable
fun QrCodeImage(content: String, size: Dp = 176.dp, modifier: Modifier = Modifier) {
    val bmp = remember(content) {
        runCatching {
            val dim = 512
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, dim, dim)
            val pixels = IntArray(dim * dim) { i ->
                val x = i % dim
                val y = i / dim
                if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
            }
            Bitmap.createBitmap(pixels, dim, dim, Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Código QR $content",
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(content, color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

/** Escáner real de QR usando CameraX + ML Kit Barcode Scanning (100% offline). */
@ExperimentalGetImage
@Composable
fun QrScannerDialog(
    onScanned: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(ctx) }
    val found = remember { AtomicBoolean(false) }

    DisposableEffect(owner) {
        val future = ProcessCameraProvider.getInstance(ctx)
        val exec = Executors.newSingleThreadExecutor()
        val scanner = BarcodeScanning.getClient()
        var provider: ProcessCameraProvider? = null

        future.addListener({
            val p = future.get().also { provider = it }
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(exec) { proxy ->
                val mediaImage = proxy.image
                if (mediaImage != null && !found.get()) {
                    val img = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
                    scanner.process(img)
                        .addOnSuccessListener { codes ->
                            val value = codes.firstNotNullOfOrNull { it.rawValue?.trim() }
                            if (!value.isNullOrBlank() && found.compareAndSet(false, true)) {
                                ContextCompat.getMainExecutor(ctx).execute { onScanned(value) }
                            }
                        }
                        .addOnCompleteListener { proxy.close() }
                } else {
                    proxy.close()
                }
            }
            runCatching {
                p.unbindAll()
                p.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            }
        }, ContextCompat.getMainExecutor(ctx))

        onDispose {
            provider?.unbindAll()
            scanner.close()
            exec.shutdown()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Escanear código QR") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Apunta la cámara al QR que aparece en la app de la persona.", color = Lia.colors.mute, fontSize = 13.5.sp)
                Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(20.dp)).background(Color.Black)) {
                    AndroidView({ previewView }, Modifier.fillMaxSize())
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onDismiss) { Text("Cerrar") } },
    )
}
