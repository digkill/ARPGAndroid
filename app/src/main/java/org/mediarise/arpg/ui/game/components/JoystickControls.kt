package org.mediarise.arpg.ui.game.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

/**
 * Компонент управления джойстиком для перемещения персонажа
 * 
 * Отображает виртуальный джойстик для управления движением героя.
 * Джойстик состоит из внешнего круга (фон) и внутреннего круга (ручка),
 * которую можно перетаскивать для управления направлением движения.
 * 
 * @param onMove Callback функция, вызываемая при изменении позиции джойстика
 *               Параметры: (x: Float, y: Float) - нормализованные координаты от -1.0 до 1.0
 *               x > 0 - движение вправо, x < 0 - движение влево
 *               y > 0 - движение вверх, y < 0 - движение вниз
 * @param modifier Модификатор Compose для настройки размера и позиции
 */
@Composable
fun JoystickControls(
    onMove: (Float, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    // Только один джойстик для управления движением
    Joystick(
        onMove = onMove,
        modifier = modifier.size(120.dp)
    )
}

/**
 * Внутренний компонент джойстика
 * 
 * Реализует визуальный джойстик с ограничением движения в круглой области.
 * Ручка джойстика может перемещаться только в пределах круга заданного радиуса.
 * 
 * @param onMove Callback функция для передачи нормализованных координат джойстика
 * @param modifier Модификатор Compose для настройки размера
 */
@Composable
fun Joystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    /**
     * Смещение ручки джойстика от центра (в пикселях)
     * 
     * offsetX - смещение по горизонтали (положительное = вправо)
     * offsetY - смещение по вертикали (положительное = вниз)
     */
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    
    /**
     * Максимальное расстояние от центра, на которое может переместиться ручка
     * 
     * Ограничивает движение ручки круглой областью.
     * Значение в пикселях (dp преобразуется в пиксели через .value).
     */
    val maxDistance = 40.dp.value
    
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        /**
         * Внешний круг (фон джойстика)
         * 
         * Отображает область, в которой может перемещаться ручка.
         * Полупрозрачный белый цвет для визуального отображения.
         */
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = CircleShape
                )
        )
        
        /**
         * Внутренний круг (ручка джойстика)
         * 
         * Перемещается в ответ на жесты перетаскивания.
         * Позиция ограничена круглой областью (maxDistance от центра).
         */
        Box(
            modifier = Modifier
                .offset(x = offsetX.dp, y = offsetY.dp)  // Позиция ручки относительно центра
                .size(40.dp)  // Размер ручки
                .background(
                    color = Color.White.copy(alpha = 0.5f),
                    shape = CircleShape
                )
                .pointerInput(Unit) {
                    /**
                     * Обработка жестов перетаскивания для управления ручкой джойстика
                     */
                    detectDragGestures(
                        /**
                         * Вызывается при окончании перетаскивания
                         * 
                         * Сбрасывает позицию ручки в центр и уведомляет о прекращении движения.
                         */
                        onDragEnd = {
                            offsetX = 0f
                            offsetY = 0f
                            onMove(0f, 0f)  // Уведомляем о прекращении движения
                        }
                    ) { change, dragAmount ->
                        // Вычисляем новую позицию с ограничением по прямоугольной области
                        val newX = (offsetX + dragAmount.x).coerceIn(-maxDistance, maxDistance)
                        val newY = (offsetY + dragAmount.y).coerceIn(-maxDistance, maxDistance)
                        
                        /**
                         * Ограничиваем движение круглой областью
                         * 
                         * Вычисляем расстояние от центра до новой позиции.
                         * Если расстояние превышает maxDistance, ограничиваем позицию
                         * границей круга, сохраняя направление движения.
                         */
                        val distance = sqrt(newX * newX + newY * newY)
                        if (distance <= maxDistance) {
                            // Позиция в пределах круга - используем как есть
                            offsetX = newX
                            offsetY = newY
                            // Нормализуем координаты (от -1.0 до 1.0) и передаем в callback
                            onMove(newX / maxDistance, newY / maxDistance)
                        } else {
                            // Позиция за пределами круга - ограничиваем границей круга
                            // Вычисляем угол направления и устанавливаем позицию на границе
                            val angle = kotlin.math.atan2(newY, newX)
                            offsetX = kotlin.math.cos(angle) * maxDistance
                            offsetY = kotlin.math.sin(angle) * maxDistance
                            // Нормализуем координаты (всегда будет 1.0 по модулю)
                            onMove(offsetX / maxDistance, offsetY / maxDistance)
                        }
                    }
                }
        )
    }
}

