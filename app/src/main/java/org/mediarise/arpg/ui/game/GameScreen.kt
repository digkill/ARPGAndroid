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
import org.mediarise.arpg.data.HeroAnimation
import org.mediarise.arpg.framework.assets.AssetManager
import org.mediarise.arpg.framework.engine.GameEngine
import org.mediarise.arpg.framework.graphics.opengl.OpenGLConstants
import org.mediarise.arpg.framework.graphics.opengl.OpenGLRenderer
import org.mediarise.arpg.framework.kit.GameFramework
import org.mediarise.arpg.ui.game.components.*
import org.mediarise.arpg.ui.game.scene.PreparedModel
import org.mediarise.arpg.ui.game.scene.computeModelBounds
import org.mediarise.arpg.ui.game.scene.createPlaneObject
import org.mediarise.arpg.ui.game.scene.loadModelAsync
import org.mediarise.arpg.ui.game.scene.normalizeAssetPath
import org.mediarise.arpg.ui.game.scene.uploadModelToEngine
import kotlin.math.abs
import kotlin.math.atan2

@Composable
fun GameScreen(
    character: Character,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val assetManager = remember { AssetManager(context) }
    val gameEngine = remember { GameEngine() }
    val preparedModelCache = remember { mutableMapOf<String, PreparedModel>() }
    val framework = remember { GameFramework(gameEngine, assetManager, coroutineScope, preparedModelCache) }

    DisposableEffect(gameEngine) {
        onDispose {
            gameEngine.destroy()
        }
    }

    val renderer = remember { OpenGLRenderer() }

    LaunchedEffect(gameEngine) {
        renderer.setGameEngine(gameEngine)
    }

    var heroObjectHandle by remember { mutableStateOf<Long>(0L) }
    var heroPosition by remember { mutableStateOf(Triple(0f, 2f, 0f)) }
    var heroRotationY by remember { mutableStateOf(0f) }
    var targetHeroRotationY by remember { mutableStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }
    var currentHeroAnimation by remember { mutableStateOf<HeroAnimation?>(null) }
    var currentHeroAnimationPath by remember { mutableStateOf<String?>(null) }
    var heroAnimationRequestId by remember { mutableStateOf(0L) }
    var heroAnimationResetJob by remember { mutableStateOf<Job?>(null) }
    var pendingHeroAnimationPath by remember { mutableStateOf<String?>(null) }
    var heroModelRawPath by remember { mutableStateOf<String?>(null) }
    var heroBaseModelKey by remember { mutableStateOf<String?>(null) }
    var heroIsMoving by remember { mutableStateOf(false) }
    var heroMovementAnimation by remember { mutableStateOf(HeroAnimation.IDLE) }

    fun requestHeroAnimation(
        animation: HeroAnimation,
        explicitPath: String? = null,
        autoRevertToIdle: Boolean = false
    ) {
        val heroData = character.hero ?: return
        val handle = heroObjectHandle
        if (handle == 0L) return

        val normalizedExplicitPath = explicitPath?.takeIf { it.isNotBlank() }?.let { normalizeAssetPath(it) }
        val resolvedModelKey = normalizedExplicitPath
            ?: heroBaseModelKey
            ?: heroModelRawPath?.let { normalizeAssetPath(it) }
        if (resolvedModelKey == null) {
            Log.e("GameScreen", "Unable to resolve hero model path for animation $animation")
            if (isLoading) isLoading = false
            return
        }

        preparedModelCache[resolvedModelKey]?.clipFor(animation)?.let { clipName ->
            Log.d("GameScreen", "[MediaRiseLog] Setting animation clip '$clipName' for animation $animation (from cache)")
            gameEngine.setObjectAnimationClip(handle, clipName)
            currentHeroAnimation = animation
            currentHeroAnimationPath = resolvedModelKey
            pendingHeroAnimationPath = null
            if (isLoading) {
                isLoading = false
            }
            return
        } ?: run {
            Log.w("GameScreen", "[MediaRiseLog] No clip found for animation $animation in cache key $resolvedModelKey")
        }

        val candidatePath = explicitPath?.takeIf { it.isNotBlank() }
            ?: heroData.animations.getAnimationPath(animation)?.takeIf { it.isNotBlank() }
            ?: heroData.animations.getAnimationPath(HeroAnimation.IDLE)?.takeIf { it.isNotBlank() }
            ?: heroData.modelPath
        if (candidatePath.isNullOrBlank()) {
            Log.e("GameScreen", "No available path for animation $animation")
            if (isLoading) {
                isLoading = false
            }
            return
        }
        val resolvedPath = normalizeAssetPath(candidatePath)
        Log.d("GameScreen", "Resolved path for $animation -> $resolvedPath")

        val resolvedAnimation = if (explicitPath != null || animation == HeroAnimation.IDLE) {
            animation
        } else {
            HeroAnimation.IDLE
        }

        if (currentHeroAnimationPath == resolvedPath) {
            if (currentHeroAnimation != resolvedAnimation) {
                currentHeroAnimation = resolvedAnimation
            }
            if (isLoading) {
                isLoading = false
            }
            return
        }

        if (pendingHeroAnimationPath == resolvedPath) {
            if (isLoading) {
                isLoading = false
            }
            return
        }

        val requestId = heroAnimationRequestId + 1
        heroAnimationRequestId = requestId
        pendingHeroAnimationPath = resolvedPath

        loadModelAsync(coroutineScope, assetManager, resolvedPath, preparedModelCache) { modelData ->
            if (heroAnimationRequestId != requestId) {
                return@loadModelAsync
            }
            if (modelData != null && heroObjectHandle == handle) {
                uploadModelToEngine(gameEngine, handle, modelData)
                gameEngine.setObjectVisible(handle, true)
                preparedModelCache[resolvedPath]?.clipFor(resolvedAnimation)?.let { clipName ->
                    Log.d("GameScreen", "[MediaRiseLog] Setting animation clip '$clipName' for animation $resolvedAnimation")
                    gameEngine.setObjectAnimationClip(handle, clipName)
                    
                    // Проверяем, что анимация действительно установлена
                    Log.d("GameScreen", "[MediaRiseLog] Animation clip '$clipName' set for object handle $handle")
                } ?: run {
                    Log.w("GameScreen", "[MediaRiseLog] No clip found for animation $resolvedAnimation in path $resolvedPath")
                    Log.d("GameScreen", "[MediaRiseLog] Available clips in cache:")
                    preparedModelCache[resolvedPath]?.let { model ->
                        model.animations.forEach { clip ->
                            Log.d("GameScreen", "[MediaRiseLog]   - '${clip.name}' (${clip.start} - ${clip.end})")
                        }
                        Log.d("GameScreen", "[MediaRiseLog] Animation map: ${model.animationMap}")
                        Log.d("GameScreen", "[MediaRiseLog] Requested animation: $resolvedAnimation")
                    }
                }
                currentHeroAnimation = resolvedAnimation
                currentHeroAnimationPath = resolvedPath
            } else if (modelData == null) {
                Log.e("GameScreen", "Failed to load hero animation: $resolvedPath")
            }
            if (pendingHeroAnimationPath == resolvedPath) {
                pendingHeroAnimationPath = null
            }
            if (isLoading) {
                isLoading = false
            }
        }

        heroAnimationResetJob?.cancel()
        heroAnimationResetJob = null
        if (autoRevertToIdle &&
            resolvedAnimation == animation &&
            animation != HeroAnimation.IDLE &&
            animation != HeroAnimation.RUN &&
            animation != HeroAnimation.WALKING) {
            heroAnimationResetJob = coroutineScope.launch {
                delay(2000)
                if (currentHeroAnimation == animation) {
                    requestHeroAnimation(HeroAnimation.IDLE)
                }
                heroAnimationResetJob = null
            }
        }
    }

    LaunchedEffect(character) {
        isLoading = true
        framework.clear()

        heroAnimationResetJob?.cancel()
        heroAnimationResetJob = null
        currentHeroAnimation = null
        currentHeroAnimationPath = null
        heroAnimationRequestId += 1
        heroObjectHandle = 0L
        heroPosition = Triple(0f, 2f, 0f)
        heroRotationY = 0f
        targetHeroRotationY = 0f
        heroIsMoving = false
        heroMovementAnimation = HeroAnimation.IDLE
        heroModelRawPath = null
        heroBaseModelKey = null

        val baseWorldScale = 5f
        val worldScale = if (character.world?.id == "EndlessDesert") baseWorldScale * 2f else baseWorldScale

        fun createFlatWorldFallback() {
            val worldObjHandle = createPlaneObject(gameEngine, name = "FlatWorld")
            gameEngine.setObjectScale(worldObjHandle, worldScale)
            gameEngine.setObjectPosition(worldObjHandle, 0f, 0f, 0f)
            gameEngine.setObjectVisible(worldObjHandle, true)
            gameEngine.setObjectGridVisible(worldObjHandle, true)
            if (character.world?.id == "EndlessDesert") {
                gameEngine.setObjectRotation(worldObjHandle, 90f, 0f, 0f)
            }
            Log.w("GameScreen", "Using flat fallback world for ${character.world?.id}")
        }

        fun createGreenPlaneWorld() {
            val worldObjHandle = createPlaneObject(gameEngine, name = "World")
            gameEngine.setObjectScale(worldObjHandle, worldScale)
            gameEngine.setObjectPosition(worldObjHandle, 0f, 0f, 0f)
            gameEngine.setObjectVisible(worldObjHandle, true)
            gameEngine.setObjectGridVisible(worldObjHandle, false)
            Log.d("GameScreen", "Created green plane world for ${character.world?.id}")
        }

        if (character.world?.id == "human_village") {
            createGreenPlaneWorld()
        } else {
            val worldPath = character.world?.modelPath?.takeIf { it.isNotBlank() }
            if (worldPath != null) {
                Log.d("GameScreen", "Loading world model from: $worldPath")
                loadModelAsync(coroutineScope, assetManager, worldPath, preparedModelCache) { modelData: PreparedModel? ->
                    if (modelData != null) {
                        val worldObjHandle = gameEngine.createGameObject("World")
                        uploadModelToEngine(gameEngine, worldObjHandle, modelData)
                        gameEngine.setObjectScale(worldObjHandle, worldScale)
                        computeModelBounds(modelData)?.let { bounds ->
                            Log.d("GameScreen", "World bounds: x[${bounds.minX}, ${bounds.maxX}] y[${bounds.minY}, ${bounds.maxY}] z[${bounds.minZ}, ${bounds.maxZ}]")
                            gameEngine.setObjectPosition(
                                worldObjHandle,
                                -bounds.centerX,
                                -bounds.minY,
                                -bounds.centerZ
                            )
                        } ?: gameEngine.setObjectPosition(worldObjHandle, 0f, 0f, 0f)
                        gameEngine.setObjectVisible(worldObjHandle, true)
                        gameEngine.setObjectGridVisible(worldObjHandle, true)
                        if (character.world?.id == "EndlessDesert") {
                            gameEngine.setObjectRotation(worldObjHandle, 90f, 0f, 0f)
                        }
                        Log.d("GameScreen", "World loaded successfully: $worldPath (${modelData.vertexCount} verts, ${modelData.indexCount} indices)")
                    } else {
                        Log.e("GameScreen", "Failed to load world model: $worldPath - using fallback")
                        createFlatWorldFallback()
                    }
                }
            } else {
                Log.w("GameScreen", "No world model path specified for ${character.world?.id} - using fallback")
                createFlatWorldFallback()
            }
        }

        val hero = character.hero
        val heroPath = hero?.modelPath?.takeIf { it.isNotBlank() }
        if (hero != null && heroPath != null) {
            framework.loadHero(character) { handle ->
                heroObjectHandle = handle
                heroPosition = Triple(0f, 2f, 0f)
                heroRotationY = 0f
                targetHeroRotationY = 0f
                gameEngine.setObjectPosition(handle, 0f, 2f, 0f)
                gameEngine.setObjectRotation(handle, 0f, 0f, 0f)
                gameEngine.setObjectScale(handle, 0.2f)
                gameEngine.setObjectVisible(handle, true)
                gameEngine.setCameraTarget(0f, 3f, 0f)
                heroModelRawPath = heroPath

                val initialPath = hero.animations.getAnimationPath(HeroAnimation.IDLE)?.takeIf { it.isNotBlank() }
                    ?: heroPath
                if (!initialPath.isNullOrBlank()) {
                    heroBaseModelKey = normalizeAssetPath(initialPath)
                    requestHeroAnimation(HeroAnimation.IDLE, explicitPath = initialPath)
                } else {
                    Log.e("GameScreen", "Hero has no valid model/animation path")
                    isLoading = false
                }
            }
        } else {
            Log.w("GameScreen", "No hero or hero model path")
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            gameEngine.update(0.016f)

            if (heroObjectHandle != 0L) {
                val currentAngle = heroRotationY
                val targetAngle = targetHeroRotationY

                var angleDiff = targetAngle - currentAngle
                while (angleDiff > 180f) angleDiff -= 360f
                while (angleDiff < -180f) angleDiff += 360f

                val rotationSpeed = 360f
                val maxRotationDelta = rotationSpeed * 0.016f

                val newAngle = if (abs(angleDiff) < maxRotationDelta) {
                    targetAngle
                } else {
                    val sign = if (angleDiff > 0f) 1f else -1f
                    currentAngle + sign * maxRotationDelta
                }

                val normalizedAngle = ((newAngle % 360f) + 360f) % 360f
                heroRotationY = normalizedAngle
                gameEngine.setObjectRotation(heroObjectHandle, 0f, normalizedAngle, 0f)
            }

            delay(16)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Engine3DView(
            // Принудительно используем лёгкую модель, чтобы не ловить краши по лимиту костей Filament
            modelPath = "models/heroes/SunBreaker/monkit_simple.glb",
            modifier = Modifier.fillMaxSize()
        )

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = androidx.compose.ui.graphics.Color.White
            )
        }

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
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            onSkillSelected = { animation ->
                requestHeroAnimation(animation, autoRevertToIdle = true)
            }
        )

        JoystickControls(
            onMove = { x: Float, y: Float ->
                if (heroObjectHandle != 0L) {
                    val speed = 0.15f

                    val dx = x * speed
                    val dz = -y * speed

                    if (x != 0f || y != 0f) {
                        val joystickAngle = Math.toDegrees(atan2(x.toDouble(), -y.toDouble())).toFloat()
                        targetHeroRotationY = joystickAngle
                    }

                    val (currentX, currentY, currentZ) = heroPosition
                    val newX = currentX + dx
                    val newY = currentY
                    val newZ = currentZ + dz

                    heroPosition = Triple(newX, newY, newZ)
                    gameEngine.setObjectPosition(heroObjectHandle, newX, newY, newZ)

                    gameEngine.setCameraTarget(newX, newY + 3f, newZ)

                    val movementThreshold = 0.02f
                    val isMovingNow = abs(dx) > movementThreshold || abs(dz) > movementThreshold
                    if (isMovingNow) {
                        val movementAnimation = when {
                            character.hero?.animations?.run?.isNotBlank() == true -> HeroAnimation.RUN
                            character.hero?.animations?.walking?.isNotBlank() == true -> HeroAnimation.WALKING
                            else -> HeroAnimation.IDLE
                        }
                        if (!heroIsMoving || movementAnimation != heroMovementAnimation) {
                            heroIsMoving = true
                            heroMovementAnimation = movementAnimation
                            requestHeroAnimation(movementAnimation)
                        }
                    } else {
                        if (heroIsMoving || currentHeroAnimation != HeroAnimation.IDLE) {
                            heroIsMoving = false
                            heroMovementAnimation = HeroAnimation.IDLE
                            requestHeroAnimation(HeroAnimation.IDLE)
                        }
                    }
                } else {
                    if (heroIsMoving || currentHeroAnimation != HeroAnimation.IDLE) {
                        heroIsMoving = false
                        heroMovementAnimation = HeroAnimation.IDLE
                        requestHeroAnimation(HeroAnimation.IDLE)
                    }
                }
            },
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
        )
    }
}
