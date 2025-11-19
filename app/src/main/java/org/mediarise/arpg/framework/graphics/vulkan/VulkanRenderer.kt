package org.mediarise.arpg.framework.graphics.vulkan

import android.content.Context
import android.util.Log
import android.view.Surface
import org.mediarise.arpg.framework.engine.GameEngine

class VulkanRenderer(private val context: Context) {
    
    private val meshRenderer = VulkanMeshRenderer()
    private var gameEngine: GameEngine? = null
    
    private val viewMatrix = FloatArray(16)
    private val projectionMatrix = FloatArray(16)
    
    private var vulkanInstance: Long = 0
    private var physicalDevice: Long = 0
    private var device: Long = 0
    private var surface: Long = 0
    private var swapchain: Long = 0
    private var renderPass: Long = 0
    private var commandPool: Long = 0
    private var isInitialized = false
    
    fun setGameEngine(engine: GameEngine) {
        this.gameEngine = engine
    }
    
    // Камера управляется через GameEngine
    fun setCameraTarget(x: Float, y: Float, z: Float) {
        gameEngine?.setCameraTarget(x, y, z)
    }
    
    fun rotateCamera(deltaAngle: Float) {
        gameEngine?.rotateCamera(deltaAngle)
    }
    
    fun adjustCameraPitch(deltaPitch: Float) {
        gameEngine?.adjustCameraPitch(deltaPitch)
    }
    
    fun zoomCamera(deltaZoom: Float) {
        gameEngine?.zoomCamera(deltaZoom)
    }
    
    fun initialize(surface: Surface, width: Int, height: Int): Boolean {
        return try {
            Log.d("VulkanRenderer", "Initializing Vulkan renderer...")
            
            setAssetManager(context.assets)
            
            vulkanInstance = createVulkanInstance()
            if (vulkanInstance == 0L) return false
            
            physicalDevice = selectPhysicalDevice(vulkanInstance)
            if (physicalDevice == 0L) return false
            
            this.surface = createSurface(vulkanInstance, surface)
            if (this.surface == 0L) return false
            
            device = createLogicalDevice(physicalDevice, this.surface)
            if (device == 0L) return false
            
            swapchain = createSwapchain(device, this.surface, width, height)
            if (swapchain == 0L) return false
            
            renderPass = createRenderPass(device, 0) 
            if (renderPass == 0L) return false
            
            commandPool = createCommandPool(device)
            if (commandPool == 0L) return false
            
            meshRenderer.initialize(device, renderPass, commandPool)
            
            val ratio: Float = width.toFloat() / height.toFloat()
            android.opengl.Matrix.frustumM(projectionMatrix, 0, -ratio, ratio, -1f, 1f, 1f, 100f)
            
            isInitialized = true
            Log.d("VulkanRenderer", "Vulkan renderer initialized successfully")
            true
        } catch (e: Exception) {
            Log.e("VulkanRenderer", "Error initializing Vulkan", e)
            cleanup()
            false
        }
    }
    
    fun onSurfaceChanged(width: Int, height: Int) {
        if (!isInitialized) return
        
        val ratio: Float = width.toFloat() / height.toFloat()
        android.opengl.Matrix.frustumM(projectionMatrix, 0, -ratio, ratio, -1f, 1f, 1f, 100f)
        Log.d("VulkanRenderer", "Surface changed: $width x $height")
    }
    
    fun renderFrame(): Boolean {
        if (!isInitialized) return false
        
        val engine = gameEngine ?: return false
        
        // Получаем матрицы из движка
        val view = engine.getViewMatrix()
        val proj = engine.getProjectionMatrix()
        view.copyInto(viewMatrix)
        proj.copyInto(projectionMatrix)
        
        return renderVulkanFrame(engine, viewMatrix, projectionMatrix)
    }
    
    private fun renderVulkanFrame(
        engine: GameEngine,
        viewMatrix: FloatArray,
        projectionMatrix: FloatArray
    ): Boolean {
        if (!meshRenderer.isInitialized()) return false
        
        val imageIndex = beginFrame(device, swapchain, renderPass)
        if (imageIndex < 0) return false
        
        val commandBuffer = getCommandBuffer(imageIndex)
        if (commandBuffer == 0L) return false
        
        // Рендерим объекты из движка
        val objectCount = engine.getObjectCount()
        for (i in 0 until objectCount) {
            if (engine.isObjectVisible(i)) {
                val transform = engine.getObjectTransform(i)
                val modelDataHandle = engine.getObjectModelData(i)
                
                if (modelDataHandle != 0L) {
                    val vertices = engine.getModelVertices(modelDataHandle)
                    val vertexCount = engine.getModelVertexCount(modelDataHandle)
                    val indices = engine.getModelIndices(modelDataHandle)
                    val indexCount = engine.getModelIndexCount(modelDataHandle)
                    
                    meshRenderer.render(
                        commandBuffer,
                        vertices,
                        vertexCount,
                        if (indexCount > 0) indices else null,
                        indexCount,
                        transform,
                        viewMatrix,
                        projectionMatrix
                    )
                }
            }
        }
        
        return endFrame(device, swapchain, imageIndex, commandBuffer)
    }
    
    fun cleanup() {
        if (!isInitialized) return
        
        Log.d("VulkanRenderer", "Cleaning up Vulkan resources...")
        
        meshRenderer.cleanup(device)
        
        if (commandPool != 0L) destroyCommandPool(device, commandPool)
        if (renderPass != 0L) destroyRenderPass(device, renderPass)
        if (swapchain != 0L) destroySwapchain(device, swapchain)
        if (device != 0L) destroyLogicalDevice(device)
        if (surface != 0L) destroySurface(vulkanInstance, surface)
        if (vulkanInstance != 0L) destroyVulkanInstance(vulkanInstance)
        
        isInitialized = false
        Log.d("VulkanRenderer", "Vulkan resources cleaned up")
    }
    
    private external fun setAssetManager(assetManager: android.content.res.AssetManager)
    private external fun createVulkanInstance(): Long
    private external fun destroyVulkanInstance(instance: Long)
    private external fun selectPhysicalDevice(instance: Long): Long
    private external fun createSurface(instance: Long, surface: Surface): Long
    private external fun destroySurface(instance: Long, surface: Long)
    private external fun createLogicalDevice(physicalDevice: Long, surface: Long): Long
    private external fun destroyLogicalDevice(device: Long)
    private external fun createSwapchain(device: Long, surface: Long, width: Int, height: Int): Long
    private external fun destroySwapchain(device: Long, swapchain: Long)
    private external fun createRenderPass(device: Long, format: Long): Long
    private external fun destroyRenderPass(device: Long, renderPass: Long)
    private external fun createCommandPool(device: Long): Long
    private external fun destroyCommandPool(device: Long, commandPool: Long)
    private external fun beginFrame(device: Long, swapchain: Long, renderPass: Long): Long
    private external fun endFrame(device: Long, swapchain: Long, imageIndex: Long, commandBuffer: Long): Boolean
    private external fun getCommandBuffer(imageIndex: Long): Long
    
    companion object {
        init {
            System.loadLibrary("vulkan_renderer")
        }
    }
}
