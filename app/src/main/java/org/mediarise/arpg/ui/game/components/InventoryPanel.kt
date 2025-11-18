package org.mediarise.arpg.ui.game.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun InventoryPanel(
    modifier: Modifier = Modifier
) {
    // Inventory in 2 rows - 4 items per row (reduced by 1.25x)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(4) { index ->
                InventorySlot(
                    slotNumber = index + 1,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(4) { index ->
                InventorySlot(
                    slotNumber = index + 5,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}

@Composable
fun InventorySlot(
    slotNumber: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp)
            )
            .border(2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .clickable { /* Handle item click */ }
    ) {
        // Item icon would go here
    }
}

