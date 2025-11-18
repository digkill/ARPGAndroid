package org.mediarise.arpg.framework.core

/**
 * Сцена игры. Хранит все объекты, которые нужно обновлять и отрисовывать.
 */
class GameScene {
    private val gameObjects = mutableListOf<GameObject>()
    
    // Камера (пока упрощенно, можно вынести в отдельный класс)
    val cameraTransform = Transform()

    fun add(obj: GameObject) {
        gameObjects.add(obj)
    }

    fun remove(obj: GameObject) {
        gameObjects.remove(obj)
    }

    fun clear() {
        gameObjects.clear()
    }

    fun getObjects(): List<GameObject> {
        return gameObjects
    }

    fun update(deltaTime: Float) {
        // Обновляем все объекты
        gameObjects.forEach { it.update(deltaTime) }
    }
}

