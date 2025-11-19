package org.mediarise.arpg.framework.engine

import android.util.Log
import java.nio.FloatBuffer
import java.nio.IntBuffer

/**
 * Kotlin обертка для C++ игрового движка
 * Вся игровая логика, физика и отрисовка находятся в C++
 */
class GameEngine {
    companion object {
        private const val TAG = "GameEngine"
        
        init {
            System.loadLibrary("vulkan_renderer")
        }
    }
    
    private var nativeHandle: Long = 0
    
    init {
        nativeHandle = nativeCreate()
        if (nativeHandle == 0L) {
            Log.e(TAG, "Failed to create native game engine")
        } else {
            Log.d(TAG, "Game engine created: $nativeHandle")
        }
    }
    
    fun destroy() {
        if (nativeHandle != 0L) {
            nativeDestroy(nativeHandle)
            nativeHandle = 0L
        }
    }
    
    fun update(deltaTime: Float) {
        if (nativeHandle != 0L) {
            nativeUpdate(nativeHandle, deltaTime)
        }
    }
    
    // Камера
    fun setCameraTarget(x: Float, y: Float, z: Float) {
        nativeSetCameraTarget(nativeHandle, x, y, z)
    }
    
    fun rotateCamera(deltaAngle: Float) {
        nativeRotateCamera(nativeHandle, deltaAngle)
    }
    
    fun adjustCameraPitch(deltaPitch: Float) {
        nativeAdjustCameraPitch(nativeHandle, deltaPitch)
    }
    
    fun zoomCamera(deltaZoom: Float) {
        nativeZoomCamera(nativeHandle, deltaZoom)
    }
    
    fun getViewMatrix(): FloatArray {
        val matrix = FloatArray(16)
        nativeGetViewMatrix(nativeHandle, matrix)
        return matrix
    }
    
    fun getProjectionMatrix(): FloatArray {
        val matrix = FloatArray(16)
        nativeGetProjectionMatrix(nativeHandle, matrix)
        return matrix
    }
    
    // Объекты
    fun getObjectCount(): Int {
        return nativeGetObjectCount(nativeHandle).toInt()
    }
    
    fun getObjectTransform(index: Int): FloatArray {
        val matrix = FloatArray(16)
        nativeGetObjectTransform(nativeHandle, index, matrix)
        return matrix
    }
    
    fun isObjectVisible(index: Int): Boolean {
        return nativeIsObjectVisible(nativeHandle, index)
    }
    
    fun createGameObject(name: String): Long {
        return nativeCreateGameObject(nativeHandle, name)
    }
    
    fun setObjectModelData(
        objectHandle: Long,
        vertices: FloatArray,
        vertexCount: Int,
        indices: IntArray?,
        indexCount: Int
    ) {
        nativeSetObjectModelData(
            nativeHandle,
            objectHandle,
            vertices,
            vertexCount,
            indices,
            indexCount
        )
    }
    
    fun setObjectPosition(objectHandle: Long, x: Float, y: Float, z: Float) {
        nativeSetObjectPosition(nativeHandle, objectHandle, x, y, z)
    }
    
    fun setObjectRotation(objectHandle: Long, x: Float, y: Float, z: Float) {
        nativeSetObjectRotation(nativeHandle, objectHandle, x, y, z)
    }
    
    fun setObjectScale(objectHandle: Long, scale: Float) {
        nativeSetObjectScale(nativeHandle, objectHandle, scale)
    }
    
    fun setObjectVisible(objectHandle: Long, visible: Boolean) {
        nativeSetObjectVisible(nativeHandle, objectHandle, visible)
    }
    
    fun clearScene() {
        nativeClearScene(nativeHandle)
    }
    
    // Получение данных модели для рендеринга
    fun getObjectModelData(index: Int): Long {
        return nativeGetObjectModelData(nativeHandle, index)
    }
    
    fun getModelVertexCount(modelDataHandle: Long): Int {
        return nativeGetModelVertexCount(nativeHandle, modelDataHandle).toInt()
    }
    
    fun getModelIndexCount(modelDataHandle: Long): Int {
        return nativeGetModelIndexCount(nativeHandle, modelDataHandle).toInt()
    }
    
    fun getModelVertices(modelDataHandle: Long): FloatArray {
        val vertexCount = getModelVertexCount(modelDataHandle)
        val vertices = FloatArray(vertexCount * 3)
        nativeGetModelVertices(nativeHandle, modelDataHandle, vertices)
        return vertices
    }
    
    fun getModelIndices(modelDataHandle: Long): IntArray {
        val indexCount = getModelIndexCount(modelDataHandle)
        val indices = IntArray(indexCount)
        nativeGetModelIndices(nativeHandle, modelDataHandle, indices)
        return indices
    }
    
    // JNI методы
    private external fun nativeCreate(): Long
    private external fun nativeDestroy(handle: Long)
    private external fun nativeUpdate(handle: Long, deltaTime: Float)
    private external fun nativeSetCameraTarget(handle: Long, x: Float, y: Float, z: Float)
    private external fun nativeRotateCamera(handle: Long, deltaAngle: Float)
    private external fun nativeAdjustCameraPitch(handle: Long, deltaPitch: Float)
    private external fun nativeZoomCamera(handle: Long, deltaZoom: Float)
    private external fun nativeGetViewMatrix(handle: Long, outMatrix: FloatArray)
    private external fun nativeGetProjectionMatrix(handle: Long, outMatrix: FloatArray)
    private external fun nativeGetObjectCount(handle: Long): Int
    private external fun nativeGetObjectTransform(handle: Long, index: Int, outMatrix: FloatArray)
    private external fun nativeIsObjectVisible(handle: Long, index: Int): Boolean
    private external fun nativeCreateGameObject(handle: Long, name: String): Long
    private external fun nativeSetObjectModelData(
        handle: Long,
        objectHandle: Long,
        vertices: FloatArray,
        vertexCount: Int,
        indices: IntArray?,
        indexCount: Int
    )
    private external fun nativeSetObjectPosition(handle: Long, objectHandle: Long, x: Float, y: Float, z: Float)
    private external fun nativeSetObjectRotation(handle: Long, objectHandle: Long, x: Float, y: Float, z: Float)
    private external fun nativeSetObjectScale(handle: Long, objectHandle: Long, scale: Float)
    private external fun nativeSetObjectVisible(handle: Long, objectHandle: Long, visible: Boolean)
    private external fun nativeClearScene(handle: Long)
    private external fun nativeGetObjectModelData(handle: Long, index: Int): Long
    private external fun nativeGetModelVertexCount(handle: Long, modelDataHandle: Long): Int
    private external fun nativeGetModelIndexCount(handle: Long, modelDataHandle: Long): Int
    private external fun nativeGetModelVertices(handle: Long, modelDataHandle: Long, outVertices: FloatArray)
    private external fun nativeGetModelIndices(handle: Long, modelDataHandle: Long, outIndices: IntArray)
}

