package com.example.neuralforge.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuralforge.ui.theme.NeonGreen

@Composable
fun DigitalTwinSection(modifier: Modifier = Modifier) {
    SectionContainer(
        title = "[Digital Twin]",
        status = "Level 04 / Learning",
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Placeholder for Icon
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f))
                    .border(1.dp, MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center
            ) {
                Text("forge", color = MaterialTheme.colorScheme.secondary, fontSize = 10.sp)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    "Creator Twin",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    "Authority Builder",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                TechProgressBar(progress = 0.87f)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        DashboardStatRow("Voice lock", "87%")
        DashboardStatRow("Memory vectors", "1284")
        DashboardStatRow("Source of truth", "NeuralForge")
    }
}

@Composable
fun WorkflowSection(modifier: Modifier = Modifier) {
    SectionContainer(
        title = "[Agent Workflows]",
        status = "STANDBY",
        modifier = modifier
    ) {
        val workflows = listOf(
            "MORNING BRIEFING", "SCAN TRENDS",
            "GENERATE CONTENT", "ANALYZE COMPETITORS",
            "DETECT LEADS", "AUDIT PR RISK"
        )
        
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            workflows.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { workflow ->
                        WorkflowButton(text = workflow, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun AgentPulseSection(modifier: Modifier = Modifier) {
    SectionContainer(
        title = "[Agent Pulse]",
        status = "4 ACTIVE",
        modifier = modifier
    ) {
        val agents = listOf(
            AgentInfo("SUP / Supervisor Agent", "THINKING", "Orchestrates the autonomous creator OS", 0.4f),
            AgentInfo("TRD / Trend Agent", "SCANNING", "Discovers fast-moving platform opportunities", 0.7f),
            AgentInfo("DNA / Brand DNA Agent", "REVIEWING", "Protects creator identity and voice", 0.9f)
        )
        
        agents.forEach { agent ->
            AgentPulseItem(agent)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

data class AgentInfo(val name: String, val status: String, val desc: String, val progress: Float)

@Composable
fun AgentPulseItem(agent: AgentInfo) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.Gray.copy(alpha = 0.2f))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(agent.name, style = MaterialTheme.typography.labelMedium, color = Color.White)
            Text(agent.status, style = MaterialTheme.typography.labelSmall, color = NeonGreen)
        }
        Text(agent.desc, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        Spacer(modifier = Modifier.height(4.dp))
        TechProgressBar(progress = agent.progress)
    }
}

@Composable
fun WorkflowButton(text: String, modifier: Modifier = Modifier) {
    Button(
        onClick = { },
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(2.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DashboardStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        Text(value, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
    }
}
