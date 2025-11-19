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
        
        for (i in -size..size step step) {
            val pos = i.toFloat()
            verticesList.add(-halfSize); verticesList.add(0f); verticesList.add(pos)
            verticesList.add(halfSize); verticesList.add(0f); verticesList.add(pos)
        }
        
        for (i in -size..size step step) {
            val pos = i.toFloat()
            verticesList.add(pos); verticesList.add(0f); verticesList.add(-halfSize)
            verticesList.add(pos); verticesList.add(0f); verticesList.add(halfSize)
        }
        
        val vertexArray = verticesList.toFloatArray()
        val vertexBuffer = ByteBuffer.allocateDirect(vertexArray.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        vertexBuffer.put(vertexArray)
        vertexBuffer.position(0)
        
        this.modelData = AssetManager.ModelData(
            vertices = vertexBuffer,
            vertexCount = vertexArray.size / 3,
            vertexStride = 3,
            hasUV = false, // Сетка не имеет UV координат
            drawMode = VulkanConstants.PRIMITIVE_TOPOLOGY_LINE_LIST,
            glDrawMode = 1
        )
    }
}