package org.mediarise.arpg.ui.game.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

@Composable
fun JoystickControls(
    onMove: (Float, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    // Only one joystick for movement
    Joystick(
        onMove = onMove,
        modifier = modifier.size(120.dp)
    )
}

@Composable
fun Joystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    
    val maxDistance = 40.dp.value
    
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Outer circle (background)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = CircleShape
                )
        )
        
        // Inner circle (handle)
        Box(
            modifier = Modifier
                .offset(x = offsetX.dp, y = offsetY.dp)
                .size(40.dp)
                .background(
                    color = Color.White.copy(alpha = 0.5f),
                    shape = CircleShape
                )
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            offsetX = 0f
                            offsetY = 0f
                            onMove(0f, 0f)
                        }
                    ) { change, dragAmount ->
                        val newX = (offsetX + dragAmount.x).coerceIn(-maxDistance, maxDistance)
                        val newY = (offsetY + dragAmount.y).coerceIn(-maxDistance, maxDistance)
                        
                        // Limit to circular area
                        val distance = sqrt(newX * newX + newY * newY)
                        if (distance <= maxDistance) {
                            offsetX = newX
                            offsetY = newY
                            onMove(newX / maxDistance, newY / maxDistance)
                        } else {
                            val angle = kotlin.math.atan2(newY, newX)
                            offsetX = kotlin.math.cos(angle) * maxDistance
                            offsetY = kotlin.math.sin(angle) * maxDistance
                            onMove(offsetX / maxDistance, offsetY / maxDistance)
                        }
                    }
                }
        )
    }
}

