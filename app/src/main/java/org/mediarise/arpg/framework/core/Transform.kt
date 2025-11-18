package org.mediarise.arpg.framework.core

import android.opengl.Matrix

/**
 * Представляет положение, вращение и масштаб объекта в 3D пространстве.
 * Отвечает за создание матрицы модели (Model Matrix).
 */
class Transform {
    // Позиция
    var posX: Float = 0f
    var posY: Float = 0f
    var posZ: Float = 0f

    // Вращение (в градусах)
    var rotX: Float = 0f
    var rotY: Float = 0f
    var rotZ: Float = 0f

    // Масштаб
    var scaleX: Float = 1f
    var scaleY: Float = 1f
    var scaleZ: Float = 1f

    // Матрица трансформации (кэшируем или создаем новую)
    private val modelMatrix = FloatArray(16)

    fun setPosition(x: Float, y: Float, z: Float) {
        posX = x
        posY = y
        posZ = z
    }

    fun setRotation(x: Float, y: Float, z: Float) {
        rotX = x
        rotY = y
        rotZ = z
    }

    fun setScale(scale: Float) {
        scaleX = scale
        scaleY = scale
        scaleZ = scale
    }

    /**
     * Вычисляет и возвращает матрицу модели на основе текущих параметров
     */
    fun getMatrix(): FloatArray {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, posX, posY, posZ)
        Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, scaleX, scaleY, scaleZ)
        return modelMatrix
    }
}

