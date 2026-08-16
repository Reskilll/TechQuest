package com.example.neuralforge.ui.leaderboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.example.neuralforge.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.neuralforge.domain.game.DynamicQuest
import com.example.neuralforge.domain.leaderboard.LeaderboardEntry
import com.example.neuralforge.domain.leaderboard.LeaderboardFilter
import com.example.neuralforge.ui.components.GridBackground
import com.example.neuralforge.ui.theme.Black800
import com.example.neuralforge.ui.theme.Black900
import com.example.neuralforge.ui.theme.CyberBlue
import com.example.neuralforge.ui.theme.CyberGreen
import com.example.neuralforge.ui.theme.CyberYellow
import com.example.neuralforge.ui.theme.NeonGreen

@Composable
fun LeaderboardRoute(
    viewModel: LeaderboardViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black900)
    ) {
        GridBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 34.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LeaderboardHeader(
                isModeratorMode = state.isModeratorMode,
                onToggleModerator = viewModel::toggleModeratorMode
            )

            // Active Master Event Quest Banner (Synced across the app)
            state.activeMasterQuest?.let { quest ->
                MasterQuestBanner(quest = quest)
            }

            if (state.statusMessage != null) {
                StatusToastCard(
                    message = state.statusMessage ?: "",
                    onDismiss = viewModel::clearStatusMessage
                )
            }

            // Top 3 Podium
            if (state.entries.size >= 3) {
                LeaderboardPodium(
                    first = state.entries[0],
                    second = state.entries[1],
                    third = state.entries[2]
                )
            }

            // Filter Chips
            FilterRow(
                selectedFilter = state.filter,
                onSelectFilter = viewModel::onFilterSelected
            )

            // Competitor Rankings Table
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.entries.forEach { entry ->
                    LeaderboardRowCard(
                        entry = entry,
                        isModeratorMode = state.isModeratorMode,
                        onAddBonus = { viewModel.addBonusPoints(entry.playerName, 50) },
                        onOverrideVerify = { viewModel.overrideVerification(entry.playerName) }
                    )
                }
            }

            // Moderator Control Deck (when Moderator Mode is enabled)
            AnimatedVisibility(
                visible = state.isModeratorMode,
                enter = fadeIn() + slideInVertically { it / 2 }
            ) {
                ModeratorControlDeck(
                    onReset = viewModel::resetLeaderboard
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ── Header ──────────────────────────────────────────────────────────────

@Composable
private fun LeaderboardHeader(
    isModeratorMode: Boolean,
    onToggleModerator: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_logo),
                contentDescription = "NeuralForge Logo",
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, CyberGreen.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            )
            Column {
                Text(
                    text = "HACKATHON LEADERBOARD",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = if (isModeratorMode) "MODERATOR CONTROL MODE ACTIVE" else "LIVE VERIFIED STANDINGS",
                    color = if (isModeratorMode) CyberYellow else CyberBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Surface(
            modifier = Modifier.clickable(onClick = onToggleModerator),
            color = if (isModeratorMode) CyberYellow.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, if (isModeratorMode) CyberYellow else Color.White.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = if (isModeratorMode) "👑 MODERATOR: ON" else "🛡️ MODERATOR VIEW",
                color = if (isModeratorMode) CyberYellow else Color.White.copy(alpha = 0.8f),
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

// ── Master Quest Banner (Synced) ────────────────────────────────────────

@Composable
private fun MasterQuestBanner(quest: DynamicQuest) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Black800.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, CyberBlue.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⭐ ACTIVE EVENT MASTER QUEST",
                    color = CyberBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Surface(
                    color = CyberBlue.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, CyberBlue),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "LIVE CHALLENGE",
                        color = CyberBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = quest.questInstructions,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

// ── Podium Component ────────────────────────────────────────────────────

@Composable
private fun LeaderboardPodium(
    first: LeaderboardEntry,
    second: LeaderboardEntry,
    third: LeaderboardEntry
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // 2nd Place (Silver)
        PodiumCard(
            entry = second,
            badge = "🥈 2ND",
            color = Color(0xFFC0C0C0),
            modifier = Modifier.weight(1f)
        )

        // 1st Place (Gold)
        PodiumCard(
            entry = first,
            badge = "🥇 1ST",
            color = CyberYellow,
            modifier = Modifier.weight(1.15f)
        )

        // 3rd Place (Bronze)
        PodiumCard(
            entry = third,
            badge = "🥉 3RD",
            color = Color(0xFFCD7F32),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PodiumCard(
    entry: LeaderboardEntry,
    badge: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Black800.copy(alpha = 0.95f),
        border = BorderStroke(1.5.dp, color),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = badge,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.playerName,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${entry.score} pts",
                color = CyberGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = "${entry.completedTasks} tasks",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp
            )
        }
    }
}

// ── Filter Chips ────────────────────────────────────────────────────────

@Composable
private fun FilterRow(
    selectedFilter: LeaderboardFilter,
    onSelectFilter: (LeaderboardFilter) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LeaderboardFilter.entries.forEach { filter ->
            val label = when (filter) {
                LeaderboardFilter.ALL -> "All Teams"
                LeaderboardFilter.EXIF_VERIFIED -> "🛡️ EXIF Verified"
                LeaderboardFilter.TOP_3 -> "🏆 Top 3"
            }
            val selected = selectedFilter == filter

            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyberBlue.copy(alpha = 0.2f),
                    selectedLabelColor = CyberBlue,
                    containerColor = Black800,
                    labelColor = Color.White.copy(alpha = 0.6f)
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = if (selected) CyberBlue else Color.White.copy(alpha = 0.15f)
                ),
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}

// ── Row Card ────────────────────────────────────────────────────────────

@Composable
private fun LeaderboardRowCard(
    entry: LeaderboardEntry,
    isModeratorMode: Boolean,
    onAddBonus: () -> Unit,
    onOverrideVerify: () -> Unit
) {
    val borderColor = when {
        entry.isCurrentPlayer -> CyberGreen
        entry.rank == 1 -> CyberYellow
        else -> Color.White.copy(alpha = 0.12f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Black800.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "#${entry.rank}",
                        color = if (entry.rank <= 3) CyberYellow else Color.White.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.width(32.dp)
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = entry.playerName,
                                color = if (entry.isCurrentPlayer) CyberGreen else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            if (entry.isCurrentPlayer) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = CyberGreen.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, CyberGreen),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "YOU",
                                        color = CyberGreen,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Last: ${entry.lastTaskName} • ${entry.timestampText}",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = "${entry.score} pts",
                    color = CyberGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Verification proof badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProofChip(
                        label = "🛡️ EXIF",
                        isVerified = entry.isExifVerified
                    )
                    ProofChip(
                        label = "🔍 ML OCR",
                        isVerified = entry.isOcrVerified
                    )
                }

                Text(
                    text = "${entry.completedTasks} tasks cleared",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 10.sp
                )
            }

            // Moderator quick actions for this row
            if (isModeratorMode) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onAddBonus,
                        modifier = Modifier.weight(1f).height(32.dp),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, CyberYellow)
                    ) {
                        Text("+50 Bonus", color = CyberYellow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOverrideVerify,
                        modifier = Modifier.weight(1f).height(32.dp),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, CyberBlue)
                    ) {
                        Text("🛡️ Verify Override", color = CyberBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProofChip(label: String, isVerified: Boolean) {
    val color = if (isVerified) CyberGreen else Color.White.copy(alpha = 0.3f)
    Surface(
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = "$label ${if (isVerified) "✓" else "—"}",
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

// ── Moderator Deck ──────────────────────────────────────────────────────

@Composable
private fun ModeratorControlDeck(
    onReset: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Black800.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, CyberYellow),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "👑 Moderator Live Control Panel",
                color = CyberYellow,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "As moderator, you can manually award points, override verification results, or reset scores.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF441111),
                    contentColor = Color(0xFFFF8888)
                )
            ) {
                Text("🔄 Reset Leaderboard Scores", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ── Status Toast ────────────────────────────────────────────────────────

@Composable
private fun StatusToastCard(message: String, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onDismiss),
        color = CyberBlue.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, CyberBlue),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⚡ $message",
                color = CyberBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "✕",
                color = CyberBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
