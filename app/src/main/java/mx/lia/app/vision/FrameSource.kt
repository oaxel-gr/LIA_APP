package mx.lia.app.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Un cuadro ya girado hacia arriba, listo para detectar. */
class Frame(val bitmap: Bitmap, val timestampMs: Long)

/** Cualquier cámara (celular, Wi-Fi, lentes) entrega cuadros por aquí. */
interface FrameSource {
    val label: String
    fun stop()
}

/** Cámara del celular con CameraX. La vista previa va al PreviewView de la pantalla. */
class PhoneCameraSource(private val ctx: Context) : FrameSource {
    override val label = "Cámara del celular"
    private var provider: ProcessCameraProvider? = null
    private var exec: ExecutorService? = null

    fun start(owner: LifecycleOwner, previewProvider: Preview.SurfaceProvider?, onFrame: (Frame) -> Unit) {
        val future = ProcessCameraProvider.getInstance(ctx)
        future.addListener({
            val p = future.get()
            provider = p
            val ex = Executors.newSingleThreadExecutor().also { exec = it }
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewProvider }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
            analysis.setAnalyzer(ex) { proxy ->
                try {
                    val bmp = proxy.toBitmap()
                    val rot = proxy.imageInfo.rotationDegrees
                    val upright = if (rot == 0) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rot.toFloat()) }, true)
                    onFrame(Frame(upright, System.currentTimeMillis()))
                } finally { proxy.close() }
            }
            p.unbindAll()
            p.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(ctx))
    }

    override fun stop() { provider?.unbindAll(); exec?.shutdown(); exec = null }
}

/**
 * Cámara por Wi-Fi que transmite MJPEG por HTTP (muchas cámaras IP y apps de celular lo hacen).
 * GoPro y DJI usan otros protocolos: ver docs/ARQUITECTURA.md.
 */
class MjpegSource(private val url: String) : FrameSource {
    override val label = "Cámara Wi-Fi"
    @Volatile private var running = false
    private var thread: Thread? = null
    @Volatile var error: String? = null

    fun start(onFrame: (Frame) -> Unit) {
        running = true
        thread = Thread {
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 5000; readTimeout = 8000 }
                BufferedInputStream(conn.inputStream, 1 shl 16).use { input ->
                    val buf = java.io.ByteArrayOutputStream()
                    var prev = -1; var inJpeg = false
                    while (running) {
                        val b = input.read(); if (b < 0) break
                        if (!inJpeg && prev == 0xFF && b == 0xD8) { buf.reset(); buf.write(0xFF); buf.write(0xD8); inJpeg = true }
                        else if (inJpeg) {
                            buf.write(b)
                            if (prev == 0xFF && b == 0xD9) {
                                inJpeg = false
                                BitmapFactory.decodeByteArray(buf.toByteArray(), 0, buf.size())?.let { onFrame(Frame(it, System.currentTimeMillis())) }
                            }
                        }
                        prev = b
                    }
                }
            } catch (e: Exception) { error = e.message ?: "No se pudo conectar" }
        }.also { it.isDaemon = true; it.start() }
    }

    override fun stop() { running = false; thread?.interrupt() }
}
