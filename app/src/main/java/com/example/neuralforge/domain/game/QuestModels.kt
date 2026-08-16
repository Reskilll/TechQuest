package com.example.neuralforge.domain.game

import com.example.neuralforge.domain.verification.VerificationReport

enum class NPCCommand {
    SAY,
    MOVE_NPC,
    MOVE_PLAYER,
    ADVANCE_PHASE,
    START_CAMERA,
    START_VIDEO,
    ADD_SUBTASKS,
    GUESS_TECH_TERM;

    companion object {
        fun fromWire(value: String?): NPCCommand {
            val normalized = value
                ?.trim()
                ?.uppercase()
                ?.replace("-", "_")
                ?.replace(" ", "_")
                .orEmpty()

            return entries.firstOrNull { it.name == normalized } ?: SAY
        }
    }
}

data class DialogueLine(
    val speaker: String,
    val text: String
)

data class QuestUiState(
    val phase: GamePhase = GamePhase.JOIN_OFFICE,
    val playerLandmark: Landmark = Landmark.ENTRANCE,
    val npcLandmark: Landmark = Landmark.DESK_BOB,
    val playerSpeech: String = "Clocking in.",
    val npcSpeech: String = "Welcome to NeuralForge HQ. Find me at Bob's desk.",
    val draftMessage: String = "",
    val discoveredLogo: Boolean = false,
    val isNpcThinking: Boolean = false,
    val isVerifyingLogo: Boolean = false,
    val logoVerificationReport: VerificationReport? = null,
    val aiConnectionLabel: String = "OPENROUTER",
    val activeSubTasks: List<String> = emptyList(),
    val masterEventQuest: DynamicQuest? = null,
    val masterQuestLandmark: Landmark? = null,
    val lastGuess: String? = null,
    val errorMessage: String? = null,
    val dialogue: List<DialogueLine> = listOf(
        DialogueLine("ForgeGuide", "Welcome to NeuralForge HQ. Find me at Bob's desk.")
    )
)
