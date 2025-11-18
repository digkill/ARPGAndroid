package org.mediarise.arpg.framework.graphics

import org.mediarise.arpg.framework.assets.AssetManager
import org.mediarise.arpg.framework.core.GameObject
import org.mediarise.arpg.framework.graphics.vulkan.VulkanConstants
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Простой рендерер для сетки (Grid), интегрированный в Framework.
 * Реализован как GameObject для простоты добавления в сцену,
 * но имеет свою специфичную логику отрисовки (линии).
 */
class GridObject(size: Int = 100, step: Int = 5) : GameObject("Grid") {
    
    init {
        // Генерируем модель сетки программно
        val verticesList = mutableListOf<Float>()
        val halfSize = size / 2f
        
        // Линии по X
        for (i in -size..size step step) {
            val pos = i.toFloat()
            // Line start
            verticesList.add(-halfSize); verticesList.add(0f); verticesList.add(pos)
            // Line end
            verticesList.add(halfSize); verticesList.add(0f); verticesList.add(pos)
        }
        
        // Линии по Z
        for (i in -size..size step step) {
            val pos = i.toFloat()
            // Line start
            verticesList.add(pos); verticesList.add(0f); verticesList.add(-halfSize)
            // Line end
            verticesList.add(pos); verticesList.add(0f); verticesList.add(halfSize)
        }
        
        val vertexArray = verticesList.toFloatArray()
        val vertexBuffer = ByteBuffer.allocateDirect(vertexArray.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        vertexBuffer.put(vertexArray)
        vertexBuffer.position(0)
        
        // Создаем ModelData вручную с Vulkan константами
        this.modelData = AssetManager.ModelData(
            vertices = vertexBuffer,
            vertexCount = vertexArray.size / 3,
            vertexStride = 3,
            drawMode = VulkanConstants.PRIMITIVE_TOPOLOGY_LINE_LIST, // Рисуем линиями!
            glDrawMode = 1 // GL_LINES для совместимости
        )
    }
}
