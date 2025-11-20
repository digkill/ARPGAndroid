package org.mediarise.arpg.ui.game.scene

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mediarise.arpg.data.HeroAnimation
import org.mediarise.arpg.framework.assets.AssetManager
import org.mediarise.arpg.framework.graphics.opengl.OpenGLConstants
import org.mediarise.arpg.framework.engine.GameEngine
import org.mediarise.arpg.ui.game.scene.AnimationResolver.buildClipMap
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.IntBuffer
import java.nio.ShortBuffer

/**
 * Вспомогательные методы для загрузки моделей и подготовки данных перед передачей в движок.
 */
fun loadModelAsync(
    scope: CoroutineScope,
    assetManager: AssetManager,
    rawPath: String,
    cache: MutableMap<String, PreparedModel>,
    onResult: (PreparedModel?) -> Unit
) {
    scope.launch(Dispatchers.IO) {
        val normalizedPath = normalizeAssetPath(rawPath)
        try {
            cache[normalizedPath]?.let { cached ->
                withContext(Dispatchers.Main) {
                    onResult(cached)
                }
                return@launch
            }

            Log.d("AssetLoad", "Attempting to load model from assets: $normalizedPath (original: $rawPath)")
            val modelData = assetManager.getModel(normalizedPath) ?: assetManager.getModel(rawPath)

            if (modelData == null) {
                Log.e("AssetLoad", "Model not found. Tried paths: 1) $normalizedPath 2) $rawPath")
                withContext(Dispatchers.Main) {
                    onResult(null)
                }
                return@launch
            }

            Log.d(
                "AssetLoad",
                "Model loaded successfully: $normalizedPath (${modelData.vertexCount} vertices, ${modelData.indexCount} indices)"
            )

        val prepared = prepareModelData(modelData)
        cache[normalizedPath] = prepared

        withContext(Dispatchers.Main) {
            if (prepared.animations.isNotEmpty()) {
                Log.d("AssetLoad", "Animated clips for '$normalizedPath': ${prepared.animations.map { it.name }}")
            }
            onResult(prepared)
        }
        } catch (e: Exception) {
            Log.e("AssetLoad", "Error loading model $normalizedPath", e)
            withContext(Dispatchers.Main) {
                onResult(null)
            }
        }
    }
}

private suspend fun prepareModelData(modelData: AssetManager.ModelData): PreparedModel {
    return withContext(Dispatchers.Default) {
        val verticesArray = FloatArray(modelData.vertexCount * modelData.vertexStride)
        modelData.vertices.duplicate().apply {
            position(0)
            get(verticesArray)
        }

        val indicesArray = convertIndexBuffer(
            modelData.indexBuffer,
            modelData.indexCount,
            modelData.indexType
        )

        val animationClips = modelData.animations
        val animationMap = buildClipMap(animationClips).toMutableMap()
        
        // Логируем все доступные анимации для отладки
        android.util.Log.d("ModelUtilities", "[MediaRiseLog] Available animations in model: ${animationClips.map { it.name }.joinToString(", ")}")
        
        // Ищем анимацию walk: "Armature|Armature|mixamo.com|Layer0" (как указал пользователь)
        animationClips.firstOrNull { it.name.equals("Armature|Armature|mixamo.com|Layer0", ignoreCase = true) }
            ?.let { clip ->
                animationMap.putIfAbsent(HeroAnimation.WALKING, clip.name)
                android.util.Log.d("ModelUtilities", "[MediaRiseLog] Mapped WALKING to '${clip.name}'")
            }
        // Если не нашли точное совпадение, ищем по "walk"
        if (!animationMap.containsKey(HeroAnimation.WALKING)) {
            animationClips.firstOrNull { it.name.contains("walk", ignoreCase = true) }
                ?.let { clip ->
                    animationMap.putIfAbsent(HeroAnimation.WALKING, clip.name)
                    android.util.Log.d("ModelUtilities", "[MediaRiseLog] Mapped WALKING to '${clip.name}' (by 'walk' search)")
                }
        }
        
        // Ищем анимацию idle (может быть что-то с "idle" или другая анимация)
        animationClips.firstOrNull { it.name.contains("idle", ignoreCase = true) }
            ?.let { clip ->
                animationMap.putIfAbsent(HeroAnimation.IDLE, clip.name)
                android.util.Log.d("ModelUtilities", "[MediaRiseLog] Mapped IDLE to '${clip.name}'")
            }
        // Если не нашли по "idle", пробуем первую анимацию как fallback
        if (!animationMap.containsKey(HeroAnimation.IDLE) && animationClips.isNotEmpty()) {
            val firstClip = animationClips.first()
            animationMap.putIfAbsent(HeroAnimation.IDLE, firstClip.name)
            android.util.Log.d("ModelUtilities", "[MediaRiseLog] Mapped IDLE to first animation '${firstClip.name}' (fallback)")
        }

        PreparedModel(
            vertices = verticesArray,
            vertexCount = modelData.vertexCount,
            vertexStride = modelData.vertexStride,
            jointIndices = modelData.jointIndices,
            jointWeights = modelData.jointWeights,
            inverseBindMatrices = modelData.inverseBindMatrices,
            boneNames = modelData.boneNames,
            indices = indicesArray,
            indexCount = modelData.indexCount,
            texture = modelData.texture,
            animations = animationClips,
            animationMap = animationMap,
            animationChannels = modelData.animationChannels
        )
    }
}

