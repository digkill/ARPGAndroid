package org.mediarise.arpg.ui.game

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.mediarise.arpg.data.Character
import org.mediarise.arpg.ui.game.components.*

@Composable
fun GameScreen(
    character: Character,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // 3D Game View with hero model
        Game3DView(
            hero = character.hero,
            modifier = Modifier.fillMaxSize()
        )

        // Top UI - Character Stats
        CharacterStatsPanel(
            character = character,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
        )

        // Minimap - Top Right (reduced by 1.5x)
        Minimap(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(100.dp)
        )

        // Inventory Panel - Right Side (2 rows)
        InventoryPanel(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(16.dp)
        )

        // Skills Panel - Bottom Right (1 row)
        SkillsPanel(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )

        // Joysticks - Bottom Left
        JoystickControls(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        )
    }
}

