package org.mediarise.arpg.framework.graphics

import org.mediarise.arpg.framework.assets.AssetManager
import org.mediarise.arpg.framework.core.GameObject
import org.mediarise.arpg.framework.graphics.vulkan.VulkanConstants
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GridObject(size: Int = 100, step: Int = 5) : GameObject("Grid") {
    
    init {
        val verticesList = mutableListOf<Float>()
        val halfSize = size / 2f
        val stride = 5 // XYZUV
        
        // Линии по X
        for (i in -size..size step step) {
            val pos = i.toFloat()
            // Line start
            verticesList.add(-halfSize); verticesList.add(0f); verticesList.add(pos); verticesList.add(0f); verticesList.add(0f)
            // Line end
            verticesList.add(halfSize); verticesList.add(0f); verticesList.add(pos); verticesList.add(0f); verticesList.add(0f)
        }
        
        // Линии по Z
        for (i in -size..size step step) {
            val pos = i.toFloat()
            // Line start
            verticesList.add(pos); verticesList.add(0f); verticesList.add(-halfSize); verticesList.add(0f); verticesList.add(0f)
            // Line end
            verticesList.add(pos); verticesList.add(0f); verticesList.add(halfSize); verticesList.add(0f); verticesList.add(0f)
        }
        
        val vertexArray = verticesList.toFloatArray()
        val vertexBuffer = ByteBuffer.allocateDirect(vertexArray.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        vertexBuffer.put(vertexArray)
        vertexBuffer.position(0)
        
        this.modelData = AssetManager.ModelData(
            vertices = vertexBuffer,
            vertexCount = vertexArray.size / stride,
            vertexStride = stride,
            hasUV = false, 
            drawMode = VulkanConstants.PRIMITIVE_TOPOLOGY_LINE_LIST,
            glDrawMode = 1
        )
    }
}