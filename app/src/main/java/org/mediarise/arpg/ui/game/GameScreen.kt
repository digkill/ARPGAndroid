package org.mediarise.arpg.ui.game

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.mediarise.arpg.data.Character
import org.mediarise.arpg.framework.assets.AssetManager
import org.mediarise.arpg.framework.engine.GameEngine
import org.mediarise.arpg.framework.graphics.vulkan.VulkanRenderer
import org.mediarise.arpg.ui.game.components.*
import kotlin.math.atan2

@Composable
fun GameScreen(
    character: Character,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Framework - C++ движок для игровой логики
    val assetManager = remember { AssetManager(context) }
    val gameEngine = remember { 
        GameEngine()
    }
    
    DisposableEffect(gameEngine) {
        onDispose { 
            gameEngine.destroy()
        }
    }
    
    val renderer = remember { VulkanRenderer(context) }

    var heroObjectHandle by remember { mutableStateOf<Long>(0L) }
    var heroPosition by remember { mutableStateOf(Triple(0f, 2f, 0f)) }
    var isLoading by remember { mutableStateOf(true) }

    // Асинхронная загрузка мира + героя через C++ движок
    LaunchedEffect(character) {
        isLoading = true
        gameEngine.clearScene()

        // === 1. Загрузка мира ===
        val worldPath = character.world?.modelPath?.takeIf { it.isNotBlank() }
        if (worldPath != null) {
            loadModelAsync(assetManager, worldPath) { modelData: AssetManager.ModelData? ->
                coroutineScope.launch(Dispatchers.Main) {
                    if (modelData != null) {
                        val worldObjHandle = gameEngine.createGameObject("World")
                        // Конвертируем FloatBuffer в FloatArray
                        val verticesArray = FloatArray(modelData.vertexCount * 3)
                        modelData.vertices.duplicate().apply {
                            position(0)
                            get(verticesArray)
                        }
                        
                        val indicesArray = modelData.indexBuffer?.let {
                            val indices = IntArray(modelData.indexCount)
                            val byteBuffer = when {
                                it is java.nio.ByteBuffer -> {
                                    it.duplicate().order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                }
                                it is java.nio.ShortBuffer -> {
                                    // Конвертируем ShortBuffer в ByteBuffer
                                    val shorts = ShortArray(it.remaining())
                                    val dup = it.duplicate()
                                    dup.get(shorts)
                                    val bytes = ByteArray(shorts.size * 2)
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(shorts)
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                }
                                it is java.nio.IntBuffer -> {
                                    // Конвертируем IntBuffer в ByteBuffer
                                    val ints = IntArray(it.remaining())
                                    val dup = it.duplicate()
                                    dup.get(ints)
                                    val bytes = ByteArray(ints.size * 4)
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(ints)
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                }
                                else -> {
                                    // Для других типов - пытаемся прочитать как ByteBuffer
                                    val bytes = ByteArray(it.remaining())
                                    val dup = it.duplicate()
                                    if (dup is java.nio.ByteBuffer) {
                                        dup.get(bytes)
                                    } else {
                                        // Если не ByteBuffer, создаем пустой массив
                                        bytes.fill(0)
                                    }
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                }
                            }
                            
                            when (modelData.indexType) {
                                5123 -> { // GL_UNSIGNED_SHORT
                                    val shortBuffer = byteBuffer.asShortBuffer()
                                    for (i in 0 until modelData.indexCount) {
                                        indices[i] = shortBuffer[i].toInt() and 0xFFFF
                                    }
                                }
                                5125 -> { // GL_UNSIGNED_INT
                                    val intBuffer = byteBuffer.asIntBuffer()
                                    intBuffer.get(indices)
                                }
                                else -> {
                                    // По умолчанию пытаемся как Int
                                    val intBuffer = byteBuffer.asIntBuffer()
                                    intBuffer.get(indices)
                                }
                            }
                            indices
                        }
                        
                        gameEngine.setObjectModelData(
                            worldObjHandle,
                            verticesArray,
                            modelData.vertexCount,
                            indicesArray,
                            modelData.indexCount
                        )
                        gameEngine.setObjectScale(worldObjHandle, 1f)
                        gameEngine.setObjectPosition(worldObjHandle, 0f, 0f, 0f)
                        gameEngine.setObjectVisible(worldObjHandle, true)
                        Log.d("GameScreen", "World loaded: $worldPath (${modelData.vertexCount} verts)")
                    } else {
                        Log.e("GameScreen", "Failed to load world: $worldPath")
                    }
                }
            }
        }

        // === 2. Загрузка героя ===
        val hero = character.hero
        val heroPath = hero?.modelPath?.takeIf { it.isNotBlank() }
        if (heroPath != null) {
            loadModelAsync(assetManager, heroPath) { modelData: AssetManager.ModelData? ->
                coroutineScope.launch(Dispatchers.Main) {
                    if (modelData != null) {
                        val heroObjHandle = gameEngine.createGameObject(hero?.name ?: "Hero")
                        // Конвертируем FloatBuffer в FloatArray
                        val verticesArray = FloatArray(modelData.vertexCount * 3)
                        modelData.vertices.duplicate().apply {
                            position(0)
                            get(verticesArray)
                        }
                        
                        val indicesArray = modelData.indexBuffer?.let {
                            val indices = IntArray(modelData.indexCount)
                            val byteBuffer = when {
                                it is java.nio.ByteBuffer -> {
                                    it.duplicate().order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                }
                                it is java.nio.ShortBuffer -> {
                                    // Конвертируем ShortBuffer в ByteBuffer
                                    val shorts = ShortArray(it.remaining())
                                    val dup = it.duplicate()
                                    dup.get(shorts)
                                    val bytes = ByteArray(shorts.size * 2)
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(shorts)
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                }
                                it is java.nio.IntBuffer -> {
                                    // Конвертируем IntBuffer в ByteBuffer
                                    val ints = IntArray(it.remaining())
                                    val dup = it.duplicate()
                                    dup.get(ints)
                                    val bytes = ByteArray(ints.size * 4)
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(ints)
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                }
                                else -> {
                                    // Для других типов - пытаемся прочитать как ByteBuffer
                                    val bytes = ByteArray(it.remaining())
                                    val dup = it.duplicate()
                                    if (dup is java.nio.ByteBuffer) {
                                        dup.get(bytes)
                                    } else {
                                        // Если не ByteBuffer, создаем пустой массив
                                        bytes.fill(0)
                                    }
                                    java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                }
                            }
                            
                            when (modelData.indexType) {
                                5123 -> { // GL_UNSIGNED_SHORT
                                    val shortBuffer = byteBuffer.asShortBuffer()
                                    for (i in 0 until modelData.indexCount) {
                                        indices[i] = shortBuffer[i].toInt() and 0xFFFF
                                    }
                                }
                                5125 -> { // GL_UNSIGNED_INT
                                    val intBuffer = byteBuffer.asIntBuffer()
                                    intBuffer.get(indices)
                                }
                                else -> {
                                    // По умолчанию пытаемся как Int
                                    val intBuffer = byteBuffer.asIntBuffer()
                                    intBuffer.get(indices)
                                }
                            }
                            indices
                        }
                        
                        gameEngine.setObjectModelData(
                            heroObjHandle,
                            verticesArray,
                            modelData.vertexCount,
                            indicesArray,
                            modelData.indexCount
                        )
                        gameEngine.setObjectPosition(heroObjHandle, 0f, 2f, 0f)
                        gameEngine.setObjectScale(heroObjHandle, 2f)
                        gameEngine.setObjectVisible(heroObjHandle, true)
                        heroObjectHandle = heroObjHandle
                        heroPosition = Triple(0f, 2f, 0f)
                        Log.d("GameScreen", "Hero model loaded: $heroPath (${modelData.vertexCount} verts)")
                    } else {
                        Log.e("GameScreen", "Failed to load hero model: $heroPath")
                    }
                    isLoading = false
                }
            }
        } else {
            Log.w("GameScreen", "No hero or hero model path")
            isLoading = false
        }
    }
    
    // Обновление движка каждый кадр
    LaunchedEffect(Unit) {
        while (true) {
            gameEngine.update(0.016f) // ~60 FPS
            delay(16)
        }
    }

    // Связываем движок с рендерером
    LaunchedEffect(gameEngine) {
        renderer.setGameEngine(gameEngine)
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        // 3D рендер
        Game3DView(
            renderer = renderer,
            modifier = Modifier.fillMaxSize()
        )

        // Индикатор загрузки
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = androidx.compose.ui.graphics.Color.White
            )
        }

        // === UI панели ===
        CharacterStatsPanel(
            character = character,
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
        )

        Minimap(
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).size(100.dp)
        )

        InventoryPanel(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp, top = 120.dp)
        )

        SkillsPanel(
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )

        // Джойстики управления
        JoystickControls(
            onMove = { x: Float, y: Float ->
                if (heroObjectHandle != 0L) {
                    val speed = 0.15f
                    val dx = x * speed
                    val dz = -y * speed

                    // Обновляем позицию
                    val (currentX, currentY, currentZ) = heroPosition
                    val newX = currentX + dx
                    val newY = currentY
                    val newZ = currentZ + dz
                    
                    heroPosition = Triple(newX, newY, newZ)
                    gameEngine.setObjectPosition(heroObjectHandle, newX, newY, newZ)

                    // Поворот в сторону движения
                    if (dx != 0f || dz != 0f) {
                        val angle = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                        gameEngine.setObjectRotation(heroObjectHandle, 0f, angle, 0f)
                    }

                    // Камера следует за героем
                    gameEngine.setCameraTarget(newX, newY + 3f, newZ)
                }
            },
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Асинхронная загрузка модели с fallback и логированием
// ─────────────────────────────────────────────────────────────────────────────
private fun loadModelAsync(
    assetManager: AssetManager,
    rawPath: String,
    onResult: (AssetManager.ModelData?) -> Unit
) {
    CoroutineScope(Dispatchers.IO).launch {
        try {
            // Убираем возможные префиксы и нормализуем путь
            var path = rawPath.trim()
                .removePrefix("file:///android_asset/")
                .removePrefix("assets/")
                .removePrefix("/")

            // Если путь не содержит папку — добавляем models/
            if (!path.contains("/")) {
                path = "models/$path"
            }

            Log.d("AssetLoad", "Attempting to load model from assets: $path")

            var modelData = assetManager.getModel(path)

            // Пробуем альтернативные варианты, если не нашёл
            if (modelData == null && !path.startsWith("models/")) {
                modelData = assetManager.getModel("models/$path")
            }
            if (modelData == null) {
                modelData = assetManager.getModel(rawPath) // на всякий случай оригинал
            }

            withContext(Dispatchers.Main) {
                onResult(modelData)
            }
        } catch (e: Exception) {
            Log.e("AssetLoad", "Error loading model $rawPath", e)
            withContext(Dispatchers.Main) {
                onResult(null)
            }
        }
    }
}
