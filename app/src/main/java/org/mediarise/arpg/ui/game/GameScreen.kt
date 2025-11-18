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
import org.mediarise.arpg.framework.core.GameObject
import org.mediarise.arpg.framework.core.GameScene
import org.mediarise.arpg.framework.graphics.GridObject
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

    // Framework
    val assetManager = remember { AssetManager(context) }
    val scene = remember { GameScene() }
    val renderer = remember { VulkanRenderer(context) }

    var heroObject by remember { mutableStateOf<GameObject?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // Асинхронная загрузка мира + героя
    LaunchedEffect(character) {
        isLoading = true
        scene.clear()

        // === 1. Загрузка мира ===
        val worldPath = character.world?.modelPath?.takeIf { it.isNotBlank() }
        if (worldPath != null) {
            loadModelAsync(assetManager, worldPath) { modelData: AssetManager.ModelData? ->
                coroutineScope.launch(Dispatchers.Main) {
                    if (modelData != null) {
                        val worldObj = GameObject("World").apply {
                            this.modelData = modelData
                            transform.setScale(1f)
                            transform.setPosition(0f, 0f, 0f)
                            isVisible = true
                        }
                        scene.add(worldObj)
                        Log.d("GameScreen", "World loaded: $worldPath (${modelData.vertexCount} verts)")
                    } else {
                        Log.e("GameScreen", "Failed to load world: $worldPath → using grid")
                        scene.add(GridObject())
                    }
                    renderer.setScene(scene)
                }
            }
        } else {
            // Если мира нет — сразу сетка
            scene.add(GridObject())
            renderer.setScene(scene)
        }

        // === 2. Загрузка героя ===
        val hero = character.hero
        val heroPath = hero?.modelPath?.takeIf { it.isNotBlank() }
        if (heroPath != null) {
            loadModelAsync(assetManager, heroPath) { modelData: AssetManager.ModelData? ->
                coroutineScope.launch(Dispatchers.Main) {
                    val hObj = if (modelData != null) {
                        GameObject(hero?.name ?: "Hero").apply {
                            this.modelData = modelData
                            transform.setPosition(0f, 2f, 0f)
                            transform.setScale(2f)
                            isVisible = true
                        }.also {
                            Log.d("GameScreen", "Hero model loaded: $heroPath (${modelData.vertexCount} verts)")
                        }
                    } else {
                        Log.e("GameScreen", "Failed to load hero model: $heroPath")
                        null
                    }

                    if (hObj != null) {
                        scene.add(hObj)
                        heroObject = hObj
                    }
                    renderer.setScene(scene)
                    isLoading = false
                }
            }
        } else {
            // Нет данных о герое
            Log.w("GameScreen", "No hero or hero model path")
            renderer.setScene(scene)
            isLoading = false
        }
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
                heroObject?.let { obj ->
                    val speed = 0.15f
                    val dx = x * speed
                    val dz = -y * speed

                    obj.transform.posX += dx
                    obj.transform.posZ += dz

                    // Поворот в сторону движения
                    if (dx != 0f || dz != 0f) {
                        val angle = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                        obj.transform.rotY = angle
                    }

                    // Камера следует за героем (смещение вверх для вида от третьего лица)
                    renderer.setCameraTarget(
                        obj.transform.posX,
                        obj.transform.posY + 3f,
                        obj.transform.posZ
                    )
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