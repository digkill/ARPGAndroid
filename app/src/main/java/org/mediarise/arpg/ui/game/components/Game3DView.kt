package org.mediarise.arpg.ui.game.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.mediarise.arpg.framework.graphics.vulkan.VulkanRenderer
import org.mediarise.arpg.framework.graphics.vulkan.VulkanSurfaceView

/**
 * Компонент Compose, который отображает 3D сцену.
 * Теперь использует VulkanRenderer вместо OpenGL ES.
 */
@Composable
fun Game3DView(
    renderer: VulkanRenderer,
    modifier: Modifier = Modifier
) {
    DisposableEffect(renderer) {
        onDispose {
            renderer.cleanup()
        }
    }
    
    AndroidView(
        factory = { ctx ->
            VulkanSurfaceView(ctx).apply {
                setRenderer(renderer)
            }
        },
        modifier = modifier
            .pointerInput(Unit) {
                // Жесты для зума и вращения (двумя пальцами)
                detectTransformGestures { _, pan, zoom, _ ->
                    if (pan.x != 0f) renderer.rotateCamera(-pan.x * 0.3f)
                    if (pan.y != 0f) renderer.adjustCameraPitch(pan.y * 0.1f)
                    if (zoom != 1.0f) renderer.zoomCamera((zoom - 1.0f) * 0.5f)
                }
            }
            .pointerInput(Unit) {
                // Жест для вращения одним пальцем
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    renderer.rotateCamera(-dragAmount.x * 0.3f)
                    renderer.adjustCameraPitch(dragAmount.y * 0.1f)
                }
            }
    )
}
