package org.mediarise.arpg.ui.game.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mediarise.arpg.data.HeroAnimation

@Composable
fun SkillsPanel(
    modifier: Modifier = Modifier,
    onSkillSelected: (HeroAnimation) -> Unit = {}
) {
    val animationOrder = listOf(
        HeroAnimation.SKILL1,
        HeroAnimation.SKILL2,
        HeroAnimation.SKILL3,
        HeroAnimation.SKILL4,
        HeroAnimation.ULT,
        HeroAnimation.HEAL,
        HeroAnimation.DEBAF,
        HeroAnimation.SCARY,
        HeroAnimation.DANCE,
        HeroAnimation.WON
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(10) { index ->
            val animation = animationOrder.getOrNull(index)
            SkillSlot(
                skillNumber = index + 1,
                modifier = Modifier.size(50.dp),
                onClick = {
                    animation?.let(onSkillSelected)
                }
            )
        }
    }
}

@Composable
fun SkillSlot(
    skillNumber: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .background(
                color = Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp)
            )
            .border(2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .clickable { onClick() },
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
