package com.example.neuralforge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuralforge.ui.components.*
import com.example.neuralforge.ui.theme.Black900
import com.example.neuralforge.ui.theme.NeonGreen

@Composable
fun DashboardScreen() {
    Box(modifier = Modifier.fillMaxSize().background(Black900)) {
        GridBackground()
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(48.dp))
            Header()
            Spacer(modifier = Modifier.height(24.dp))
            DigitalTwinSection()
            Spacer(modifier = Modifier.height(16.dp))
            WorkflowSection()
            Spacer(modifier = Modifier.height(16.dp))
            AgentPulseSection()
            Spacer(modifier = Modifier.height(80.dp))
        }
        
        BottomNavBar(
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "NEURALFORGE",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Autonomous AI Social Media Engine",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                fontSize = 10.sp
            )
        }
        
        Surface(
            color = Color.Transparent,
            border = androidx.compose.foundation.BorderStroke(1.dp, NeonGreen),
            shape = MaterialTheme.shapes.extraSmall
        ) {
            Text(
                "AUTONOMOUS AGENTS ONLINE",
                color = NeonGreen,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun BottomNavBar(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Black900,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            NavButton("CMD", active = true)
            NavButton("AGT")
            NavButton("MEM")
            NavButton("STD")
            NavButton("WAR")
        }
    }
}

@Composable
fun NavButton(text: String, active: Boolean = false) {
    Surface(
        color = if (active) MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f) else Color.Transparent,
        border = if (active) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary) else null,
        modifier = Modifier.width(60.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text,
                color = if (active) MaterialTheme.colorScheme.secondary else Color.Gray,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
