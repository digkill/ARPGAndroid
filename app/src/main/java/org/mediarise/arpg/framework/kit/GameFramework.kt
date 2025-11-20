package org.mediarise.arpg.framework.kit

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.mediarise.arpg.data.Character
import org.mediarise.arpg.data.HeroAnimation
import org.mediarise.arpg.framework.assets.AssetManager
import org.mediarise.arpg.framework.engine.GameEngine
import org.mediarise.arpg.ui.game.scene.PreparedModel
import org.mediarise.arpg.ui.game.scene.loadModelAsync
import org.mediarise.arpg.ui.game.scene.normalizeAssetPath
import org.mediarise.arpg.ui.game.scene.uploadModelToEngine

/**
 * Начало выделения универсального слоя для работы с GameEngine.
 * Внешний код может загрузить мир/героя и управлять анимациями через этот фасад.
 */
class GameFramework(
    private val engine: GameEngine,
    private val assetManager: AssetManager,
    private val ioScope: CoroutineScope,
    private val cache: MutableMap<String, PreparedModel> = mutableMapOf()
) {
    var heroHandle: Long = 0L
        private set
    var worldHandle: Long = 0L
        private set
    private var animationRequestId = 0L
    private var resetJob: Job? = null

    fun clear() {
        resetJob?.cancel()
        animationRequestId++
        heroHandle = 0L
        worldHandle = 0L
        engine.clearScene()
    }

    fun loadWorld(character: Character, onFinished: () -> Unit = {}) {
        val worldPath = character.world?.modelPath?.takeIf { it.isNotBlank() } ?: return onFinished()
        loadModelAsync(ioScope, assetManager, worldPath, cache) { model ->
            if (model != null) {
                worldHandle = engine.createGameObject("World")
                uploadModelToEngine(engine, worldHandle, model)
                onFinished()
            } else {
                onFinished()
            }
        }
    }

    fun loadHero(character: Character, onFinished: (Long) -> Unit = {}) {
        val hero = character.hero ?: return
        val heroPath = hero.modelPath.takeIf { it.isNotBlank() } ?: return
        heroHandle = engine.createGameObject(hero.name)
        loadModelAsync(ioScope, assetManager, heroPath, cache) { model ->
            if (model != null) {
                uploadModelToEngine(engine, heroHandle, model)
                engine.setObjectVisible(heroHandle, true)
                onFinished(heroHandle)
            } else {
                onFinished(heroHandle)
            }
        }
    }

    fun requestAnimation(
        character: Character,
        animation: HeroAnimation,
        explicitPath: String? = null,
        autoRevertToIdle: Boolean = false
    ) {
        val hero = character.hero ?: return
        val handle = heroHandle
        if (handle == 0L) return

        val candidate = explicitPath?.takeIf { it.isNotBlank() }
            ?: hero.animations.getAnimationPath(animation)?.takeIf { it.isNotBlank() }
            ?: hero.animations.getAnimationPath(HeroAnimation.IDLE)?.takeIf { it.isNotBlank() }
            ?: hero.modelPath
        val resolvedPath = candidate?.let { normalizeAssetPath(it) } ?: return

        val requestId = ++animationRequestId

        loadModelAsync(ioScope, assetManager, resolvedPath, cache) { model ->
            if (animationRequestId != requestId) return@loadModelAsync
            if (model != null && heroHandle == handle) {
                uploadModelToEngine(engine, handle, model)
                cache[resolvedPath]?.clipFor(animation)?.let { clip ->
                    engine.setObjectAnimationClip(handle, clip)
                }
                engine.setObjectVisible(handle, true)
            }
        }

        resetJob?.cancel()
        if (autoRevertToIdle && animation != HeroAnimation.IDLE) {
            resetJob = ioScope.launch {
                kotlinx.coroutines.delay(2000)
                if (animationRequestId == requestId) {
                    requestAnimation(character, HeroAnimation.IDLE)
                }
            }
        }
    }
}
