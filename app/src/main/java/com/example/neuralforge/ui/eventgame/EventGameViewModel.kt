package com.example.neuralforge.ui.eventgame

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.neuralforge.data.openrouter.EventQuestRepository
import com.example.neuralforge.data.openrouter.OpenRouterServiceFactory
import com.example.neuralforge.data.state.SharedGameState
import com.example.neuralforge.data.verification.ImageEncoder
import com.example.neuralforge.data.verification.ImageVerificationService
import com.example.neuralforge.domain.game.EventGameUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Side-effects emitted by [EventGameViewModel] that the UI layer must handle
 * (e.g. launching the device camera).
 */
sealed interface EventGameEffect {
    data object LaunchCamera : EventGameEffect
}

/**
 * ViewModel for the Event Game screen.
 *
 * Manages the event context input, calls [EventQuestRepository] to generate
 * dynamic quests from the EventMaster NPC, and executes on-device EXIF + ML Kit verification.
 */
class EventGameViewModel(
    private val eventQuestRepository: EventQuestRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EventGameUiState(
            aiConnectionLabel = if (eventQuestRepository.isConfigured) {
                "OPENROUTER / ${eventQuestRepository.modelName}"
            } else {
                "LOCAL DEMO / ADD OPENROUTER_API_KEY"
            }
        )
    )
    val uiState: StateFlow<EventGameUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<EventGameEffect>()
    val effects: SharedFlow<EventGameEffect> = _effects.asSharedFlow()

    /**
     * Updates the event context text as the user types.
     */
    fun onEventContextChanged(value: String) {
        _uiState.update { it.copy(eventContext = value) }
    }

    /**
     * Calls the EventMaster NPC to generate a dynamic quest based on the
     * current [EventGameUiState.eventContext].
     */
    fun generateDynamicQuest() {
        val context = _uiState.value.eventContext.trim()
        if (context.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Type an event context first — describe where you are and what's happening.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, verificationReport = null)
            }

            eventQuestRepository.generateDynamicQuest(context)
                .onSuccess { quest ->
                    SharedGameState.setMasterQuest(quest)
                    _uiState.update {
                        it.copy(
                            activeQuest = quest,
                            isLoading = false,
                            errorMessage = null,
                            verificationReport = null,
                            questHistory = it.questHistory + quest
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "EventMaster could not generate a quest. Check your API key or network."
                        )
                    }
                }
        }
    }

    /**
     * Emits a [EventGameEffect.LaunchCamera] side-effect so the UI can
     * open the device camera for task completion.
     */
    fun launchCamera() {
        viewModelScope.launch {
            _effects.emit(EventGameEffect.LaunchCamera)
        }
    }

    fun onCameraLaunchError(message: String) {
        _uiState.update {
            it.copy(
                isVerifying = false,
                errorMessage = message
            )
        }
    }

    /**
     * Executes on-device EXIF anti-cheat forensics and ML Kit text recognition on
     * the captured photo to autonomously verify quest completion.
     */
    fun verifyCapturedPhoto(context: Context, imageUri: Uri) {
        val quest = _uiState.value.activeQuest
        val textToScan = quest?.questInstructions.orEmpty() + " " + _uiState.value.eventContext
        val targetKeywords = extractTargetKeywords(textToScan)

        viewModelScope.launch {
            _uiState.update { it.copy(isVerifying = true, errorMessage = null) }
            val localReport = ImageVerificationService.verifyQuestImage(
                context = context,
                imageUri = imageUri,
                questTaskKeywords = targetKeywords,
                enforceStrictHardware = false
            )

            val base64Image = ImageEncoder.toBase64Jpeg(context, imageUri)

            // Invoke OpenRouter Multimodal Vision LLM for image understanding & token tracking
            val aiResult = eventQuestRepository.analyzeAndVerifyTask(
                imageBase64 = base64Image,
                taskInstructions = quest?.questInstructions ?: "Verify event task",
                extractedOcrText = localReport.recognizedText,
                deviceHardware = "${localReport.make} ${localReport.model}",
                timestamp = localReport.dateTime ?: "Live capture"
            )

            val aiAnalysis = aiResult.getOrNull()
            val isAiVerified = aiAnalysis != null && (aiAnalysis.verdict.equals("AUTHENTICATED", ignoreCase = true) || aiAnalysis.verdict.equals("VERIFIED", ignoreCase = true))
            val isAiFlagged = aiAnalysis != null && aiAnalysis.verdict.equals("FLAGGED", ignoreCase = true)

            val isPassed = if (eventQuestRepository.isConfigured) {
                isAiVerified || (localReport.isContentPassed && !isAiFlagged)
            } else {
                localReport.isOverallPassed
            }

            val aiModelName = aiAnalysis?.modelName ?: eventQuestRepository.modelName
            val aiComment = aiAnalysis?.commentary
                ?: if (isPassed) "Verified via On-Device Forensics & ML Kit OCR." else "Task verification failed: target objective not found in photo."

            val finalReport = localReport.copy(
                aiModelUsed = aiModelName,
                aiCommentary = aiComment,
                isOverallPassed = isPassed,
                feedbackMessage = "${localReport.feedbackMessage}\n🤖 AI Review ($aiModelName): \"$aiComment\""
            )

            val awardedPoints = if (isPassed) (aiAnalysis?.bonusScore ?: 100) else 0

            android.util.Log.i("NeuralForge:DecisionMatrix", "╔══════════════════════════════════════════════════════════════════╗")
            android.util.Log.i("NeuralForge:DecisionMatrix", "║       NEURALFORGE ZERO-TRUST VERIFICATION DECISION MATRIX        ║")
            android.util.Log.i("NeuralForge:DecisionMatrix", "╠══════════════════════════════════════════════════════════════════╣")
            android.util.Log.i("NeuralForge:DecisionMatrix", "║ • Quest Task     : ${quest?.questInstructions ?: "Dynamic Event Task"}")
            android.util.Log.i("NeuralForge:DecisionMatrix", "║ • Device Hardware: ${finalReport.make} ${finalReport.model} (${finalReport.dateTime ?: "Live"})")
            android.util.Log.i("NeuralForge:DecisionMatrix", "║ • EXIF Authentic : ${finalReport.isMetadataAuthentic} | Hardware Match: ${finalReport.isHardwareVerified}")
            android.util.Log.i("NeuralForge:DecisionMatrix", "║ • OCR Match      : ${finalReport.matchedKeywords.ifEmpty { listOf("None") }} | Content Pass: ${finalReport.isContentPassed}")
            android.util.Log.i("NeuralForge:DecisionMatrix", "║ • Vision AI Model: $aiModelName")
            android.util.Log.i("NeuralForge:DecisionMatrix", "║ • Vision Verdict : ${aiAnalysis?.verdict ?: "OFFLINE_SIMULATION"}")
            android.util.Log.i("NeuralForge:DecisionMatrix", "║ • AI Commentary  : \"$aiComment\"")
            android.util.Log.i("NeuralForge:DecisionMatrix", "║ • Final Decision : ${if (isPassed) "✅ PASSED & AUTHENTICATED (+${awardedPoints} pts)" else "❌ REJECTED (0 pts)"}")
            android.util.Log.i("NeuralForge:DecisionMatrix", "╚══════════════════════════════════════════════════════════════════╝")

            if (isPassed) {
                com.example.neuralforge.data.leaderboard.LeaderboardRepository.recordTaskCompletion(
                    playerName = "You (Player)",
                    taskName = quest?.questInstructions?.take(28) ?: "Event Quest Verified",
                    points = awardedPoints,
                    isExifVerified = finalReport.isMetadataAuthentic,
                    isOcrVerified = finalReport.isContentPassed
                )
            }

            _uiState.update {
                it.copy(
                    isVerifying = false,
                    verificationReport = finalReport,
                    errorMessage = if (!isPassed) "Task Not Verified: $aiComment" else null
                )
            }
        }
    }

    private fun extractTargetKeywords(text: String): List<String> {
        val stopWords = setOf(
            "the", "a", "an", "and", "or", "in", "on", "at", "to", "for", "of",
            "with", "by", "is", "are", "take", "picture", "find", "photo", "get",
            "secret", "player", "needs", "we", "your", "task", "from"
        )
        val extractedWords = text.lowercase()
            .replace(Regex("[^a-zA-Z0-9 ]"), " ")
            .split(" ")
            .map { it.trim() }
            .filter { it.length >= 3 && it !in stopWords }

        val commonTerms = listOf("iqoo", "z11", "vivo", "router", "moderator", "code", "booth", "hackathon", "sponsor", "camera")
        val matchedCommon = commonTerms.filter { text.contains(it, ignoreCase = true) }

        return (matchedCommon + extractedWords).distinct().take(8)
    }

    companion object {
        /**
         * Creates a [ViewModelProvider.Factory] for [EventGameViewModel].
         */
        fun factory(
            repository: EventQuestRepository? = null
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val repo = repository ?: OpenRouterServiceFactory.createEventQuestRepository()
                    return EventGameViewModel(repo) as T
                }
            }
        }
    }
}
