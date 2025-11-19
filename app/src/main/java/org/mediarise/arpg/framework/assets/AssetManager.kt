package org.mediarise.arpg.framework.assets

import android.content.Context
import org.json.JSONObject
import org.mediarise.arpg.framework.graphics.vulkan.VulkanConstants
import java.io.InputStream
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.charset.StandardCharsets

class AssetManager(private val context: Context) {

    private val modelCache = mutableMapOf<String, ModelData>()

    data class ModelData(
        val vertices: FloatBuffer, // Interleaved data: [X, Y, Z, U, V, ...]
        val vertexCount: Int,
        val vertexStride: Int, // Stride in floats (e.g., 5 for XYZUV)
        val hasUV: Boolean,
        val indexBuffer: Buffer? = null,
        val indexCount: Int = 0,
        val indexType: Int = VulkanConstants.INDEX_TYPE_UINT16,
        val drawMode: Int = VulkanConstants.PRIMITIVE_TOPOLOGY_TRIANGLE_LIST,
        val glIndexType: Int = 5123, // GL_UNSIGNED_SHORT
        val glDrawMode: Int = 4      // GL_TRIANGLES
    )

    private data class IndexData(val buffer: Buffer, val count: Int, val type: Int)

    fun getModel(assetPath: String?): ModelData? {
        if (assetPath == null) return null
        if (modelCache.containsKey(assetPath)) {
            android.util.Log.d("AssetManager", "Returning cached model: $assetPath")
            return modelCache[assetPath]
        }

        android.util.Log.d("AssetManager", "Loading new model: $assetPath")
        val model = loadModel(assetPath)
        if (model != null) {
            modelCache[assetPath] = model
        }
        return model
    }

    fun clearCache() {
        modelCache.clear()
    }

