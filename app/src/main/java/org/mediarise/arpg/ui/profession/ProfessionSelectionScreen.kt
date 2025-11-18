package org.mediarise.arpg.ui.profession

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mediarise.arpg.data.Profession

@Composable
fun ProfessionSelectionScreen(
    onProfessionSelected: (Profession) -> Unit,
    onBack: () -> Unit
) {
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
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Выбор профессии",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ProfessionCard(
                    profession = Profession.WARRIOR,
                    name = "Воин",
                    description = "Высокая сила",
                    onClick = { onProfessionSelected(Profession.WARRIOR) },
                    modifier = Modifier.weight(1f)
                )
                ProfessionCard(
                    profession = Profession.MAGE,
                    name = "Маг",
                    description = "Высокий интеллект",
                    onClick = { onProfessionSelected(Profession.MAGE) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ProfessionCard(
                    profession = Profession.ROGUE,
                    name = "Разбойник",
                    description = "Высокая ловкость",
                    onClick = { onProfessionSelected(Profession.ROGUE) },
                    modifier = Modifier.weight(1f)
                )
                ProfessionCard(
                    profession = Profession.PALADIN,
                    name = "Паладин",
                    description = "Сбалансированный",
                    onClick = { onProfessionSelected(Profession.PALADIN) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun ProfessionCard(
    profession: Profession,
    name: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(200.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF533483)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = name,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

