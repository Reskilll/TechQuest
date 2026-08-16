package com.example.neuralforge.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuralforge.data.state.SharedGameState
import com.example.neuralforge.ui.theme.CyberBlue
import com.example.neuralforge.ui.theme.CyberYellow

/**
 * Interactive model engine selector that cycles through the supported
 * OpenRouter models:
 * 1. MiniMax M3 (Champion 🏆)
 * 2. DeepSeek V4 Pro (Fast & Smart ⚡)
 * 3. DeepSeek V4 Flash (Recommended 🚀)
 */
@Composable
fun ModelEngineSelectorPill(modifier: Modifier = Modifier) {
    val selectedModel by SharedGameState.selectedModel.collectAsState()

    Surface(
        modifier = modifier.clickable { SharedGameState.cycleNextModel() },
        color = CyberBlue.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, CyberBlue.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "⚡ ${selectedModel.displayName}",
                color = CyberBlue,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
            Surface(
                color = CyberYellow.copy(alpha = 0.18f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = selectedModel.badge,
                    color = CyberYellow,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}
