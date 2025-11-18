package org.mediarise.arpg.framework.core

import org.mediarise.arpg.framework.assets.AssetManager

/**
 * Базовый класс для всех объектов в игре (Герои, Монстры, Деревья, Здания).
 */
open class GameObject(
    val name: String?
) {
    // Трансформация (где объект находится)
    val transform = Transform()
    
    // Модель (как объект выглядит) - может быть null, если это невидимый объект
    var modelData: AssetManager.ModelData? = null
    
    // Виден ли объект
    var isVisible: Boolean = true

    /**
     * Метод, вызываемый каждый кадр для обновления логики (движение, анимация)
     * @param deltaTime время в секундах с прошлого кадра
     */
    open fun update(deltaTime: Float) {
        // Переопределить в наследниках
    }
}