    private fun loadModel(assetPath: String?): ModelData? {
        if (assetPath == null || !assetPath.endsWith(".glb", ignoreCase = true)) {
            android.util.Log.e("AssetManager", "Unsupported format: $assetPath. Only .glb is supported.")
            return null
        }
        return try {
            context.assets.open(assetPath).use { loadGlbModel(it) }
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "Error loading model $assetPath", e)
            null
        }
    }

    private fun loadGlbModel(inputStream: InputStream): ModelData? {
        try {
            val bytes = inputStream.use { it.readBytes() }
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

            val magic = buffer.int
            if (magic != 0x46546C67) { // "glTF"
                android.util.Log.e("AssetManager", "Invalid GLB magic: 0x${magic.toString(16)}")
                return null
            }
            buffer.int // version
            buffer.int // totalLength

            val jsonChunkLength = buffer.int
            val jsonChunkType = buffer.int
            if (jsonChunkType != 0x4E4F534A) return null // "JSON"
            val jsonData = ByteArray(jsonChunkLength)
            buffer.get(jsonData)
            val gltf = JSONObject(String(jsonData, StandardCharsets.UTF_8))

            buffer.int // binChunkLength
            val binChunkType = buffer.int
            if (binChunkType != 0x004E4942) return null // "BIN"
            
            val binBuffer = buffer.slice().order(ByteOrder.LITTLE_ENDIAN)

            return parseGlbMesh(gltf, binBuffer)
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "GLB parsing failed", e)
            return null
        }
    }

    private fun parseGlbMesh(gltf: JSONObject, binBuffer: ByteBuffer): ModelData? {
        try {
            val firstMesh = gltf.getJSONArray("meshes").getJSONObject(0)
            val primitive = firstMesh.getJSONArray("primitives").getJSONObject(0)
            val attributes = primitive.getJSONObject("attributes")
            val accessors = gltf.getJSONArray("accessors")
            val bufferViews = gltf.getJSONArray("bufferViews")

            val posAccessor = accessors.getJSONObject(attributes.getInt("POSITION"))
            val posBufferView = bufferViews.getJSONObject(posAccessor.getInt("bufferView"))
            val vertexCount = posAccessor.getInt("count")
            val posByteOffset = posBufferView.optInt("byteOffset", 0) + posAccessor.optInt("byteOffset", 0)
            val positions = readFloatArray(binBuffer, posByteOffset, vertexCount * 3)

            var uvCoords: FloatArray? = null
            if (attributes.has("TEXCOORD_0")) {
                val uvAccessor = accessors.getJSONObject(attributes.getInt("TEXCOORD_0"))
                val uvBufferView = bufferViews.getJSONObject(uvAccessor.getInt("bufferView"))
                val uvByteOffset = uvBufferView.optInt("byteOffset", 0) + uvAccessor.optInt("byteOffset", 0)
                uvCoords = readFloatArray(binBuffer, uvByteOffset, vertexCount * 2)
            }
            
            val hasUV = uvCoords != null
            val stride = if (hasUV) 5 else 3
            val interleavedData = FloatArray(vertexCount * stride)
            for (i in 0 until vertexCount) {
                interleavedData[i * stride + 0] = positions[i * 3 + 0]
                interleavedData[i * stride + 1] = positions[i * 3 + 1]
                interleavedData[i * stride + 2] = positions[i * 3 + 2]
                if (hasUV) {
                    interleavedData[i * stride + 3] = uvCoords!![i * 2 + 0]
                    interleavedData[i * stride + 4] = uvCoords[i * 2 + 1]
                }
            }
            val vertexBuffer = createFloatBuffer(interleavedData)

            val indicesIndex = primitive.optInt("indices", -1)
            var indexData: IndexData? = null
            if (indicesIndex != -1) {
                val indAccessor = accessors.getJSONObject(indicesIndex)
                val indBufferView = bufferViews.getJSONObject(indAccessor.getInt("bufferView"))
                val indCount = indAccessor.getInt("count")
                val indByteOffset = indBufferView.optInt("byteOffset", 0) + indAccessor.optInt("byteOffset", 0)
                val indComponentType = indAccessor.getInt("componentType")

                val indexBuffer = binBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
                indexBuffer.position(indByteOffset)

                indexData = when (indComponentType) {
                    5123 -> { // USHORT
                        val indices = ShortArray(indCount)
                        indexBuffer.asShortBuffer().get(indices)
                        IndexData(createShortBuffer(indices), indCount, indComponentType)
                    }
                    5125 -> { // UINT
                        val indices = IntArray(indCount)
                        indexBuffer.asIntBuffer().get(indices)
                        IndexData(createIntBuffer(indices), indCount, indComponentType)
                    }
                    else -> null
                }
            }

            return ModelData(
                vertices = vertexBuffer,
                vertexCount = vertexCount,
                vertexStride = stride,
                hasUV = hasUV,
                indexBuffer = indexData?.buffer,
                indexCount = indexData?.count ?: 0,
                indexType = indexData?.type?.let { VulkanConstants.glIndexTypeToVulkan(it) } ?: VulkanConstants.INDEX_TYPE_UINT16,
                glIndexType = indexData?.type ?: 5123,
                glDrawMode = 4
            )
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "Error parsing GLB mesh", e)
            return null
        }
    }
    
    private fun readFloatArray(buffer: ByteBuffer, offset: Int, count: Int): FloatArray {
        val data = FloatArray(count)
        val tempBuffer = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        tempBuffer.position(offset)
        tempBuffer.asFloatBuffer().get(data)
        return data
    }

    private fun createFloatBuffer(data: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(data)
            position(0)
        }
    }
    
    private fun createShortBuffer(data: ShortArray): java.nio.ShortBuffer {
        return ByteBuffer.allocateDirect(data.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply {
            put(data)
            position(0)
        }
    }

    private fun createIntBuffer(data: IntArray): java.nio.IntBuffer {
        return ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer().apply {
            put(data)
            position(0)
        }
    }
}