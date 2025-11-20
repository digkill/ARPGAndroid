package org.mediarise.arpg.ui.game.components

import android.content.Context
import android.view.Choreographer
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.Skybox
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer
import java.nio.ByteOrder

private fun Context.readAssetDirect(path: String): ByteBuffer {
    val bytes = assets.open(path).use { input ->
        val arr = ByteArray(input.available())
        input.read(arr)
        arr
    }
    return ByteBuffer.allocateDirect(bytes.size)
        .order(ByteOrder.nativeOrder())
        .put(bytes)
        .apply { rewind() }
}

private class FilamentSurfaceView(context: Context) : SurfaceView(context),
    Choreographer.FrameCallback {

    private val choreographer = Choreographer.getInstance()
    private val modelViewer: ModelViewer
    private var isRendering = false

    init {
        // Filament native libs must be loaded before creating ModelViewer/Engine
        Utils.init()
        modelViewer = ModelViewer(this)
        holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                startRendering()
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                // ModelViewer handles resizing internally via SurfaceView size
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                stopRendering()
            }
        })

        // Nastroim простое освещение/фон
        modelViewer.scene.skybox = Skybox.Builder()
            .color(0.1f, 0.1f, 0.1f, 1.0f)
            .build(modelViewer.engine)
        modelViewer.view.camera?.setExposure(16.0f, 1.0f / 125.0f, 100.0f)
    }

    fun loadModel(assetPath: String) {
        val buffer = context.readAssetDirect(assetPath)
        modelViewer.loadModelGlb(buffer)
        modelViewer.transformToUnitCube()
    }

    override fun doFrame(frameTimeNanos: Long) {
        modelViewer.render(frameTimeNanos)
        if (isRendering) {
            choreographer.postFrameCallback(this)
        }
    }

    private fun startRendering() {
        if (!isRendering) {
            isRendering = true
            choreographer.postFrameCallback(this)
        }
    }

    private fun stopRendering() {
        if (isRendering) {
            isRendering = false
            choreographer.removeFrameCallback(this)
        }
    }

    fun destroy() {
        stopRendering()
        modelViewer.destroyModel()
        modelViewer.engine.destroyRenderer(modelViewer.renderer)
        modelViewer.engine.destroyView(modelViewer.view)
        modelViewer.engine.destroyScene(modelViewer.scene)
        modelViewer.engine.destroy()
    }
}

@Composable
fun Engine3DView(
    modelPath: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filamentView: FilamentSurfaceView? by remember { mutableStateOf(null) }

    DisposableEffect(Unit) {
        onDispose {
            filamentView?.destroy()
            filamentView = null
        }
    }

    AndroidView(
        factory = { ctx ->
            FilamentSurfaceView(ctx).also { view ->
                filamentView = view
                view.loadModel(modelPath)
            }
        },
        modifier = modifier,
        update = { view ->
            view.loadModel(modelPath)
        }
    )
}
