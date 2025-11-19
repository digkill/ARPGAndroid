package org.mediarise.arpg.ui.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.mediarise.arpg.ui.splash.components.VideoPlayer

@Composable
fun SplashScreen(
    onNavigateToMenu: () -> Unit,
    onNavigateToShaderLoading: () -> Unit
) {
    var showVideo by remember { mutableStateOf(true) }
    var videoEnded by remember { mutableStateOf(false) }
    
    LaunchedEffect(videoEnded) {
        if (videoEnded) {
            delay(500) // Small delay after video ends
            onNavigateToShaderLoading()
        }
    }

    Box(
        modifier = Modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1A2E),
                        Color(0xFF16213E)
                    )
                )
            )
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (showVideo) {
            // Video player
            VideoPlayer(
                videoPath = "video/Splash_logo_video.mp4",
                modifier = Modifier.fillMaxSize(),
                onVideoEnd = {
                    videoEnded = true
                    showVideo = false
                }
            )
        } else {
            // Fallback text if video fails to load
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "MOBA RPG",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "3D Adventure Awaits",
                    fontSize = 18.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