private fun convertIndexBuffer(
    buffer: Buffer?,
    indexCount: Int,
    indexType: Int
): IntArray? {
    if (buffer == null || indexCount <= 0) return null

    return when (indexType) {
        OpenGLConstants.INDEX_TYPE_UNSIGNED_INT -> {
            val intBuffer = when (buffer) {
                is IntBuffer -> buffer.duplicate().apply { position(0) }
                is ByteBuffer -> buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN).asIntBuffer()
                else -> null
            } ?: return null
            if (intBuffer.remaining() < indexCount) return null
            IntArray(indexCount).apply { intBuffer.get(this) }
        }
        else -> {
            val shortBuffer = when (buffer) {
                is ShortBuffer -> buffer.duplicate().apply { position(0) }
                is ByteBuffer -> buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                else -> null
            } ?: return null
            if (shortBuffer.remaining() < indexCount) return null
            val temp = ShortArray(indexCount)
            shortBuffer.get(temp)
            IntArray(indexCount) { idx -> temp[idx].toInt() and 0xFFFF }
        }
    }
}

fun normalizeAssetPath(rawPath: String): String {
    var path = rawPath.trim()
        .removePrefix("file:///android_asset/")
        .removePrefix("assets/")
        .removePrefix("/")

    if (!path.contains("/")) {
        path = "models/$path"
    }
    return path
}

