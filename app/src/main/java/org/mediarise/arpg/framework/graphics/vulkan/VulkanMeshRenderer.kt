package org.mediarise.arpg.framework.graphics.vulkan

import android.util.Log
import org.mediarise.arpg.framework.core.GameObject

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

    fun render(commandBuffer: Long, gameObject: GameObject, viewMatrix: FloatArray, projectionMatrix: FloatArray) {
        if (!isInitialized() || gameObject.modelData == null) return

        val modelData = gameObject.modelData!!

        android.opengl.Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)
        android.opengl.Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, gameObject.transform.getMatrix(), 0)

        val vertexBuffer = getOrCreateVertexBuffer(device, commandPool, modelData.vertices, modelData.vertexCount)

        if (vertexBuffer == 0L) {
            Log.e("VulkanMeshRenderer", "Failed to create vertex buffer")
            return
        }

        if (modelData.indexBuffer != null && modelData.indexCount > 0) {
            val indexBuffer = getOrCreateIndexBuffer(device, commandPool, modelData.indexBuffer, modelData.indexCount, modelData.indexType)
            if (indexBuffer == 0L) {
                Log.e("VulkanMeshRenderer", "Failed to create index buffer")
                return
            }
            drawMeshIndexed(
                commandBuffer,
                pipeline,
                vertexBuffer,
                indexBuffer,
                modelData.indexCount,
                modelData.indexType,
                mvpMatrix
            )
        } else {
            drawMeshArrays(
                commandBuffer,
                pipeline,
                vertexBuffer,
                modelData.vertexCount,
                mvpMatrix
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
    private external fun drawMeshIndexed(commandBuffer: Long, pipeline: Long, vertexBuffer: Long, indexBuffer: Long, indexCount: Int, indexType: Int, mvpMatrix: FloatArray)
    private external fun drawMeshArrays(commandBuffer: Long, pipeline: Long, vertexBuffer: Long, vertexCount: Int, mvpMatrix: FloatArray)
    private external fun cleanupBuffers(device: Long)
}
