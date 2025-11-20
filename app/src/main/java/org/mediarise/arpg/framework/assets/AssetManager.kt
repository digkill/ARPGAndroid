package org.mediarise.arpg.framework.assets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import org.mediarise.arpg.framework.graphics.opengl.OpenGLConstants
import java.io.InputStream
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.charset.StandardCharsets

/**
 * Менеджер ресурсов для загрузки 3D моделей и текстур
 * 
 * Управляет загрузкой и кэшированием 3D моделей в формате GLB (GLTF Binary).
 * Поддерживает загрузку геометрии, текстур, анимаций и скелетной анимации.
 * 
 * Основные возможности:
 * - Загрузка GLB моделей из assets приложения
 * - Парсинг JSON метаданных и бинарных данных
 * - Извлечение вершин, индексов, текстур и анимаций
 * - Кэширование загруженных моделей для оптимизации
 * - Поддержка скелетной анимации (bones, weights, inverse bind matrices)
 * 
 * @param context Android контекст для доступа к assets приложения
 */
class AssetManager(private val context: Context) {

    /**
     * Кэш загруженных моделей
     * 
     * Хранит уже загруженные модели по пути к файлу для избежания повторной загрузки.
     * Ключ - путь к файлу модели, значение - загруженные данные модели.
     */
    private val modelCache = mutableMapOf<String, ModelData>()

    /**
     * Данные текстуры
     * 
     * @param pixels Массив пикселей текстуры в формате RGBA (4 байта на пиксель)
     * @param width Ширина текстуры в пикселях
     * @param height Высота текстуры в пикселях
     */
    data class TextureData(
        val pixels: ByteArray,
        val width: Int,
        val height: Int
    )

    /**
     * Клип анимации
     * 
     * Описывает один клип анимации модели (например, "Idle", "Walk", "Run").
     * 
     * @param name Имя анимации
     * @param start Начальное время анимации (в секундах)
     * @param end Конечное время анимации (в секундах)
     */
    data class AnimationClip(
        val name: String,
        val start: Float,
        val end: Float
    )
    
    /**
     * Тип трансформации кости в анимации
     */
    enum class AnimationPath {
        TRANSLATION,  // Смещение кости (translation)
        ROTATION,    // Поворот кости (rotation, quaternion)
        SCALE        // Масштаб кости (scale)
    }
    
    /**
     * Ключевой кадр анимации для одной кости
     * Хранит время и значение трансформации (translation, rotation или scale)
     * 
     * @param time Время ключевого кадра (в секундах)
     * @param values Значения трансформации:
     *               - translation: [x, y, z, 0]
     *               - rotation: [x, y, z, w] (quaternion)
     *               - scale: [x, y, z, 0]
     */
    data class AnimationKeyframe(
        val time: Float,
        val values: FloatArray
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (javaClass != other?.javaClass) return false
            other as AnimationKeyframe
            if (time != other.time) return false
            return values.contentEquals(other.values)
        }
        
