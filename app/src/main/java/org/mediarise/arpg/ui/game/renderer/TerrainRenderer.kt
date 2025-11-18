package org.mediarise.arpg.ui.game.renderer

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Renders terrain/ground plane
 */
class TerrainRenderer {
    
    private var groundPlane: FloatBuffer? = null
    private var groundProgram: Int = 0
    
    init {
        createGroundPlane()
    }
    
    /**
     * Create a ground plane (flat terrain)
     */
    private fun createGroundPlane() {
        // Create a large flat plane for the ground
        val size = 20.0f
        val vertices = floatArrayOf(
            // Position (x, y, z), Color (r, g, b, a)
            -size, 0.0f, -size,  0.3f, 0.5f, 0.2f, 1.0f,  // Bottom-left
             size, 0.0f, -size,  0.3f, 0.5f, 0.2f, 1.0f,  // Bottom-right
             size, 0.0f,  size,  0.2f, 0.4f, 0.15f, 1.0f,  // Top-right
            -size, 0.0f,  size,  0.2f, 0.4f, 0.15f, 1.0f   // Top-left
        )
        
        groundPlane = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(vertices)
                position(0)
            }
    }
    
    /**
     * Create a simple shader program
     */
    private fun createShaderProgram(): Int {
        val vertexShaderCode = """
            #version 300 es
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec4 aColor;
            out vec4 vColor;
            uniform mat4 uMVPMatrix;
            void main() {
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
                vColor = aColor;
            }
        """.trimIndent()
        
        val fragmentShaderCode = """
            #version 300 es
            precision mediump float;
            in vec4 vColor;
            out vec4 fragColor;
            void main() {
                fragColor = vColor;
            }
        """.trimIndent()
        
        val vertexShader = loadShader(GLES30.GL_VERTEX_SHADER, vertexShaderCode)
        val fragmentShader = loadShader(GLES30.GL_FRAGMENT_SHADER, fragmentShaderCode)
        
        if (vertexShader == 0 || fragmentShader == 0) return 0
        
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vertexShader)
        GLES30.glAttachShader(program, fragmentShader)
        GLES30.glLinkProgram(program)
        
        return program
    }
    
    private fun loadShader(type: Int, shaderCode: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, shaderCode)
        GLES30.glCompileShader(shader)
        
        // Check compilation status
        val compileStatus = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] == 0) {
            GLES30.glDeleteShader(shader)
            return 0
        }
        
        return shader
    }
    
    /**
     * Render the ground plane
     */
    fun render(mvpMatrix: FloatArray) {
        if (groundPlane == null) return
        
        if (groundProgram == 0) {
            groundProgram = createShaderProgram()
            if (groundProgram == 0) return
        }
        
        GLES30.glUseProgram(groundProgram)
        
        val mvpMatrixHandle = GLES30.glGetUniformLocation(groundProgram, "uMVPMatrix")
        GLES30.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)
        
        groundPlane?.let { plane ->
            plane.position(0)
            
            // Position attribute
            val positionHandle = GLES30.glGetAttribLocation(groundProgram, "aPosition")
            GLES30.glEnableVertexAttribArray(positionHandle)
            GLES30.glVertexAttribPointer(
                positionHandle, 3,
                GLES30.GL_FLOAT, false,
                7 * 4, plane
            )
            
            // Color attribute
            val colorHandle = GLES30.glGetAttribLocation(groundProgram, "aColor")
            GLES30.glEnableVertexAttribArray(colorHandle)
            plane.position(3)
            GLES30.glVertexAttribPointer(
                colorHandle, 4,
                GLES30.GL_FLOAT, false,
                7 * 4, plane
            )
            
            // Draw the ground plane
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_FAN, 0, 4)
            
            GLES30.glDisableVertexAttribArray(positionHandle)
            GLES30.glDisableVertexAttribArray(colorHandle)
        }
    }
    
    fun cleanup() {
        if (groundProgram != 0) {
            GLES30.glDeleteProgram(groundProgram)
            groundProgram = 0
        }
        groundPlane = null
    }
}

