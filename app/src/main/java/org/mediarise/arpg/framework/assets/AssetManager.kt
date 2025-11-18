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
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/**
 * Менеджер ресурсов. Отвечает за загрузку и кэширование моделей.
 * Теперь модели загружаются один раз и переиспользуются.
 */
class AssetManager(private val context: Context) {

    // Кэш загруженных моделей: путь -> данные модели
    private val modelCache = mutableMapOf<String, ModelData>()

    /**
     * Данные 3D модели, готовые для Vulkan
     */
    data class ModelData(
        val vertices: FloatBuffer,
        val vertexCount: Int,
        val vertexStride: Int = 3,
        val indexBuffer: Buffer? = null,
        val indexCount: Int = 0,
        val indexType: Int = VulkanConstants.INDEX_TYPE_UINT16,
        val drawMode: Int = VulkanConstants.PRIMITIVE_TOPOLOGY_TRIANGLE_LIST,
        // Сохраняем оригинальные OpenGL значения для совместимости (если нужно)
        val glIndexType: Int = 5123, // GL_UNSIGNED_SHORT по умолчанию
        val glDrawMode: Int = 4      // GL_TRIANGLES по умолчанию
    )

    private data class IndexData(val buffer: Buffer, val count: Int, val type: Int)

    /**
     * Получить модель по пути. Если уже загружена - вернет из кэша.
     */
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

    /**
     * Очистить кэш и освободить память
     */
    fun clearCache() {
        modelCache.clear()
    }

