package org.mediarise.arpg.framework.graphics.vulkan

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.Choreographer
import org.mediarise.arpg.framework.core.GameScene

/**
 * SurfaceView для Vulkan рендеринга.
 * Заменяет GLSurfaceView.
 */
class VulkanSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : SurfaceView(context, attrs, defStyleAttr), SurfaceHolder.Callback, Choreographer.FrameCallback {
    
    private var renderer: VulkanRenderer? = null
    private var isRendering = false
    private val choreographer = Choreographer.getInstance()
    
    init {
        holder.addCallback(this)
    }
    
    fun setRenderer(renderer: VulkanRenderer) {
        this.renderer = renderer
        if (holder.surface != null && !isRendering) {
            startRendering()
        }
    }
    
    override fun surfaceCreated(holder: SurfaceHolder) {
        Log.d("VulkanSurfaceView", "Surface created")
        if (renderer != null && !isRendering) {
            startRendering()
        }
    }
    
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        Log.d("VulkanSurfaceView", "Surface changed: $width x $height")
        renderer?.onSurfaceChanged(width, height)
    }
    
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        Log.d("VulkanSurfaceView", "Surface destroyed")
        stopRendering()
        renderer?.cleanup()
    }
    
    private fun startRendering() {
        if (isRendering) return
        
        val surface = holder.surface
        if (surface == null || renderer == null) return
        
        val width = width
        val height = height
        
        if (width <= 0 || height <= 0) return
        
        // Инициализация Vulkan
        if (!renderer!!.initialize(surface, width, height)) {
            Log.e("VulkanSurfaceView", "Failed to initialize Vulkan renderer")
            return
        }
        
        isRendering = true
        choreographer.postFrameCallback(this)
        Log.d("VulkanSurfaceView", "Rendering started")
    }
    
    private fun stopRendering() {
        if (!isRendering) return
        
        isRendering = false
        choreographer.removeFrameCallback(this)
        Log.d("VulkanSurfaceView", "Rendering stopped")
    }
    
    override fun doFrame(frameTimeNanos: Long) {
        if (!isRendering) return
        
        // Рендеринг кадра
        renderer?.renderFrame()
        
        // Запланировать следующий кадр
        if (isRendering) {
            choreographer.postFrameCallback(this)
        }
    }
    
    fun onPause() {
        stopRendering()
    }
    
    fun onResume() {
        if (holder.surface != null && renderer != null && !isRendering) {
            startRendering()
        }
    }
}

