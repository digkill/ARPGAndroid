package org.mediarise.arpg.ui.game.scene

import org.mediarise.arpg.framework.engine.GameEngine

/**
 * Creates a simple quad that can be used as a ground plane or fallback world.
 * The caller configures visibility, scale and grids after obtaining the handle.
 */
fun createPlaneObject(
    gameEngine: GameEngine,
    name: String,
    size: Float = 40f,
    uvScale: Float = 10f
): Long {
    val half = size / 2f
    val vertices = floatArrayOf(
        -half, 0f, -half, 0f, 0f,
        half, 0f, -half, uvScale, 0f,
        half, 0f, half, uvScale, uvScale,
        -half, 0f, half, 0f, uvScale
    )
    val indices = intArrayOf(0, 1, 2, 0, 2, 3)

    val worldObjHandle = gameEngine.createGameObject(name)
    gameEngine.setObjectModelData(
        worldObjHandle,
        vertices,
        4,
        5,
        null,
        null,
        null,
        null,
        indices,
        indices.size
    )
    return worldObjHandle
}