    private fun loadModel(assetPath: String?): ModelData? {
        if (assetPath == null) return null
        return try {
            val format = when {
                assetPath.endsWith(".glb", ignoreCase = true) -> "glb"
                assetPath.endsWith(".usdz", ignoreCase = true) -> "usdz"
                else -> "unknown"
            }

            // Проверяем существование файла
            try {
                context.assets.open(assetPath).close()
            } catch (e: Exception) {
                android.util.Log.e("AssetManager", "File not found: $assetPath")
                return null
            }

            val inputStream = context.assets.open(assetPath)
            when (format) {
                "glb" -> loadGlbModel(inputStream)
                "usdz" -> loadUsdzModel(inputStream)
                else -> {
                    android.util.Log.e("AssetManager", "Unsupported format: $format for $assetPath")
                    inputStream.close()
                    null
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "Error loading model $assetPath", e)
            null
        }
    }

    // --- GLB Parsing Logic (Simplified & Robust) ---

    private fun loadGlbModel(inputStream: InputStream): ModelData? {
        return try {
            android.util.Log.d("AssetManager", "Starting GLB parsing")
            val bytes = inputStream.use { it.readBytes() }
            android.util.Log.d("AssetManager", "GLB file size: ${bytes.size} bytes")
            
            // Use allocateDirect to ensure we have a native buffer for OpenGL
            val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.LITTLE_ENDIAN)
            buffer.put(bytes)
            buffer.position(0)

            // 1. Header
            val magic = buffer.int
            android.util.Log.d("AssetManager", "GLB magic: 0x${magic.toString(16)}")
            if (magic != 0x46546C67) { // "glTF"
                android.util.Log.e("AssetManager", "Invalid GLB magic: expected 0x46546C67, got 0x${magic.toString(16)}")
                return null
            }
            val version = buffer.int
            android.util.Log.d("AssetManager", "GLB version: $version")
            if (version != 2) {
                android.util.Log.w("AssetManager", "GLB version $version not fully supported (expected 2)")
            }
            val totalLength = buffer.int
            android.util.Log.d("AssetManager", "GLB total length: $totalLength")

            // 2. JSON Chunk
            val jsonChunkLength = buffer.int
            val jsonChunkType = buffer.int
            android.util.Log.d("AssetManager", "JSON chunk: length=$jsonChunkLength, type=0x${jsonChunkType.toString(16)}")
            if (jsonChunkType != 0x4E4F534A) { // "JSON"
                android.util.Log.e("AssetManager", "Expected JSON chunk (0x4E4F534A), got 0x${jsonChunkType.toString(16)}")
                return null
            }
            val jsonData = ByteArray(jsonChunkLength)
            buffer.get(jsonData)
            val jsonString = String(jsonData, StandardCharsets.UTF_8)
            android.util.Log.d("AssetManager", "JSON chunk parsed, length: ${jsonString.length}")
            val gltf = JSONObject(jsonString)

            // 3. BIN Chunk
            val binChunkLength = buffer.int
            val binChunkType = buffer.int
            android.util.Log.d("AssetManager", "BIN chunk: length=$binChunkLength, type=0x${binChunkType.toString(16)}")
            if (binChunkType != 0x004E4942) { // "BIN"
                android.util.Log.e("AssetManager", "Expected BIN chunk (0x004E4942), got 0x${binChunkType.toString(16)}")
                return null
            }
            
            // Сохраняем текущую позицию (начало BIN данных)
            val binStartPosition = buffer.position()
            android.util.Log.d("AssetManager", "BIN data starts at position: $binStartPosition")
            
            // Создаем новый буфер для BIN данных (копируем, а не slice для надежности)
            val binData = ByteArray(binChunkLength)
            buffer.get(binData)
            val binBuffer = ByteBuffer.allocateDirect(binChunkLength).order(ByteOrder.LITTLE_ENDIAN)
            binBuffer.put(binData)
            binBuffer.position(0)
            android.util.Log.d("AssetManager", "BIN buffer ready, size=$binChunkLength, position=${binBuffer.position()}, limit=${binBuffer.limit()}")

            val result = parseGlbMesh(gltf, binBuffer)
            if (result != null) {
                android.util.Log.d("AssetManager", "GLB parsed successfully: ${result.vertexCount} vertices, ${result.indexCount} indices")
            } else {
                android.util.Log.e("AssetManager", "Failed to parse GLB mesh")
            }
            result
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "GLB parsing failed", e)
            e.printStackTrace()
            null
        }
    }

    private fun loadUsdzModel(inputStream: InputStream): ModelData? {
        return try {
            android.util.Log.d("AssetManager", "Starting USDZ parsing")
            val zipInputStream = ZipInputStream(inputStream)
            var entry: ZipEntry? = zipInputStream.nextEntry
            var glbFound = false
            while (entry != null) {
                android.util.Log.d("AssetManager", "USDZ entry: ${entry.name}")
                if (entry.name.endsWith(".glb", ignoreCase = true)) {
                    android.util.Log.d("AssetManager", "Found GLB in USDZ: ${entry.name}")
                    glbFound = true
                    val result = loadGlbModel(zipInputStream)
                    if (result != null) {
                        android.util.Log.d("AssetManager", "USDZ GLB loaded successfully: ${result.vertexCount} vertices")
                    } else {
                        android.util.Log.e("AssetManager", "Failed to load GLB from USDZ")
                    }
                    return result
                }
                entry = zipInputStream.nextEntry
            }
            if (!glbFound) {
                android.util.Log.e("AssetManager", "No GLB file found in USDZ archive")
            }
            null
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "USDZ parsing failed", e)
            e.printStackTrace()
            null
        }
    }

    private fun parseGlbMesh(gltf: JSONObject, binBuffer: ByteBuffer): ModelData? {
        return try {
            android.util.Log.d("AssetManager", "Parsing GLB mesh from JSON")
            val meshes = gltf.optJSONArray("meshes")
            if (meshes == null || meshes.length() == 0) {
                android.util.Log.e("AssetManager", "No meshes found in GLB")
                return null
            }
            android.util.Log.d("AssetManager", "Found ${meshes.length()} mesh(es)")
            
            val firstMesh = meshes.getJSONObject(0)
            val primitives = firstMesh.optJSONArray("primitives")
            if (primitives == null || primitives.length() == 0) {
                android.util.Log.e("AssetManager", "No primitives found in mesh")
                return null
            }
            android.util.Log.d("AssetManager", "Found ${primitives.length()} primitive(s)")
            
            val primitive = primitives.getJSONObject(0)
            val attributes = primitive.getJSONObject("attributes")
            
            // POSITION is mandatory
            val positionAccessorIndex = attributes.optInt("POSITION", -1)
            if (positionAccessorIndex == -1) {
                android.util.Log.e("AssetManager", "No POSITION attribute found")
                return null
            }
            android.util.Log.d("AssetManager", "POSITION accessor index: $positionAccessorIndex")

            // Accessors & BufferViews
            val accessors = gltf.getJSONArray("accessors")
            val bufferViews = gltf.getJSONArray("bufferViews")
            android.util.Log.d("AssetManager", "Accessors: ${accessors.length()}, BufferViews: ${bufferViews.length()}")

            // --- Extract Vertices ---
            val posAccessor = accessors.getJSONObject(positionAccessorIndex)
            val posBufferViewIndex = posAccessor.getInt("bufferView")
            val posBufferView = bufferViews.getJSONObject(posBufferViewIndex)
            
            val posCount = posAccessor.getInt("count")
            val posByteOffset = posBufferView.optInt("byteOffset", 0) + posAccessor.optInt("byteOffset", 0)
            android.util.Log.d("AssetManager", "Position count: $posCount, byteOffset: $posByteOffset")
            
            val vertexCount = posCount
            val positions = FloatArray(vertexCount * 3)
            
            // Direct buffer read
            val positionsBuffer = binBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            positionsBuffer.position(posByteOffset)
            positionsBuffer.asFloatBuffer().get(positions)
            android.util.Log.d("AssetManager", "Read $vertexCount vertices from buffer")
            
            // Normalize (Scale/Center) - но не для ландшафта!
            // normalizeModel(positions) // Временно отключим нормализацию для ландшафта

            // --- Extract Indices (Optional) ---
            val indicesIndex = primitive.optInt("indices", -1)
            var indexData: IndexData? = null

            if (indicesIndex != -1) {
                android.util.Log.d("AssetManager", "Found indices accessor: $indicesIndex")
                val indAccessor = accessors.getJSONObject(indicesIndex)
                val indBufferViewIndex = indAccessor.getInt("bufferView")
                val indBufferView = bufferViews.getJSONObject(indBufferViewIndex)
                
                val indCount = indAccessor.getInt("count")
                val indByteOffset = indBufferView.optInt("byteOffset", 0) + indAccessor.optInt("byteOffset", 0)
                val indComponentType = indAccessor.getInt("componentType") // 5123=USHORT, 5125=UINT, 5121=UBYTE
                android.util.Log.d("AssetManager", "Indices: count=$indCount, byteOffset=$indByteOffset, type=$indComponentType")
                
                val indexBuffer = binBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
                indexBuffer.position(indByteOffset)
                
                when (indComponentType) {
                    5123 -> { // USHORT
                        android.util.Log.d("AssetManager", "Reading USHORT indices")
                        val indices = ShortArray(indCount)
                        for (i in 0 until indCount) {
                            indices[i] = indexBuffer.short
                        }
                        indexData = IndexData(createShortBuffer(indices), indCount, 5123) // GL_UNSIGNED_SHORT
                    }
                    5121 -> { // UBYTE
                        android.util.Log.d("AssetManager", "Reading UBYTE indices")
                        val indices = ByteArray(indCount)
                        indexBuffer.get(indices)
                        val bb = ByteBuffer.allocateDirect(indCount).order(ByteOrder.nativeOrder())
                        bb.put(indices)
                        bb.position(0)
                        indexData = IndexData(bb, indCount, 5121) // GL_UNSIGNED_BYTE
                    }
                    5125 -> { // UINT
                        android.util.Log.d("AssetManager", "Reading UINT indices")
                        val indices = IntArray(indCount)
                        for (i in 0 until indCount) {
                            indices[i] = indexBuffer.int
                        }
                        indexData = IndexData(createIntBuffer(indices), indCount, 5125) // GL_UNSIGNED_INT
                    }
                    else -> {
                        android.util.Log.w("AssetManager", "Unsupported index component type: $indComponentType")
                    }
                }
            } else {
                android.util.Log.d("AssetManager", "No indices found, using vertex arrays")
            }

            val result = if (indexData != null) {
                android.util.Log.d("AssetManager", "Creating ModelData with indices")
                val glIndexType = indexData.type
                ModelData(
                    vertices = createFloatBuffer(positions),
                    vertexCount = vertexCount,
                    indexBuffer = indexData.buffer,
                    indexCount = indexData.count,
                    indexType = VulkanConstants.glIndexTypeToVulkan(glIndexType),
                    glIndexType = glIndexType,
                    glDrawMode = 4 // GL_TRIANGLES
                )
            } else {
                android.util.Log.d("AssetManager", "Creating ModelData without indices")
                ModelData(
                    vertices = createFloatBuffer(positions),
                    vertexCount = vertexCount,
                    glDrawMode = 4 // GL_TRIANGLES
                )
            }
            android.util.Log.d("AssetManager", "ModelData created: vertices=${result.vertices.capacity()}, vertexCount=${result.vertexCount}, indexCount=${result.indexCount}")
            result
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "Error parsing GLB mesh", e)
            e.printStackTrace()
            null
        }
    }

    private fun createFloatBuffer(data: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
    }

    private fun createShortBuffer(data: ShortArray): java.nio.ShortBuffer {
        return ByteBuffer.allocateDirect(data.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .apply {
                put(data)
                position(0)
            }
    }

    private fun createIntBuffer(data: IntArray): java.nio.IntBuffer {
        return ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asIntBuffer()
            .apply {
                put(data)
                position(0)
            }
    }

    private fun normalizeModel(positions: FloatArray) {
        if (positions.isEmpty()) return
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE

        var i = 0
        while (i < positions.size) {
            val x = positions[i]; val y = positions[i+1]; val z = positions[i+2]
            if (x < minX) minX = x; if (x > maxX) maxX = x
            if (y < minY) minY = y; if (y > maxY) maxY = y
            if (z < minZ) minZ = z; if (z > maxZ) maxZ = z
            i += 3
        }
        
        // Scale to ~2.5 units height
        val height = (maxY - minY).coerceAtLeast(0.001f)
        val scale = 2.5f / height
        val centerX = (minX + maxX) * 0.5f
        val centerZ = (minZ + maxZ) * 0.5f
        
        i = 0
        while (i < positions.size) {
            positions[i] = (positions[i] - centerX) * scale
            positions[i+1] = (positions[i+1] - minY) * scale
            positions[i+2] = (positions[i+2] - centerZ) * scale
            i += 3
        }
    }
}

