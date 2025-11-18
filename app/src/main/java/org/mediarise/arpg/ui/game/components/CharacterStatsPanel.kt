package org.mediarise.arpg.ui.game.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mediarise.arpg.data.Character

@Composable
fun CharacterStatsPanel(
    character: Character,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 120.dp)
            .background(
                color = Color.Black.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 16.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Health Bar - shows fill percentage
        StatBar(
            label = "Здоровье",
            current = character.stats.health,
            max = character.stats.maxHealth,
            color = Color(0xFFFF0000)
        )

        // Mana Bar - shows fill percentage
        StatBar(
            label = "Мана",
            current = character.stats.mana,
            max = character.stats.maxMana,
            color = Color(0xFF0000FF)
        )

        // Attributes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Str:${character.stats.strength}",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Agl:${character.stats.agility}",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Int:${character.stats.intelligence}",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun StatBar(
    label: String,
    current: Int,
    max: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$current/$max",
                color = Color.White,
                fontSize = 9.sp
            )
        }
        Spacer(modifier = Modifier.height(1.dp))
        LinearProgressIndicator(
            progress = (current.toFloat() / max.toFloat()).coerceIn(0f, 1f),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = color,
            trackColor = Color.Gray.copy(alpha = 0.3f)
        )
    }
}

