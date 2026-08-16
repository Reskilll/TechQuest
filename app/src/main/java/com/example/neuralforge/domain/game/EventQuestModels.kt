package com.example.neuralforge.domain.game

import com.example.neuralforge.domain.verification.VerificationReport

/**
 * Represents a dynamically generated quest from the EventMaster NPC.
 *
 * The AI produces this JSON structure in response to a free-text event context
 * (e.g. "We are at the iQOO hackathon"). Each field maps 1:1 to the schema
 * enforced by the system prompt.
 *
 * @property dialogue      A short, in-character line from EventMaster.
 * @property npcAction     The NPC's current action (TALKING, POINTING, CELEBRATING, etc.).
 * @property triggerQuest  The quest trigger tag, typically "DYNAMIC_EVENT_TASK".
 * @property questInstructions The specific real-world task assigned to the player.
 */
data class DynamicQuest(
    val dialogue: String,
    val npcAction: String,
    val triggerQuest: String,
    val questInstructions: String
)

/**
 * UI state for the Event Game screen.
 *
 * @property eventContext          The free-text context typed by the organizer / player.
 * @property activeQuest           The currently displayed quest (null until the first generation).
 * @property isLoading             True while the AI is generating a quest.
 * @property isVerifying           True while on-device ML Kit OCR and EXIF verification are running.
 * @property verificationReport    The latest anti-cheat and OCR verification result.
 * @property errorMessage          Non-null when the last generation attempt failed.
 * @property questHistory          All previously generated quests in this session.
 * @property aiConnectionLabel     Human-readable label for the AI backend status.
 */
data class EventGameUiState(
    val eventContext: String = "",
    val activeQuest: DynamicQuest? = null,
    val isLoading: Boolean = false,
    val isVerifying: Boolean = false,
    val verificationReport: VerificationReport? = null,
    val errorMessage: String? = null,
    val questHistory: List<DynamicQuest> = emptyList(),
    val aiConnectionLabel: String = "OPENROUTER"
)
