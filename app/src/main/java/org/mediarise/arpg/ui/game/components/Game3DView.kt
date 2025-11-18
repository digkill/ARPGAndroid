package org.mediarise.arpg.ui.game.components

import android.content.Context
import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.mediarise.arpg.data.Hero
import org.mediarise.arpg.ui.game.renderer.GameRenderer

@Composable
fun Game3DView(
    hero: Hero? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val renderer = remember { GameRenderer(context) }
    
    AndroidView(
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(3)
                setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            }
        },
        modifier = modifier,
        update = { view ->
            // Update hero model when hero changes
            renderer.loadHeroModel(hero)
        }
    )
    
    DisposableEffect(Unit) {
        onDispose {
            renderer.cleanup()
        }
    }
}

