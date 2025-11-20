package org.mediarise.arpg.ui.game.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import org.mediarise.arpg.framework.engine.GameEngine
import org.mediarise.arpg.framework.graphics.opengl.OpenGLRenderer
import org.mediarise.arpg.framework.graphics.opengl.OpenGLSurfaceView

/**
 * Компонент Compose для отображения 3D сцены через OpenGL ES
 * 
 * Интегрирует OpenGLSurfaceView в Compose UI и добавляет поддержку жестов
 * для управления камерой (вращение, зум, наклон).
 * 
 * Основные возможности:
 * - Отображение 3D сцены через OpenGL ES 3.0
 * - Управление камерой жестами (одним или двумя пальцами)
 * - Автоматическая очистка ресурсов при уничтожении компонента
 * 
 * @param renderer Рендерер для отрисовки 3D сцены
 * @param gameEngine Игровой движок для управления камерой и сценой
 * @param modifier Модификатор Compose для настройки размера и позиции
 */
@Composable
fun Game3DView(
    renderer: OpenGLRenderer,
    gameEngine: GameEngine,
    modifier: Modifier = Modifier
) {
    /**
     * Эффект для очистки ресурсов при уничтожении компонента
     * 
     * Вызывает cleanup() рендерера при удалении компонента из композиции
     * для освобождения OpenGL ресурсов (шейдеры, буферы, текстуры).
     */
    DisposableEffect(renderer) {
        onDispose {
            renderer.cleanup()
        }
    }
    
    /**
     * AndroidView для интеграции традиционного Android View (GLSurfaceView) в Compose
     * 
     * Создает OpenGLSurfaceView и привязывает к нему рендерер.
     * Добавляет обработку жестов для управления камерой.
     */
    AndroidView(
        factory = { ctx ->
            // Создаем OpenGLSurfaceView и привязываем рендерер
            OpenGLSurfaceView(ctx).apply {
                bindRenderer(renderer)
            }
        },
        modifier = modifier
            .pointerInput(Unit) {
                /**
                 * Обработка жестов двумя пальцами (pinch-to-zoom, pan)
                 * 
                 * Позволяет:
                 * - Вращать камеру по горизонтали (pan.x)
                 * - Наклонять камеру по вертикали (pan.y)
                 * - Приближать/отдалять камеру (zoom)
                 */
                detectTransformGestures { _, pan, zoom, _ ->
                    // Вращение камеры по горизонтали (влево/вправо)
                    if (pan.x != 0f) gameEngine.rotateCamera(-pan.x * 0.3f)
                    // Наклон камеры по вертикали (вверх/вниз)
                    if (pan.y != 0f) gameEngine.adjustCameraPitch(pan.y * 0.1f)
                    // Зум камеры (приближение/отдаление)
                    if (zoom != 1.0f) gameEngine.zoomCamera((zoom - 1.0f) * 0.5f)
                }
            }
            .pointerInput(Unit) {
                /**
                 * Обработка жеста одним пальцем (drag)
                 * 
                 * Позволяет вращать камеру одним пальцем:
                 * - Горизонтальное движение - вращение вокруг цели
                 * - Вертикальное движение - наклон камеры
                 */
                detectDragGestures { change, dragAmount ->
                    change.consume()  // Потребляем событие, чтобы предотвратить конфликты
                    // Вращение камеры по горизонтали
                    gameEngine.rotateCamera(-dragAmount.x * 0.3f)
                    // Наклон камеры по вертикали
                    gameEngine.adjustCameraPitch(dragAmount.y * 0.1f)
                }
            }
    )
}
