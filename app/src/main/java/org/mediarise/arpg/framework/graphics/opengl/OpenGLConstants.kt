package org.mediarise.arpg.framework.graphics.opengl

import android.opengl.GLES30

/**
 * Набор констант и утилит для OpenGL ES 3.
 */
object OpenGLConstants {
    const val INDEX_TYPE_UNSIGNED_SHORT = GLES30.GL_UNSIGNED_SHORT
    const val INDEX_TYPE_UNSIGNED_INT = GLES30.GL_UNSIGNED_INT

    const val PRIMITIVE_MODE_TRIANGLES = GLES30.GL_TRIANGLES
    const val PRIMITIVE_MODE_LINES = GLES30.GL_LINES

    fun gltfComponentTypeToGlIndex(componentType: Int): Int = when (componentType) {
        5123 -> INDEX_TYPE_UNSIGNED_SHORT
        5125 -> INDEX_TYPE_UNSIGNED_INT
        else -> INDEX_TYPE_UNSIGNED_SHORT
    }
}
