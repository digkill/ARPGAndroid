package org.mediarise.arpg.ui.game.renderer

import android.content.Context
import android.opengl.GLES30
import org.mediarise.arpg.data.Hero
import org.mediarise.arpg.ui.game.model.ModelLoader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Renderer for 3D models
 * Handles loading and rendering hero models
 */
class ModelRenderer(private val context: Context) {
    
    private val modelLoader = ModelLoader()
    private var loadedModel: ModelLoader.ModelData? = null
    private var currentHero: Hero? = null
    private var modelProgram: Int = 0
    
    /**
     * Load hero model from assets
     */
    fun loadHeroModel(hero: Hero?) {
        if (hero == null) {
            loadedModel = null
            currentHero = null
            return
        }
        
        if (currentHero?.id == hero.id) {
            // Model already loaded
            return
        }
        
        currentHero = hero
        loadedModel = modelLoader.loadModel(context, hero.modelPath)
            ?: modelLoader.createCube() // Fallback to cube if model fails to load
    }
    
    /**
     * Create a simple shader program for models
     */
    private fun createShaderProgram(): Int {
        val vertexShaderCode = """
            #version 300 es
            layout(location = 0) in vec3 aPosition;
            out vec4 vColor;
            uniform mat4 uMVPMatrix;
            void main() {
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
                vColor = vec4(0.8, 0.6, 0.4, 1.0);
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
     * Render the loaded model positioned on the ground
     */
    fun render(mvpMatrix: FloatArray) {
        val model = loadedModel ?: return
        
        if (modelProgram == 0) {
            modelProgram = createShaderProgram()
            if (modelProgram == 0) return
        }
        
        GLES30.glUseProgram(modelProgram)
        
        val mvpMatrixHandle = GLES30.glGetUniformLocation(modelProgram, "uMVPMatrix")
        GLES30.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)
        
        // Bind vertex buffer
        val vertices = model.vertices
        vertices.position(0)
        
        val positionHandle = GLES30.glGetAttribLocation(modelProgram, "aPosition")
        GLES30.glEnableVertexAttribArray(positionHandle)
        GLES30.glVertexAttribPointer(
            positionHandle, 3,
            GLES30.GL_FLOAT, false,
            0, vertices
        )
        
        // Draw with indices if available
        if (model.indices != null) {
            val indices = model.indices
            indices.position(0)
            GLES30.glDrawElements(
                GLES30.GL_TRIANGLES,
                model.vertexCount,
                GLES30.GL_UNSIGNED_SHORT,
                indices
            )
        } else {
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, model.vertexCount)
        }
        
        GLES30.glDisableVertexAttribArray(positionHandle)
    }
    
    /**
     * Clean up resources
     */
    fun cleanup() {
        if (modelProgram != 0) {
            GLES30.glDeleteProgram(modelProgram)
            modelProgram = 0
        }
        loadedModel = null
        currentHero = null
    }
}