        override fun hashCode(): Int {
            var result = time.hashCode()
            result = 31 * result + values.contentHashCode()
            return result
        }
    }
    
    /**
     * Анимационный канал для одной кости
     * Содержит ключевые кадры для одного типа трансформации (translation/rotation/scale)
     * 
     * @param boneIndex Индекс кости в массиве bones
     * @param path Тип трансформации
     * @param keyframes Ключевые кадры (отсортированы по времени)
     */
    data class AnimationChannel(
        val boneIndex: Int,
        val path: AnimationPath,
        val keyframes: List<AnimationKeyframe>
    )

    /**
     * Данные 3D модели
     * 
     * Содержит всю информацию о модели: геометрию, текстуры, анимации и скелет.
     * 
     * @param vertices Буфер вершин в формате interleaved: [X, Y, Z, U, V, X, Y, Z, U, V, ...]
     *                 Каждая вершина содержит позицию (X, Y, Z) и текстурные координаты (U, V)
     * @param vertexCount Количество вершин в модели
     * @param vertexStride Шаг вершин в float (всегда 5 для XYZUV)
     * @param hasUV Флаг наличия текстурных координат (всегда true для GLB моделей)
     * @param jointIndices Индексы костей для вершин (для скелетной анимации)
     *                    По 4 индекса на вершину, упакованные подряд
     * @param jointWeights Веса костей для вершин (для скелетной анимации)
     *                    По 4 веса на вершину, упакованные подряд. Веса должны суммироваться в 1.0
     * @param inverseBindMatrices Обратные матрицы привязки костей (для скелетной анимации)
     *                           По 16 float на кость (матрица 4x4)
     * @param boneNames Список имен костей скелета
     * @param indexBuffer Буфер индексов вершин для построения треугольников
     * @param indexCount Количество индексов (должно быть кратно 3)
     * @param indexType Тип индексов (UNSIGNED_SHORT или UNSIGNED_INT)
     * @param drawMode Режим отрисовки (обычно TRIANGLES)
     * @param texture Данные текстуры модели (опционально)
     * @param animations Список клипов анимации модели
     */
    data class ModelData(
        val vertices: FloatBuffer,       // Interleaved data: [X, Y, Z, U, V, ...]
        val vertexCount: Int,
        val vertexStride: Int,         // Stride in floats (ALWAYS 5 for XYZUV)
        val hasUV: Boolean,
        val jointIndices: ShortArray? = null, // 4 индекса на вершину * vertexCount
        val jointWeights: FloatArray? = null, // 4 веса на вершину * vertexCount
        val inverseBindMatrices: FloatArray? = null, // 16 float на кость * bonesCount
        val boneNames: List<String> = emptyList(),
        val indexBuffer: Buffer? = null,
        val indexCount: Int = 0,
        val indexType: Int = OpenGLConstants.INDEX_TYPE_UNSIGNED_SHORT,
        val drawMode: Int = OpenGLConstants.PRIMITIVE_MODE_TRIANGLES,
        val texture: TextureData? = null,
        val animations: List<AnimationClip> = emptyList(),
        val animationChannels: Map<String, List<AnimationChannel>> = emptyMap() // Каналы анимации по имени анимации
    )

    /**
     * Внутренний класс для хранения данных индексов
     * 
     * @param buffer Буфер индексов
     * @param count Количество индексов
     * @param type Тип индексов (UNSIGNED_SHORT или UNSIGNED_INT)
     */
    private data class IndexData(val buffer: Buffer, val count: Int, val type: Int)

    /**
     * Получает модель по пути к файлу
     * 
     * Загружает модель из assets или возвращает из кэша, если модель уже была загружена.
     * Использует кэширование для оптимизации - одна и та же модель не загружается дважды.
     * 
     * @param assetPath Путь к файлу модели в assets (например, "models/hero.glb")
     * @return Данные модели или null, если загрузка не удалась
     */
    fun getModel(assetPath: String?): ModelData? {
        if (assetPath == null) return null
        
        // Проверяем кэш перед загрузкой
        if (modelCache.containsKey(assetPath)) {
            android.util.Log.d("AssetManager", "Returning cached model: $assetPath")
            return modelCache[assetPath]
        }

        // Загружаем новую модель
        android.util.Log.d("AssetManager", "Loading new model: $assetPath")
        val model = loadModel(assetPath)
        if (model != null) {
            // Сохраняем в кэш для последующего использования
            modelCache[assetPath] = model
        }
        return model
    }

    /**
     * Очищает кэш загруженных моделей
     * 
     * Освобождает память, занятую загруженными моделями.
     * Полезно при переходе между уровнями или при нехватке памяти.
     */
    fun clearCache() {
        modelCache.clear()
    }

    /**
     * Загружает модель из assets
     * 
     * Открывает файл модели и вызывает парсер GLB.
     * 
     * @param assetPath Путь к файлу модели в assets
     * @return Данные модели или null, если загрузка не удалась
     */
    private fun loadModel(assetPath: String?): ModelData? {
        // Проверяем формат файла (поддерживается только GLB)
        if (assetPath == null || !assetPath.endsWith(".glb", ignoreCase = true)) {
            android.util.Log.e("AssetManager", "Unsupported format: $assetPath. Only .glb is supported.")
            return null
        }
        
        return try {
            // Открываем файл из assets и парсим GLB модель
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

            return parseGlbModel(gltf, binBuffer)
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "GLB parsing failed", e)
            return null
        }
    }

    private fun parseGlbModel(gltf: JSONObject, binBuffer: ByteBuffer): ModelData? {
        try {
            val accessors = gltf.getJSONArray("accessors")
            val bufferViews = gltf.getJSONArray("bufferViews")

            val firstMesh = gltf.getJSONArray("meshes").getJSONObject(0)
            val primitive = firstMesh.getJSONArray("primitives").getJSONObject(0)
            val attributes = primitive.getJSONObject("attributes")

            // Positions (Mandatory)
            val posAccessor = accessors.getJSONObject(attributes.getInt("POSITION"))
            val posBufferView = bufferViews.getJSONObject(posAccessor.getInt("bufferView"))
            val vertexCount = posAccessor.getInt("count")
            val posByteOffset = posBufferView.optInt("byteOffset", 0) + posAccessor.optInt("byteOffset", 0)
            val positions = readFloatArray(binBuffer, posByteOffset, vertexCount * 3)

            // UVs (Optional)
            var uvCoords: FloatArray? = null
            val hasUV = attributes.has("TEXCOORD_0")
            if (hasUV) {
                val uvAccessor = accessors.getJSONObject(attributes.getInt("TEXCOORD_0"))
                val uvBufferView = bufferViews.getJSONObject(uvAccessor.getInt("bufferView"))
                val uvByteOffset = uvBufferView.optInt("byteOffset", 0) + uvAccessor.optInt("byteOffset", 0)
                uvCoords = readFloatArray(binBuffer, uvByteOffset, vertexCount * 2)
            }
            
            // Always use a stride of 5 (XYZUV)
            val stride = 5 
            val interleavedData = FloatArray(vertexCount * stride)
            for (i in 0 until vertexCount) {
                interleavedData[i * stride + 0] = positions[i * 3 + 0]
                interleavedData[i * stride + 1] = positions[i * 3 + 1]
                interleavedData[i * stride + 2] = positions[i * 3 + 2]
                if (hasUV && uvCoords != null) {
                    interleavedData[i * stride + 3] = uvCoords[i * 2 + 0]
                    interleavedData[i * stride + 4] = uvCoords[i * 2 + 1]
                } else {
                    interleavedData[i * stride + 3] = 0.0f // Pad U with 0
                    interleavedData[i * stride + 4] = 0.0f // Pad V with 0
                }
            }
            val vertexBuffer = createFloatBuffer(interleavedData)

            // Indices (Optional)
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
                        val shortBuf = indexBuffer.asShortBuffer()
                        val indices = ShortArray(indCount)
                        shortBuf.get(indices)
                        IndexData(createShortBuffer(indices), indCount, indComponentType)
                    }
                    5125 -> { // UINT
                        val intBuf = indexBuffer.asIntBuffer()
                        val indices = IntArray(indCount)
                        intBuf.get(indices)
                        IndexData(createIntBuffer(indices), indCount, indComponentType)
                    }
                    else -> null
                }
            }

            val textureData = loadBaseColorTexture(gltf, bufferViews, binBuffer)

            // ─────────────────────────────────────────────────────────────────────────────
            // Парсинг данных скелетной анимации (JOINTS_0, WEIGHTS_0, skins)
            // ВАЖНО: Сначала парсим skins, чтобы получить jointNodeIndices для parseAnimations
            // ─────────────────────────────────────────────────────────────────────────────
            
            var jointIndices: ShortArray? = null
            var jointWeights: FloatArray? = null
            var inverseBindMatrices: FloatArray? = null
            var boneNames: List<String> = emptyList()
            
            // Парсим индексы костей (JOINTS_0) - по 4 индекса на вершину
            if (attributes.has("JOINTS_0")) {
                try {
                    val jointsAccessor = accessors.getJSONObject(attributes.getInt("JOINTS_0"))
                    val jointsBufferView = bufferViews.getJSONObject(jointsAccessor.getInt("bufferView"))
                    val jointsByteOffset = jointsBufferView.optInt("byteOffset", 0) + jointsAccessor.optInt("byteOffset", 0)
                    val jointsComponentType = jointsAccessor.getInt("componentType")
                    val jointsCount = jointsAccessor.getInt("count") // Должно быть vertexCount * 4
                    
                    val jointsBuffer = binBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
                    jointsBuffer.position(jointsByteOffset)
                    
                    when (jointsComponentType) {
                        5123 -> { // UNSIGNED_SHORT
                            val shortBuf = jointsBuffer.asShortBuffer()
                            val indices = ShortArray(jointsCount)
                            shortBuf.get(indices)
                            jointIndices = indices
                            android.util.Log.d("AssetManager", "[MediaRiseLog] Loaded ${indices.size} joint indices (USHORT)")
                        }
                        5121 -> { // UNSIGNED_BYTE
                            val byteBuf = jointsBuffer
                            val indices = ShortArray(jointsCount)
                            for (i in 0 until jointsCount) {
                                indices[i] = (byteBuf.get().toInt() and 0xFF).toShort()
                            }
                            jointIndices = indices
                            android.util.Log.d("AssetManager", "[MediaRiseLog] Loaded ${indices.size} joint indices (UBYTE)")
                        }
                        else -> {
                            android.util.Log.w("AssetManager", "[MediaRiseLog] Unsupported joint indices type: $jointsComponentType")
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("AssetManager", "[MediaRiseLog] Error parsing JOINTS_0", e)
                }
            }
            
            // Парсим веса костей (WEIGHTS_0) - по 4 веса на вершину
            if (attributes.has("WEIGHTS_0")) {
                try {
                    val weightsAccessor = accessors.getJSONObject(attributes.getInt("WEIGHTS_0"))
                    val weightsBufferView = bufferViews.getJSONObject(weightsAccessor.getInt("bufferView"))
                    val weightsByteOffset = weightsBufferView.optInt("byteOffset", 0) + weightsAccessor.optInt("byteOffset", 0)
                    val weightsCount = weightsAccessor.getInt("count") // Должно быть vertexCount * 4
                    
                    val weights = readFloatArray(binBuffer, weightsByteOffset, weightsCount)
                    jointWeights = weights
                    android.util.Log.d("AssetManager", "[MediaRiseLog] Loaded ${weights.size} joint weights")
                } catch (e: Exception) {
                    android.util.Log.e("AssetManager", "[MediaRiseLog] Error parsing WEIGHTS_0", e)
                }
            }
            
            // Парсим данные о скелете (skins) - inverseBindMatrices и иерархия костей
            if (gltf.has("skins") && gltf.getJSONArray("skins").length() > 0) {
                try {
                    val skins = gltf.getJSONArray("skins")
                    val firstSkin = skins.getJSONObject(0)
                    
                    // Парсим inverseBindMatrices
                    if (firstSkin.has("inverseBindMatrices")) {
                        val ibmAccessorIndex = firstSkin.getInt("inverseBindMatrices")
                        val ibmAccessor = accessors.getJSONObject(ibmAccessorIndex)
                        val ibmBufferView = bufferViews.getJSONObject(ibmAccessor.getInt("bufferView"))
                        val ibmByteOffset = ibmBufferView.optInt("byteOffset", 0) + ibmAccessor.optInt("byteOffset", 0)
                        val boneCount = ibmAccessor.getInt("count") // Количество костей
                        
                        // Каждая матрица = 16 float
                        val matrices = readFloatArray(binBuffer, ibmByteOffset, boneCount * 16)
                        inverseBindMatrices = matrices
                        android.util.Log.d("AssetManager", "[MediaRiseLog] Loaded ${boneCount} inverse bind matrices")
                    }
                    
                    // Парсим иерархию костей (joints) и имена костей
                    if (firstSkin.has("joints")) {
                        val joints = firstSkin.getJSONArray("joints")
                        val names = mutableListOf<String>()
                        
                        // Получаем имена костей из nodes
                        if (gltf.has("nodes")) {
                            val nodes = gltf.getJSONArray("nodes")
                            for (i in 0 until joints.length()) {
                                val jointIndex = joints.getInt(i)
                                if (jointIndex < nodes.length()) {
                                    val node = nodes.getJSONObject(jointIndex)
                                    val name = node.optString("name", "Bone_$jointIndex")
                                    names.add(name)
                                } else {
                                    names.add("Bone_$jointIndex")
                                }
                            }
                        } else {
                            // Если нет nodes, создаем имена по умолчанию
                            for (i in 0 until joints.length()) {
                                names.add("Bone_$i")
                            }
                        }
                        
                        boneNames = names
                        android.util.Log.d("AssetManager", "[MediaRiseLog] Loaded ${names.size} bone names")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("AssetManager", "[MediaRiseLog] Error parsing skins", e)
                }
            }
            
            // Получаем список индексов joints из skin для связи nodeIndex с boneIndex
            // ВАЖНО: Это должно быть ПОСЛЕ парсинга skins, чтобы jointNodeIndices был заполнен
            val jointNodeIndices = mutableListOf<Int>()
            if (gltf.has("skins") && gltf.getJSONArray("skins").length() > 0) {
                val firstSkin = gltf.getJSONArray("skins").getJSONObject(0)
                if (firstSkin.has("joints")) {
                    val joints = firstSkin.getJSONArray("joints")
                    for (i in 0 until joints.length()) {
                        jointNodeIndices.add(joints.getInt(i))
                    }
                    android.util.Log.d("AssetManager", "[MediaRiseLog] Loaded ${jointNodeIndices.size} joint node indices")
                }
            }
            
            // Парсим анимации ПОСЛЕ парсинга skins, чтобы jointNodeIndices был заполнен
            val (animationClips, animationChannels) = parseAnimations(
                gltf, accessors, bufferViews, binBuffer, jointNodeIndices
            )
            
            // Логируем информацию о загруженных каналах анимации
            if (animationChannels.isNotEmpty()) {
                android.util.Log.d("AssetManager", 
                    "[MediaRiseLog] Loaded ${animationChannels.size} animation channel groups: ${animationChannels.keys.joinToString()}")
            } else {
                android.util.Log.w("AssetManager", 
                    "[MediaRiseLog] No animation channels parsed (animations=${animationClips.size}, jointNodeIndices=${jointNodeIndices.size})")
            }

            // Логируем информацию о загруженных данных скелета
            val hasSkeletonData = jointIndices != null && jointWeights != null
            if (hasSkeletonData) {
                android.util.Log.d("AssetManager", 
                    "[MediaRiseLog] Model has skeleton: ${jointIndices?.size ?: 0} joint indices, " +
                    "${jointWeights?.size ?: 0} joint weights, ${boneNames.size} bones, " +
                    "${inverseBindMatrices?.size ?: 0} inverse bind matrix elements")
            } else {
                android.util.Log.d("AssetManager", 
                    "[MediaRiseLog] Model has no skeleton data (jointIndices=${jointIndices != null}, " +
                    "jointWeights=${jointWeights != null})")
            }

            return ModelData(
                vertices = vertexBuffer,
                vertexCount = vertexCount,
                vertexStride = stride,
                hasUV = hasUV,
                jointIndices = jointIndices,
                jointWeights = jointWeights,
                inverseBindMatrices = inverseBindMatrices,
                boneNames = boneNames,
                indexBuffer = indexData?.buffer,
                indexCount = indexData?.count ?: 0,
                indexType = indexData?.type?.let { OpenGLConstants.gltfComponentTypeToGlIndex(it) }
                    ?: OpenGLConstants.INDEX_TYPE_UNSIGNED_SHORT,
                texture = textureData,
                animations = animationClips,
                animationChannels = animationChannels
            )
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "Error parsing GLB mesh", e)
            return null
        }
    }

    /**
     * Парсит анимации из GLB файла
     * 
     * Возвращает пару: список клипов анимации и карту каналов анимации по имени анимации
     * 
     * @param gltf JSON объект GLTF
     * @param accessors Массив accessors
     * @param bufferViews Массив bufferViews
     * @param binBuffer Бинарный буфер данных
     * @param jointNodeIndices Список индексов узлов (nodes) для связи channels с костями
     * @return Пара: список клипов анимации и карта каналов анимации
     */
    private fun parseAnimations(
        gltf: JSONObject,
        accessors: org.json.JSONArray,
        bufferViews: org.json.JSONArray,
        binBuffer: ByteBuffer,
        jointNodeIndices: List<Int>
    ): Pair<List<AnimationClip>, Map<String, List<AnimationChannel>>> {
        val animationArray = gltf.optJSONArray("animations") ?: return Pair(emptyList(), emptyMap())
        val clips = mutableListOf<AnimationClip>()
        val channelsMap = mutableMapOf<String, MutableList<AnimationChannel>>()
        
        android.util.Log.d("AssetManager", "[MediaRiseLog] parseAnimations: found ${animationArray.length()} animations, jointNodeIndices=${jointNodeIndices.size}")

        for (i in 0 until animationArray.length()) {
            val animation = animationArray.optJSONObject(i) ?: continue
            val name = animation.optString("name", "Animation#$i")
            val samplers = animation.optJSONArray("samplers") ?: continue
            val channels = animation.optJSONArray("channels") ?: continue

            var start = Float.MAX_VALUE
            var end = -Float.MAX_VALUE
            val animationChannels = mutableListOf<AnimationChannel>()

            // Парсим samplers для определения диапазона времени
            for (j in 0 until samplers.length()) {
                val sampler = samplers.optJSONObject(j) ?: continue
                val inputAccessorIndex = sampler.optInt("input", -1)
                if (inputAccessorIndex < 0) continue

                val range = readFloatAccessorRange(inputAccessorIndex, accessors, bufferViews, binBuffer)
                if (range != null) {
                    start = minOf(start, range.first)
                    end = maxOf(end, range.second)
                }
            }

            // Парсим channels для получения ключевых кадров
            android.util.Log.d("AssetManager", "[MediaRiseLog] Parsing animation '$name': ${channels.length()} channels, ${samplers.length()} samplers")
            for (j in 0 until channels.length()) {
                val channel = channels.optJSONObject(j) ?: continue
                val target = channel.optJSONObject("target") ?: continue
                val nodeIndex = target.optInt("node", -1)
                val pathStr = target.optString("path", "")
                
                if (nodeIndex < 0 || pathStr.isEmpty()) continue
                
                // Определяем тип трансформации
                val path = when (pathStr) {
                    "translation" -> AnimationPath.TRANSLATION
                    "rotation" -> AnimationPath.ROTATION
                    "scale" -> AnimationPath.SCALE
                    else -> continue
                }
                
                // Находим индекс кости по nodeIndex (ищем в jointNodeIndices)
                val boneIndex = jointNodeIndices.indexOf(nodeIndex)
                if (boneIndex < 0) {
                    android.util.Log.w("AssetManager", "[MediaRiseLog] Could not find bone for node $nodeIndex (jointNodeIndices=${jointNodeIndices.size})")
                    continue
                }
                
                // Получаем sampler для этого channel
                val samplerIndex = channel.optInt("sampler", -1)
                if (samplerIndex < 0 || samplerIndex >= samplers.length()) continue
                
                val sampler = samplers.getJSONObject(samplerIndex)
                val inputAccessorIndex = sampler.optInt("input", -1)
                val outputAccessorIndex = sampler.optInt("output", -1)
                
                if (inputAccessorIndex < 0 || outputAccessorIndex < 0) continue
                
                // Читаем ключевые кадры
                val keyframes = readAnimationKeyframes(
                    inputAccessorIndex,
                    outputAccessorIndex,
                    path,
                    accessors,
                    bufferViews,
                    binBuffer
                )
                
                if (keyframes.isNotEmpty()) {
                    animationChannels.add(AnimationChannel(boneIndex, path, keyframes))
                    android.util.Log.d("AssetManager", 
                        "[MediaRiseLog] Added channel: boneIndex=$boneIndex, path=$pathStr, keyframes=${keyframes.size}")
                } else {
                    android.util.Log.w("AssetManager", 
                        "[MediaRiseLog] Failed to read keyframes for boneIndex=$boneIndex, path=$pathStr")
                }
            }

            if (start <= end && start != Float.MAX_VALUE) {
                clips += AnimationClip(name = name, start = start, end = end)
                if (animationChannels.isNotEmpty()) {
                    channelsMap[name] = animationChannels
                    android.util.Log.d("AssetManager", 
                        "[MediaRiseLog] Parsed animation '$name': ${animationChannels.size} channels, " +
                        "${animationChannels.sumOf { it.keyframes.size }} keyframes")
                }
            }
        }
        return Pair(clips, channelsMap)
    }
    
    /**
     * Читает ключевые кадры анимации из accessors
     * 
     * @param inputAccessorIndex Индекс accessor с временными метками
     * @param outputAccessorIndex Индекс accessor со значениями трансформации
     * @param path Тип трансформации
     * @param accessors Массив accessors
     * @param bufferViews Массив bufferViews
     * @param binBuffer Бинарный буфер данных
     * @return Список ключевых кадров
     */
    private fun readAnimationKeyframes(
        inputAccessorIndex: Int,
        outputAccessorIndex: Int,
        path: AnimationPath,
        accessors: org.json.JSONArray,
        bufferViews: org.json.JSONArray,
        binBuffer: ByteBuffer
    ): List<AnimationKeyframe> {
        try {
            // Читаем временные метки
            val inputAccessor = accessors.getJSONObject(inputAccessorIndex)
            val inputBufferView = bufferViews.getJSONObject(inputAccessor.getInt("bufferView"))
            val inputByteOffset = inputBufferView.optInt("byteOffset", 0) + inputAccessor.optInt("byteOffset", 0)
            val inputCount = inputAccessor.getInt("count")
            
            val inputBuffer = binBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            inputBuffer.position(inputByteOffset)
            val times = FloatArray(inputCount)
            inputBuffer.asFloatBuffer().get(times)
            
            // Читаем значения трансформации
            val outputAccessor = accessors.getJSONObject(outputAccessorIndex)
            val outputBufferView = bufferViews.getJSONObject(outputAccessor.getInt("bufferView"))
            val outputByteOffset = outputBufferView.optInt("byteOffset", 0) + outputAccessor.optInt("byteOffset", 0)
            val outputCount = outputAccessor.getInt("count")
            val outputType = outputAccessor.optString("type", "")
            
            // Определяем количество компонентов на значение из типа accessor
            // В GLTF, output accessor для анимации имеет type "VEC3" или "VEC4"
            // Если type не указан, используем path для определения
            val componentsPerValue = when {
                outputType == "VEC3" -> 3
                outputType == "VEC4" -> 4
                outputType == "SCALAR" -> 1
                else -> when (path) {
                    AnimationPath.TRANSLATION, AnimationPath.SCALE -> 3  // vec3
                    AnimationPath.ROTATION -> 4  // quaternion
                }
            }
            
            // В GLTF, count в accessor - это количество элементов, а не ключевых кадров
            // Для rotation: если outputCount=77 и type=VEC4, то это 77 quaternions = 77 ключевых кадров
            // Для translation: если outputCount=39 и type=VEC3, то это 39 vec3 = 39 ключевых кадров
            // Но если в файле count указан как количество ключевых кадров, то нужно умножить на componentsPerValue
            
            // Проверяем, соответствует ли outputCount ожидаемому количеству элементов
            val expectedOutputCount = inputCount * componentsPerValue
            
            // Определяем, как интерпретировать outputCount
            // Если outputCount == inputCount, то это количество ключевых кадров (неправильно, но так в файле)
            // Если outputCount == inputCount * componentsPerValue, то это количество элементов (правильно)
            val (keyframeCount, actualOutputCount) = if (outputCount == inputCount) {
                // outputCount указан как количество ключевых кадров (неправильно)
                android.util.Log.d("AssetManager", 
                    "[MediaRiseLog] outputCount=$outputCount equals inputCount=$inputCount, treating as keyframe count")
                Pair(inputCount, inputCount * componentsPerValue)
            } else if (outputCount == expectedOutputCount) {
                // outputCount указан как количество элементов (правильно)
                Pair(inputCount, outputCount)
            } else {
                // Несоответствие - вычисляем из outputCount
                val calculatedKeyframes = if (componentsPerValue > 0) {
                    outputCount / componentsPerValue
                } else {
                    inputCount
                }
                android.util.Log.w("AssetManager", 
                    "[MediaRiseLog] Mismatch: inputCount=$inputCount, outputCount=$outputCount, expected=$expectedOutputCount, type=$outputType, path=$path, calculatedKeyframes=$calculatedKeyframes")
                Pair(minOf(inputCount, calculatedKeyframes), outputCount)
            }
            
            // Проверяем, что у нас достаточно данных для чтения
            if (actualOutputCount <= 0 || keyframeCount <= 0) {
                android.util.Log.w("AssetManager", 
                    "[MediaRiseLog] Invalid counts: keyframeCount=$keyframeCount, actualOutputCount=$actualOutputCount, inputCount=$inputCount, outputCount=$outputCount")
                return emptyList()
            }
            
            val outputBuffer = binBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            outputBuffer.position(outputByteOffset)
            val values = FloatArray(actualOutputCount)
            outputBuffer.asFloatBuffer().get(values)
            
            android.util.Log.d("AssetManager", 
                "[MediaRiseLog] Reading keyframes: keyframeCount=$keyframeCount, actualOutputCount=$actualOutputCount, componentsPerValue=$componentsPerValue, path=$path")
            
            // Создаем ключевые кадры
            val keyframes = mutableListOf<AnimationKeyframe>()
            for (i in 0 until keyframeCount) {
                val time = times[i]
                val valueStart = i * componentsPerValue
                
                // Проверяем, что у нас достаточно данных
                if (valueStart + componentsPerValue > actualOutputCount) {
                    android.util.Log.w("AssetManager", 
                        "[MediaRiseLog] Not enough output data for keyframe $i: valueStart=$valueStart, componentsPerValue=$componentsPerValue, actualOutputCount=$actualOutputCount")
                    break
                }
                
                val frameValues = FloatArray(4) // Всегда 4 для совместимости с C++
                
                when (path) {
                    AnimationPath.TRANSLATION, AnimationPath.SCALE -> {
                        frameValues[0] = values[valueStart + 0]
                        frameValues[1] = values[valueStart + 1]
                        frameValues[2] = values[valueStart + 2]
                        frameValues[3] = 0.0f
                    }
                    AnimationPath.ROTATION -> {
                        frameValues[0] = values[valueStart + 0]
                        frameValues[1] = values[valueStart + 1]
                        frameValues[2] = values[valueStart + 2]
                        frameValues[3] = values[valueStart + 3]
                    }
                }
                
                keyframes.add(AnimationKeyframe(time, frameValues))
            }
            
            android.util.Log.d("AssetManager", 
                "[MediaRiseLog] Created ${keyframes.size} keyframes for path=$path (expected $keyframeCount)")
            
            // Сортируем по времени (на всякий случай)
            return keyframes.sortedBy { it.time }
        } catch (e: Exception) {
            android.util.Log.e("AssetManager", "[MediaRiseLog] Error reading animation keyframes", e)
            return emptyList()
        }
    }

    private fun readFloatAccessorRange(
        accessorIndex: Int,
        accessors: org.json.JSONArray,
        bufferViews: org.json.JSONArray,
        binBuffer: ByteBuffer
    ): Pair<Float, Float>? {
        val accessor = accessors.optJSONObject(accessorIndex) ?: return null
        val bufferViewIndex = accessor.optInt("bufferView", -1)
        if (bufferViewIndex < 0) return null
        val bufferView = bufferViews.optJSONObject(bufferViewIndex) ?: return null

        val componentType = accessor.optInt("componentType", -1)
        if (componentType != 5126) return null

        val count = accessor.optInt("count", 0)
        if (count <= 0) return null

        val offset = bufferView.optInt("byteOffset", 0) + accessor.optInt("byteOffset", 0)
        val duplicate = binBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        duplicate.position(offset)

        val values = FloatArray(count)
        duplicate.asFloatBuffer().get(values)

        val minVal = values.minOrNull() ?: return null
        val maxVal = values.maxOrNull() ?: return null

        return Pair(minVal, maxVal)
    }

    private fun loadBaseColorTexture(
        gltf: JSONObject,
        bufferViews: JSONArray,
        binBuffer: ByteBuffer
    ): TextureData? {
        val materials = gltf.optJSONArray("materials") ?: return null
        val textures = gltf.optJSONArray("textures") ?: return null
        val images = gltf.optJSONArray("images") ?: return null

        for (i in 0 until materials.length()) {
            val material = materials.optJSONObject(i) ?: continue
            val pbr = material.optJSONObject("pbrMetallicRoughness") ?: continue
            val baseColorTexture = pbr.optJSONObject("baseColorTexture") ?: continue
            val textureIndex = baseColorTexture.optInt("index", -1)
            if (textureIndex < 0 || textureIndex >= textures.length()) continue

            val texture = textures.optJSONObject(textureIndex) ?: continue
            val imageIndex = texture.optInt("source", -1)
            if (imageIndex < 0 || imageIndex >= images.length()) continue

            val image = images.optJSONObject(imageIndex) ?: continue
            val imageBytes = extractImageBytes(image, bufferViews, binBuffer) ?: continue
            val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: continue
            val rgbaData = convertBitmapToRgba(bitmap)
            return TextureData(rgbaData, bitmap.width, bitmap.height)
        }
        return null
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

    private fun extractImageBytes(
        image: JSONObject,
        bufferViews: JSONArray,
        binBuffer: ByteBuffer
    ): ByteArray? {
        if (image.has("bufferView")) {
            val bufferViewIndex = image.optInt("bufferView", -1)
            if (bufferViewIndex < 0 || bufferViewIndex >= bufferViews.length()) return null
            val bufferView = bufferViews.optJSONObject(bufferViewIndex) ?: return null
            val offset = bufferView.optInt("byteOffset", 0)
            val length = bufferView.optInt("byteLength", 0)
            if (length <= 0) return null

            val duplicate = binBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            duplicate.position(offset)
            val bytes = ByteArray(length)
            duplicate.get(bytes)
            return bytes
        }

        val uri = image.optString("uri", null) ?: return null
        return if (uri.startsWith("data:")) {
            val base64Index = uri.indexOf("base64,")
            if (base64Index != -1) {
                val encoded = uri.substring(base64Index + 7)
                Base64.decode(encoded, Base64.DEFAULT)
            } else null
        } else {
            // External file references are not supported
            null
        }
    }

    private fun convertBitmapToRgba(srcBitmap: Bitmap): ByteArray {
        val bitmap = if (srcBitmap.config != Bitmap.Config.ARGB_8888) {
            srcBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: srcBitmap
        } else {
            srcBitmap
        }

        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val rgba = ByteArray(pixels.size * 4)
        for (i in pixels.indices) {
            val color = pixels[i]
            val base = i * 4
            rgba[base] = ((color shr 16) and 0xFF).toByte() // R
            rgba[base + 1] = ((color shr 8) and 0xFF).toByte() // G
            rgba[base + 2] = (color and 0xFF).toByte() // B
            rgba[base + 3] = ((color shr 24) and 0xFF).toByte() // A
        }

        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
        if (bitmap !== srcBitmap && !srcBitmap.isRecycled) {
            srcBitmap.recycle()
        }
        return rgba
    }
}