fun uploadModelToEngine(
    gameEngine: GameEngine,
    objectHandle: Long,
    modelData: PreparedModel
) {
    // Логируем информацию о модели перед загрузкой
    android.util.Log.d("ModelUtilities", "[MediaRiseLog] Uploading model to engine:")
    android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Vertices: ${modelData.vertexCount}, stride: ${modelData.vertexStride}")
    android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Indices: ${modelData.indexCount}")
    android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Joint indices: ${modelData.jointIndices?.size ?: 0}")
    android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Joint weights: ${modelData.jointWeights?.size ?: 0}")
    android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Inverse bind matrices: ${modelData.inverseBindMatrices?.size ?: 0} (${(modelData.inverseBindMatrices?.size ?: 0) / 16} bones)")
    android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Bone names: ${modelData.boneNames.size}")
    android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Animations: ${modelData.animations.size}")
    android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Animation channels: ${modelData.animationChannels.size}")
    
    gameEngine.setObjectModelData(
        objectHandle,
        modelData.vertices,
        modelData.vertexCount,
        modelData.vertexStride,
        modelData.jointIndices,
        modelData.jointWeights,
        modelData.inverseBindMatrices,
        modelData.boneNames.toTypedArray(),
        modelData.indices,
        modelData.indexCount
    )
    // Устанавливаем текстуру (если есть)
    if (modelData.texture != null) {
        android.util.Log.d("ModelUtilities", "[MediaRiseLog] Setting texture for object (width=${modelData.texture.width}, height=${modelData.texture.height})")
        gameEngine.setObjectTexture(objectHandle, modelData.texture)
    } else {
        android.util.Log.w("ModelUtilities", "[MediaRiseLog] No texture in model data - model will be rendered without texture")
    }
    if (modelData.animations.isNotEmpty()) {
        android.util.Log.d("ModelUtilities", "[MediaRiseLog] Setting ${modelData.animations.size} animation clips for object")
        modelData.animations.forEach { clip ->
            android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Clip: '${clip.name}' (${clip.start} - ${clip.end})")
        }
        gameEngine.setObjectAnimationClips(objectHandle, modelData.animations)
    } else {
        android.util.Log.w("ModelUtilities", "[MediaRiseLog] No animations in model data!")
    }
    
    // Передаем каналы анимации (ключевые кадры) в движок
    if (modelData.animationChannels.isNotEmpty()) {
        android.util.Log.d("ModelUtilities", "[MediaRiseLog] Setting ${modelData.animationChannels.size} animation channel groups for object")
        modelData.animationChannels.forEach { (animName, channels) ->
            val totalKeyframes = channels.sumOf { it.keyframes.size }
            android.util.Log.d("ModelUtilities", "[MediaRiseLog]   - Animation '$animName': ${channels.size} channels, $totalKeyframes keyframes")
            
            // Логируем детали по каналам
            channels.forEachIndexed { idx, channel ->
                android.util.Log.d("ModelUtilities", "[MediaRiseLog]     Channel $idx: boneIndex=${channel.boneIndex}, path=${channel.path}, keyframes=${channel.keyframes.size}")
            }
            
            try {
                gameEngine.setObjectAnimationChannels(objectHandle, animName, channels)
                android.util.Log.d("ModelUtilities", "[MediaRiseLog] Successfully set channels for '$animName'")
            } catch (e: Exception) {
                android.util.Log.e("ModelUtilities", "[MediaRiseLog] Error setting channels for '$animName'", e)
            }
        }
    } else {
        android.util.Log.w("ModelUtilities", "[MediaRiseLog] No animation channels in model data! (animations=${modelData.animations.size})")
        android.util.Log.w("ModelUtilities", "[MediaRiseLog] Animation clips: ${modelData.animations.map { it.name }.joinToString(", ")}")
    }
}

data class PreparedModel(
    val vertices: FloatArray,
    val vertexCount: Int,
    val vertexStride: Int,
    val jointIndices: ShortArray? = null,
    val jointWeights: FloatArray? = null,
    val inverseBindMatrices: FloatArray? = null,
    val boneNames: List<String> = emptyList(),
    val indices: IntArray?,
    val indexCount: Int,
    val texture: AssetManager.TextureData?,
    val animations: List<AssetManager.AnimationClip>,
    val animationMap: Map<HeroAnimation, String>,
    val animationChannels: Map<String, List<AssetManager.AnimationChannel>> = emptyMap()
) {
    fun clipFor(animation: HeroAnimation): String? = animationMap[animation]
}

data class ModelBounds(
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val minZ: Float,
    val maxZ: Float
) {
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f
}

fun computeModelBounds(model: PreparedModel): ModelBounds? {
    if (model.vertexCount <= 0 || model.vertexStride < 3 || model.vertices.isEmpty()) return null
    var minX = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    var minZ = Float.MAX_VALUE
    var maxZ = -Float.MAX_VALUE
    val stride = model.vertexStride
    var idx = 0
    repeat(model.vertexCount) {
        val x = model.vertices[idx]
        val y = model.vertices[idx + 1]
        val z = model.vertices[idx + 2]
        if (x < minX) minX = x
        if (x > maxX) maxX = x
        if (y < minY) minY = y
        if (y > maxY) maxY = y
        if (z < minZ) minZ = z
        if (z > maxZ) maxZ = z
        idx += stride
    }
    if (minX == Float.MAX_VALUE) return null
    return ModelBounds(minX, maxX, minY, maxY, minZ, maxZ)
}
