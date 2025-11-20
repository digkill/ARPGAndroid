package org.mediarise.arpg.framework.graphics.opengl

import android.opengl.GLSurfaceView
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import org.mediarise.arpg.framework.engine.GameEngine

/**
 * OpenGL рендерер для отрисовки 3D сцены
 * 
 * Реализует интерфейс GLSurfaceView.Renderer для интеграции с Android OpenGL.
 * Все методы вызывают соответствующие нативные функции через JNI для
 * максимальной производительности рендеринга.
 * 
 * Основные функции:
 * - Инициализация OpenGL контекста и шейдеров
 * - Отрисовка сцены каждый кадр
 * - Обработка изменения размера экрана
 * - Освобождение ресурсов при уничтожении
 * 
 * Все операции рендеринга выполняются в нативном C++ коде.
 */
class OpenGLRenderer : GLSurfaceView.Renderer {
    
    /**
     * Привязывает игровой движок к рендереру
     * 
     * Связывает движок с рендерером, чтобы рендерер мог получать данные
     * для отрисовки (объекты, матрицы камеры и т.д.).
     * 
     * @param gameEngine Экземпляр GameEngine для получения данных сцены
     */
    fun setGameEngine(gameEngine: GameEngine) {
        nativeSetGameEngine(gameEngine.getNativeHandle())
    }

    /**
     * Вызывается при создании OpenGL поверхности
     * 
     * Инициализирует OpenGL контекст, компилирует шейдеры, создает буферы
     * и настраивает начальные параметры рендеринга.
     * Вызывается автоматически системой Android при создании GLSurfaceView.
     * 
     * @param gl Устаревший интерфейс OpenGL ES 1.x (не используется, так как используется OpenGL ES 3.0)
     * @param config Конфигурация EGL (не используется)
     */
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        nativeOnSurfaceCreated()
    }

    /**
     * Вызывается при изменении размера OpenGL поверхности
     * 
     * Происходит при повороте устройства, изменении размера окна и т.д.
     * Пересчитывает viewport и матрицу проекции для нового размера экрана.
     * 
     * @param gl Устаревший интерфейс OpenGL ES 1.x (не используется)
     * @param width Новая ширина поверхности в пикселях
     * @param height Новая высота поверхности в пикселях
     */
    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        nativeOnSurfaceChanged(width, height)
    }

    /**
     * Вызывается каждый кадр для отрисовки сцены
     * 
     * Это основной цикл рендеринга - вызывается непрерывно пока активна
     * OpenGL поверхность. Отрисовывает все объекты в сцене через OpenGL.
     * 
     * @param gl Устаревший интерфейс OpenGL ES 1.x (не используется)
     */
    override fun onDrawFrame(gl: GL10?) {
        nativeOnDrawFrame()
    }

    /**
     * Освобождает все ресурсы OpenGL
     * 
     * Вызывается при уничтожении OpenGL поверхности или закрытии приложения.
     * Освобождает шейдеры, буферы, текстуры и другие ресурсы OpenGL.
     * Должен вызываться для предотвращения утечек памяти.
     */
    fun cleanup() {
        nativeCleanup()
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Нативные методы (JNI)
    // ─────────────────────────────────────────────────────────────────────────────
    
    /**
     * Нативная функция инициализации OpenGL поверхности
     * Вызывается из onSurfaceCreated()
     */
    private external fun nativeOnSurfaceCreated()
    
    /**
     * Нативная функция обработки изменения размера поверхности
     * Вызывается из onSurfaceChanged()
     * 
     * @param width Ширина поверхности в пикселях
     * @param height Высота поверхности в пикселях
     */
    private external fun nativeOnSurfaceChanged(width: Int, height: Int)
    
    /**
     * Нативная функция отрисовки одного кадра
     * Вызывается из onDrawFrame()
     */
    private external fun nativeOnDrawFrame()
    
    /**
     * Нативная функция освобождения ресурсов
     * Вызывается из cleanup()
     */
    private external fun nativeCleanup()
    
    /**
     * Нативная функция привязки игрового движка
     * Вызывается из setGameEngine()
     * 
     * @param handle Указатель на нативный GameEngine, преобразованный в Long
     */
    private external fun nativeSetGameEngine(handle: Long)

    companion object {
        /**
         * Инициализация нативной библиотеки
         * 
         * Загружает нативную библиотеку "game_engine" при первом обращении к классу.
         * Библиотека должна быть скомпилирована и включена в APK.
         */
        init {
            System.loadLibrary("game_engine")
        }
    }
}
