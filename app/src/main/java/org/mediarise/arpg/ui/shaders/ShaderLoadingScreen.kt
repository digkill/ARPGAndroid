package org.mediarise.arpg.ui.shaders

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mediarise.arpg.framework.shaders.ShaderCompiler

@Composable
fun ShaderLoadingScreen(
    context: android.content.Context,
    onShadersReady: () -> Unit
) {
    var progress by remember { mutableStateOf(0f) }
    var statusText by remember { mutableStateOf("Инициализация...") }
    var isComplete by remember { mutableStateOf(false) }
    
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            try {
                val compiler = ShaderCompiler(context)
                val success = compiler.compileShaders { prog, text ->
                    // Обновляем UI в главном потоке через launch
                    scope.launch(Dispatchers.Main) {
                        progress = prog
                        statusText = text
                    }
                }
                
                withContext(Dispatchers.Main) {
                    if (success) {
                        isComplete = true
                        statusText = "Шейдеры готовы!"
                        kotlinx.coroutines.delay(500)
                        onShadersReady()
                    } else {
                        statusText = "Ошибка компиляции шейдеров"
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    statusText = "Ошибка: ${e.message}"
                }
            }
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "Компиляция шейдеров",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Прогресс-бар
            LinearProgressIndicator(
                progress = progress / 100f,
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(8.dp),
                color = Color(0xFF4CAF50),
                trackColor = Color(0xFF2E2E2E)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Процент и статус
            Text(
                text = "${progress.toInt()}%",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4CAF50),
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = statusText,
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

