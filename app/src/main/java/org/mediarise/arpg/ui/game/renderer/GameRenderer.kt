package org.mediarise.arpg.ui.game.renderer

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class GameRenderer(private val context: Context) : GLSurfaceView.Renderer {
    
    private var modelRenderer: ModelRenderer? = null
    private var terrainRenderer: TerrainRenderer? = null
    
    // Matrices for 3D transformation
    private val mProjectionMatrix = FloatArray(16)
    private val mViewMatrix = FloatArray(16)
    private val mMVPMatrix = FloatArray(16)
    private val mModelMatrix = FloatArray(16)
    
    // Camera position
    private var cameraX = 0f
    private var cameraY = 5f
    private var cameraZ = 8f
    
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.5f, 0.7f, 0.9f, 1.0f) // Sky blue background
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        
        modelRenderer = ModelRenderer(context)
        terrainRenderer = TerrainRenderer()
        
        // Initialize matrices
        Matrix.setIdentityM(mProjectionMatrix, 0)
        Matrix.setIdentityM(mViewMatrix, 0)
        Matrix.setIdentityM(mMVPMatrix, 0)
        Matrix.setIdentityM(mModelMatrix, 0)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        
        val ratio = width.toFloat() / height.toFloat()
        
        // Set up perspective projection
        Matrix.frustumM(mProjectionMatrix, 0, -ratio, ratio, -1f, 1f, 3f, 100f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        
        // Set up camera view matrix
        Matrix.setLookAtM(
            mViewMatrix, 0,
            cameraX, cameraY, cameraZ,  // Eye position
            0f, 0f, 0f,                  // Look at center
            0f, 1f, 0f                   // Up vector
        )
        
        // Calculate MVP matrix for terrain (ground)
        val terrainMVPMatrix = FloatArray(16)
        Matrix.setIdentityM(mModelMatrix, 0)
        Matrix.multiplyMM(terrainMVPMatrix, 0, mViewMatrix, 0, mModelMatrix, 0)
        Matrix.multiplyMM(terrainMVPMatrix, 0, mProjectionMatrix, 0, terrainMVPMatrix, 0)
        
        // Render ground/terrain first
        terrainRenderer?.render(terrainMVPMatrix)
        
        // Calculate MVP matrix for hero model (positioned on ground)
        val heroMVPMatrix = FloatArray(16)
        Matrix.setIdentityM(mModelMatrix, 0)
        // Position hero at origin (on the ground)
        // Scale down if needed
        Matrix.scaleM(mModelMatrix, 0, 0.5f, 0.5f, 0.5f)
        Matrix.multiplyMM(heroMVPMatrix, 0, mViewMatrix, 0, mModelMatrix, 0)
        Matrix.multiplyMM(heroMVPMatrix, 0, mProjectionMatrix, 0, heroMVPMatrix, 0)
        
        // Render hero model on the ground
        modelRenderer?.render(heroMVPMatrix)
    }
    
    /**
     * Load hero model for rendering
     */
    fun loadHeroModel(hero: org.mediarise.arpg.data.Hero?) {
        modelRenderer?.loadHeroModel(hero)
    }
    
    fun cleanup() {
        modelRenderer?.cleanup()
        terrainRenderer?.cleanup()
        modelRenderer = null
        terrainRenderer = null
    }
}

