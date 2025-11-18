package org.mediarise.arpg.ui.game.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SkillsPanel(
    modifier: Modifier = Modifier
) {
    // Skills in 1 row - 10 skills
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(10) { index ->
            SkillSlot(
                skillNumber = index + 1,
                modifier = Modifier.size(50.dp)
            )
        }
    }
}

@Composable
fun SkillSlot(
    skillNumber: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp)
            )
            .border(2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .clickable { /* Handle skill click */ },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = skillNumber.toString(),
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

