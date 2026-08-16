package com.example.neuralforge.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuralforge.ui.theme.DarkGreen
import com.example.neuralforge.ui.theme.NeonGreen

@Composable
fun GridBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val gridSize = 40.dp.toPx()
        val strokeWidth = 1.dp.toPx()
        
        // Vertical lines
        var x = 0f
        while (x < size.width) {
            drawLine(
                color = Color(0xFF112211),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = strokeWidth
            )
            x += gridSize
        }
        
        // Horizontal lines
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = Color(0xFF112211),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokeWidth
            )
            y += gridSize
        }
    }
}

@Composable
fun SectionContainer(
    title: String,
    status: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            if (status != null) {
                Text(
                    text = status,
                    color = NeonGreen,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
fun TechProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = NeonGreen
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .border(1.dp, color.copy(alpha = 0.3f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                color = color,
                size = size.copy(width = size.width * progress)
            )
        }
    }
}
