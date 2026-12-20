@file:Suppress("DEPRECATION")
package cn.eurt.finder

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal fun decode(frame: Bitmap): String? = try {
    val w = frame.width
    val h = frame.height
    val px = IntArray(w*h)
    frame.getPixels(px,0,w,0,0,w,h)
    val data = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(w,h,px)))
    QRCodeReader().decode(data).text
} catch (_: Exception) { null } finally { frame.recycle() }

@SuppressLint("MissingPermission")
@Composable
fun QrPreview(modifier: Modifier, onCode: (String)->Unit, onError: ()->Unit) {
    val context = LocalContext.current
    val stage by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    if (stage != Lifecycle.State.RESUMED) return
    val view = remember { TextureView(context) }
    val error by rememberUpdatedState(onError)
    val hit by rememberUpdatedState(onCode)
    AndroidView(factory={ view }, modifier=modifier)
    DisposableEffect(view) {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val main = Handler(Looper.getMainLooper())
        var camera: CameraDevice? = null
        var session: CameraCaptureSession? = null
        var surface: Surface? = null
        var closed = false
        fun shutdown() {
            closed = true
            session?.close()
            camera?.close()
            surface?.release()
            surface = null
        }
        fun failed() { if (!closed) { shutdown(); error() } }
        fun open(texture: SurfaceTexture) {
            try {
                val id = manager.cameraIdList.first {
                    manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) ==
                        CameraCharacteristics.LENS_FACING_BACK
                }
                val outputs = manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)!!
                    .getOutputSizes(SurfaceTexture::class.java)
                val size = outputs.minBy { kotlin.math.abs(it.width - 960) + kotlin.math.abs(it.height - 720) }
                texture.setDefaultBufferSize(size.width,size.height)
                val target = Surface(texture)
                surface = target
                manager.openCamera(id,object : CameraDevice.StateCallback() {
                    override fun onError(c: CameraDevice, code: Int) { c.close(); failed() }
                    override fun onDisconnected(c: CameraDevice) { c.close(); failed() }
                    override fun onOpened(c: CameraDevice) {
                        if (closed) { c.close(); return }
                        camera = c
                        try {
                            val builder = c.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
                            builder.addTarget(target)
                            c.createCaptureSession(listOf(target),object: CameraCaptureSession.StateCallback() {
                                override fun onConfigured(s: CameraCaptureSession) {
                                    if (closed) { s.close(); return }
                                    session = s
                                    try { s.setRepeatingRequest(builder.build(),null,main) }
                                    catch (_: Exception) { failed() }
                                }
                                override fun onConfigureFailed(s: CameraCaptureSession) { s.close(); failed() }
                            },main)
                        } catch (_: Exception) { failed() }
                    }
                },main)
            } catch (_: Exception) { failed() }
        }
        view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(t: SurfaceTexture, w: Int, h: Int) = open(t)
            override fun onSurfaceTextureSizeChanged(t: SurfaceTexture,w: Int,h: Int) {}
            override fun onSurfaceTextureUpdated(t: SurfaceTexture) {}
            override fun onSurfaceTextureDestroyed(t: SurfaceTexture): Boolean { shutdown(); return true }
        }
        view.surfaceTexture?.let { open(it) }
        onDispose { view.surfaceTextureListener = null; shutdown() }
    }
    LaunchedEffect(view) {
        while (true) {
            delay(320)
            if (!view.isAvailable) continue
            val capture = view.getBitmap(600,600) ?: continue
            val value = withContext(Dispatchers.Default) { decode(capture) }
            if (value != null && Wire.parse(value) != null) { hit(value); break }
        }
    }
}
