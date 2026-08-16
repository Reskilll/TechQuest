package com.example.neuralforge.data.openrouter

import com.example.neuralforge.domain.game.GamePhase
import com.example.neuralforge.domain.game.Landmark
import com.example.neuralforge.domain.game.NPCCommand

data class NPCCommandResponse(
    val npcName: String,
    val speech: String,
    val command: NPCCommand,
    val targetLandmark: Landmark?,
    val nextPhase: GamePhase?,
    val guessedTechTerm: String?,
    val subTasks: List<String>,
    val confidence: Float
)
