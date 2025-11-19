package org.mediarise.arpg.framework.graphics.vulkan

import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

class VulkanMeshRenderer {

    private var device: Long = 0
    private var commandPool: Long = 0
    private var pipeline: Long = 0
    private var descriptorSetLayout: Long = 0

    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    fun isInitialized(): Boolean = pipeline != 0L

    fun initialize(device: Long, renderPass: Long, commandPool: Long) {
        this.device = device
        this.commandPool = commandPool

        descriptorSetLayout = createDescriptorSetLayout(device)
        if (descriptorSetLayout == 0L) {
            Log.e("VulkanMeshRenderer", "Failed to create descriptor set layout")
            return
        }

        pipeline = createGraphicsPipeline(device, renderPass, descriptorSetLayout)
        if (pipeline == 0L) {
            Log.e("VulkanMeshRenderer", "Failed to create graphics pipeline")
            destroyDescriptorSetLayout(device, descriptorSetLayout)
            descriptorSetLayout = 0L
            return
        }
    }

    fun render(
        commandBuffer: Long,
        vertices: FloatArray,
        vertexCount: Int,
        indices: IntArray?,
        indexCount: Int,
        transformMatrix: FloatArray,
        viewMatrix: FloatArray,
        projectionMatrix: FloatArray
    ) {
        if (!isInitialized() || vertexCount == 0) return

        // Вычисляем MVP матрицу
        android.opengl.Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)
        android.opengl.Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, transformMatrix, 0)
        
        // Сохраняем model матрицу для шейдера
        val modelMatrix = transformMatrix

        // Конвертируем FloatArray в FloatBuffer
        val vertexBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        vertexBuffer.put(vertices)
        vertexBuffer.position(0)

        val vulkanVertexBuffer = getOrCreateVertexBuffer(device, commandPool, vertexBuffer, vertexCount)

        if (vulkanVertexBuffer == 0L) {
            Log.e("VulkanMeshRenderer", "Failed to create vertex buffer")
            return
        }

        if (indices != null && indexCount > 0) {
            // Конвертируем IntArray в Buffer
            val indexBuffer = ByteBuffer.allocateDirect(indices.size * 4)
                .order(ByteOrder.nativeOrder())
                .asIntBuffer()
            indexBuffer.put(indices)
            indexBuffer.position(0)

            val vulkanIndexBuffer = getOrCreateIndexBuffer(device, commandPool, indexBuffer, indexCount, 5125) // GL_UNSIGNED_INT
            if (vulkanIndexBuffer == 0L) {
                Log.e("VulkanMeshRenderer", "Failed to create index buffer")
                return
            }
            drawMeshIndexed(
                commandBuffer,
                pipeline,
                vulkanVertexBuffer,
                vulkanIndexBuffer,
                indexCount,
                5125, // GL_UNSIGNED_INT
                mvpMatrix,
                modelMatrix
            )
        } else {
            drawMeshArrays(
                commandBuffer,
                pipeline,
                vulkanVertexBuffer,
                vertexCount,
                mvpMatrix,
                modelMatrix
            )
        }
    }

    fun cleanup(device: Long) {
        if (pipeline != 0L) {
            destroyGraphicsPipeline(device, pipeline)
            pipeline = 0L
        }
        if (descriptorSetLayout != 0L) {
            destroyDescriptorSetLayout(device, descriptorSetLayout)
            descriptorSetLayout = 0L
        }
        cleanupBuffers(device)
    }

    private external fun createDescriptorSetLayout(device: Long): Long
    private external fun destroyDescriptorSetLayout(device: Long, layout: Long)
    private external fun createGraphicsPipeline(device: Long, renderPass: Long, descriptorSetLayout: Long): Long
    private external fun destroyGraphicsPipeline(device: Long, pipeline: Long)
    private external fun getOrCreateVertexBuffer(device: Long, commandPool: Long, vertices: java.nio.FloatBuffer, count: Int): Long
    private external fun getOrCreateIndexBuffer(device: Long, commandPool: Long, indices: java.nio.Buffer, count: Int, type: Int): Long
    private external fun drawMeshIndexed(commandBuffer: Long, pipeline: Long, vertexBuffer: Long, indexBuffer: Long, indexCount: Int, indexType: Int, mvpMatrix: FloatArray, modelMatrix: FloatArray)
    private external fun drawMeshArrays(commandBuffer: Long, pipeline: Long, vertexBuffer: Long, vertexCount: Int, mvpMatrix: FloatArray, modelMatrix: FloatArray)
    private external fun cleanupBuffers(device: Long)
}
