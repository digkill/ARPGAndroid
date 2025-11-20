package org.mediarise.arpg.framework.graphics.opengl

import android.content.Context
import android.opengl.GLSurfaceView
import android.util.AttributeSet

/**
 * Кастомный GLSurfaceView для отрисовки 3D сцены
 * 
 * Наследуется от стандартного GLSurfaceView Android и добавляет
 * управление жизненным циклом рендерера. Обеспечивает правильное
 * создание и уничтожение OpenGL ресурсов.
 * 
 * Основные возможности:
 * - Настройка OpenGL ES 3.0 контекста
 * - Привязка и освобождение рендерера
 * - Автоматическая очистка ресурсов при отключении от окна
 */
class OpenGLSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {

    /**
     * Рендерер, привязанный к этой поверхности
     * 
     * Хранится для возможности вызова cleanup() при уничтожении поверхности.
     */
    private var renderer: OpenGLRenderer? = null

    /**
     * Инициализация OpenGL контекста
     * 
     * Устанавливает версию OpenGL ES на 3.0 для использования современных
     * возможностей (шейдеры, VBO, FBO и т.д.).
     */
    init {
        setEGLContextClientVersion(3)
    }

    /**
     * Привязывает рендерер к поверхности
     * 
     * Устанавливает рендерер для отрисовки и включает непрерывный режим
     * рендеринга (каждый кадр будет отрисовываться автоматически).
     * 
     * @param renderer Рендерер для отрисовки сцены
     */
    fun bindRenderer(renderer: OpenGLRenderer) {
        this.renderer = renderer
        super.setRenderer(renderer)
        
        // Включаем непрерывный режим рендеринга
        // Поверхность будет автоматически перерисовываться каждый кадр
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    /**
     * Освобождает рендерер и все его ресурсы
     * 
     * Вызывает cleanup() рендерера для освобождения OpenGL ресурсов
     * (шейдеры, буферы, текстуры) и отвязывает рендерер от поверхности.
     * Должен вызываться перед уничтожением поверхности для предотвращения утечек памяти.
     */
    fun releaseRenderer() {
        // Вызываем cleanup() для освобождения OpenGL ресурсов
        renderer?.cleanup()
        // Отвязываем рендерер от поверхности
        renderer = null
    }

    /**
     * Вызывается при отключении view от окна
     * 
     * Автоматически вызывается системой Android при уничтожении Activity
     * или удалении view из иерархии. Освобождает все ресурсы рендерера.
     */
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        // Освобождаем рендерер при отключении от окна
        releaseRenderer()
    }
}
