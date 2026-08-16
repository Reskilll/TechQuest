package com.example.neuralforge.ui.quest

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.neuralforge.data.leaderboard.LeaderboardRepository
import com.example.neuralforge.data.openrouter.NPCCommandResponse
import com.example.neuralforge.data.openrouter.OpenRouterRepository
import com.example.neuralforge.data.openrouter.OpenRouterServiceFactory
import com.example.neuralforge.data.openrouter.QuestAiContext
import com.example.neuralforge.data.state.SharedGameState
import com.example.neuralforge.data.verification.ImageEncoder
import com.example.neuralforge.data.verification.ImageVerificationService
import com.example.neuralforge.domain.game.DialogueLine
import com.example.neuralforge.domain.game.GamePhase
import com.example.neuralforge.domain.game.Landmark
import com.example.neuralforge.domain.game.NPCCommand
import com.example.neuralforge.domain.game.QuestUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MasterclassVideoUrl = "https://www.youtube.com/watch?v=6_wK_Ud8--0"

sealed interface QuestEffect {
    data object LaunchCamera : QuestEffect
    data object LaunchVoiceInput : QuestEffect
    data class OpenExternalUrl(val url: String) : QuestEffect
}

class QuestViewModel(
    private val openRouterRepository: OpenRouterRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        QuestUiState(
            aiConnectionLabel = if (openRouterRepository.isConfigured) {
                "OPENROUTER / ${openRouterRepository.modelName}"
            } else {
                "LOCAL DEMO / ADD OPENROUTER_API_KEY"
            }
        )
    )
    val uiState: StateFlow<QuestUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<QuestEffect>()
    val effects: SharedFlow<QuestEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            SharedGameState.activeMasterQuest.collectLatest { quest ->
                _uiState.update { current ->
                    current.copy(
                        masterEventQuest = quest,
                        masterQuestLandmark = SharedGameState.masterQuestLandmark.value,
                        dialogue = if (quest != null) {
                            current.dialogue.plus(
                                DialogueLine(
                                    speaker = "ForgeGuide",
                                    text = "⭐ Live Event Task: \"${quest.questInstructions.take(75)}\" Check the target on your map!"
                                )
                            ).trimDialogue()
                        } else {
                            current.dialogue
                        }
                    )
                }
            }
        }
    }

    fun movePlayerTo(landmark: Landmark) {
        val current = _uiState.value
        val nextPhase = when {
            current.phase == GamePhase.JOIN_OFFICE && landmark == Landmark.DESK_BOB -> {
                GamePhase.FIND_IQOO_LOGO
            }

            current.phase == GamePhase.FIND_IQOO_LOGO && landmark == Landmark.IQOO_LOGO_WALL -> {
                GamePhase.OPEN_CAMERA
            }

            else -> current.phase
        }

        val discoveredLogo = current.discoveredLogo || landmark == Landmark.IQOO_LOGO_WALL
        val playerSpeech = when {
            landmark == Landmark.IQOO_LOGO_WALL -> "Found the hidden iQOO wall."
            landmark == Landmark.DESK_BOB -> "Bob's desk is online."
            landmark == Landmark.WATER_COOLER -> "Cooldown checkpoint reached."
            landmark == Landmark.MASTERCLASS_ZONE -> "Video zone located."
            else -> "Moving to ${landmark.label}."
        }
        val npcSpeech = when (nextPhase) {
            GamePhase.FIND_IQOO_LOGO -> "Good. The logo is hidden on the east wall."
            GamePhase.OPEN_CAMERA -> "That is the mark. Scan the physical logo to unlock AI routing."
            else -> current.npcSpeech
        }

        _uiState.update {
            it.copy(
                phase = nextPhase,
                playerLandmark = landmark,
                playerSpeech = playerSpeech,
                npcSpeech = npcSpeech,
                discoveredLogo = discoveredLogo,
                errorMessage = null,
                dialogue = it.dialogue.plus(DialogueLine("Player", playerSpeech)).trimDialogue()
            )
        }
    }

    fun requestCameraScan() {
        viewModelScope.launch {
            _effects.emit(QuestEffect.LaunchCamera)
        }
    }

    fun verifyLogoPhoto(context: Context, imageUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingLogo = true, errorMessage = null) }

            val localReport = ImageVerificationService.verifyQuestImage(
                context = context,
                imageUri = imageUri,
                questTaskKeywords = listOf("iqoo", "vivo", "logo", "z11", "screen", "squad"),
                enforceStrictHardware = false
            )

            // Encode image to base64 for Multimodal Vision processing on OpenRouter
            val base64Image = ImageEncoder.toBase64Jpeg(context, imageUri)
            val aiResult = openRouterRepository.analyzeImageWithVision(
                imageBase64 = base64Image,
                taskContext = "Find and scan the physical iQOO logo wall or iQOO device.",
                ocrText = localReport.recognizedText,
                make = localReport.make,
                model = localReport.model,
                timestamp = localReport.dateTime ?: "Live Capture"
            )

            val aiAnalysis = aiResult.getOrNull()
            val isAiVerified = aiAnalysis != null && (aiAnalysis.verdict.equals("AUTHENTICATED", ignoreCase = true) || aiAnalysis.verdict.equals("VERIFIED", ignoreCase = true))
            val isAiFlagged = aiAnalysis != null && aiAnalysis.verdict.equals("FLAGGED", ignoreCase = true)

            val isPassed = if (openRouterRepository.isConfigured) {
                isAiVerified || (localReport.isContentPassed && !isAiFlagged)
            } else {
                localReport.isOverallPassed
            }

            val aiModelName = aiAnalysis?.modelName ?: openRouterRepository.modelName
            val aiComment = aiAnalysis?.commentary
                ?: if (isPassed) "Verified on ${localReport.make} ${localReport.model}." else "Verification failed: target logo not detected in photo."

            val finalReport = localReport.copy(
                aiModelUsed = aiModelName,
                aiCommentary = aiComment,
                isOverallPassed = isPassed,
                feedbackMessage = "${localReport.feedbackMessage}\n🤖 Vision AI ($aiModelName): \"$aiComment\""
            )

            val awardedPoints = if (isPassed) (aiAnalysis?.bonusScore ?: 120) else 0

            Log.i("NeuralForge:DecisionMatrix", "╔══════════════════════════════════════════════════════════════════╗")
            Log.i("NeuralForge:DecisionMatrix", "║       NEURALFORGE ZERO-TRUST VERIFICATION DECISION MATRIX        ║")
            Log.i("NeuralForge:DecisionMatrix", "╠══════════════════════════════════════════════════════════════════╣")
            Log.i("NeuralForge:DecisionMatrix", "║ • Task Objective : Find and scan the physical iQOO logo wall     ║")
            Log.i("NeuralForge:DecisionMatrix", "║ • Device Forensics: ${finalReport.make} ${finalReport.model} (${finalReport.dateTime ?: "Live"})")
            Log.i("NeuralForge:DecisionMatrix", "║ • EXIF Authentic : ${finalReport.isMetadataAuthentic} | Hardware Match: ${finalReport.isHardwareVerified}")
            Log.i("NeuralForge:DecisionMatrix", "║ • OCR Match      : ${finalReport.matchedKeywords.ifEmpty { listOf("None") }} | Content Pass: ${finalReport.isContentPassed}")
            Log.i("NeuralForge:DecisionMatrix", "║ • Vision AI Model: $aiModelName")
            Log.i("NeuralForge:DecisionMatrix", "║ • Vision Verdict : ${aiAnalysis?.verdict ?: "OFFLINE_SIMULATION"}")
            Log.i("NeuralForge:DecisionMatrix", "║ • AI Commentary  : \"$aiComment\"")
            Log.i("NeuralForge:DecisionMatrix", "║ • Final Decision : ${if (isPassed) "✅ PASSED & AUTHENTICATED (+${awardedPoints} pts)" else "❌ REJECTED (0 pts)"}")
            Log.i("NeuralForge:DecisionMatrix", "╚══════════════════════════════════════════════════════════════════╝")

            if (isPassed) {
                val matchedKeywordsStr = if (finalReport.matchedKeywords.isNotEmpty()) {
                    "Matched: ${finalReport.matchedKeywords.joinToString()}"
                } else {
                    "Vision Authenticated"
                }

                _uiState.update {
                    it.copy(
                        phase = GamePhase.OPEN_ROUTER_UNLOCKED,
                        playerLandmark = Landmark.CAMERA_MARKER,
                        playerSpeech = "Physical logo scanned ($matchedKeywordsStr).",
                        npcSpeech = aiComment,
                        discoveredLogo = true,
                        isVerifyingLogo = false,
                        logoVerificationReport = finalReport,
                        dialogue = it.dialogue
                            .plus(DialogueLine("Player", "Physical logo scanned ($matchedKeywordsStr)"))
                            .plus(DialogueLine("ForgeGuide", aiComment))
                            .trimDialogue(),
                        errorMessage = null
                    )
                }

                LeaderboardRepository.recordTaskCompletion(
                    playerName = "You (Player)",
                    taskName = "iQOO Logo Wall Scan",
                    points = awardedPoints,
                    isExifVerified = finalReport.isMetadataAuthentic,
                    isOcrVerified = finalReport.isContentPassed
                )

                askOpenRouter("Camera verified the physical iQOO logo with Vision AI ($aiModelName). Hardware forensics confirmed ${finalReport.make} ${finalReport.model} (${finalReport.dateTime ?: "Live"}). AI Verdict: $aiComment. Guide player to the masterclass zone.")
            } else {
                _uiState.update {
                    it.copy(
                        isVerifyingLogo = false,
                        logoVerificationReport = finalReport,
                        npcSpeech = "Scan rejected: $aiComment",
                        errorMessage = "Verification Failed: $aiComment Please aim directly at the iQOO logo.",
                        dialogue = it.dialogue
                            .plus(DialogueLine("Player", "Submitted photo for verification."))
                            .plus(DialogueLine("ForgeGuide", "❌ $aiComment"))
                            .trimDialogue()
                    )
                }
            }
        }
    }

    fun onCameraScanCompleted(success: Boolean) {
        if (!success) {
            _uiState.update {
                it.copy(errorMessage = "Camera capture was cancelled. Try scanning the logo again.")
            }
            return
        }

        _uiState.update {
            it.copy(
                phase = GamePhase.OPEN_ROUTER_UNLOCKED,
                playerLandmark = Landmark.CAMERA_MARKER,
                playerSpeech = "Logo scan captured.",
                npcSpeech = "OpenRouter channel opening. Asking the NPC for the next clue...",
                discoveredLogo = true,
                dialogue = it.dialogue
                    .plus(DialogueLine("Player", "Logo scan captured."))
                    .plus(DialogueLine("ForgeGuide", "OpenRouter channel opening."))
                    .trimDialogue(),
                errorMessage = null
            )
        }
        askOpenRouter("Camera verified the physical iQOO logo. Generate the next clue.")
    }

    fun onCameraUnavailable(message: String?) {
        _uiState.update {
            it.copy(
                isVerifyingLogo = false,
                errorMessage = message ?: "No camera app is available on this device."
            )
        }
    }

    fun requestNextClue() {
        if (_uiState.value.phase != GamePhase.OPEN_ROUTER_UNLOCKED) {
            return
        }

        askOpenRouter("Generate the next clue from the verified logo context.")
    }

    fun openMasterclassExternally() {
        viewModelScope.launch {
            _effects.emit(QuestEffect.OpenExternalUrl(MasterclassVideoUrl))
        }
    }

    fun completeMasterclass() {
        _uiState.update {
            it.copy(
                phase = GamePhase.AI_GUESSING_QUEST,
                playerLandmark = Landmark.NPC_STAGE,
                npcLandmark = Landmark.NPC_STAGE,
                playerSpeech = "Masterclass watched.",
                npcSpeech = "Final round. Give me a clue and I will guess the tech term.",
                activeSubTasks = listOf("Give ForgeGuide a tech clue by text or voice."),
                dialogue = it.dialogue
                    .plus(DialogueLine("Player", "Masterclass watched."))
                    .plus(DialogueLine("ForgeGuide", "Final round unlocked."))
                    .trimDialogue(),
                errorMessage = null
            )
        }
    }

    fun onDraftMessageChanged(value: String) {
        _uiState.update { it.copy(draftMessage = value) }
    }

    fun submitDraftMessage() {
        val message = _uiState.value.draftMessage.trim()
        if (message.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Type a clue or use voice input first.") }
            return
        }

        _uiState.update {
            it.copy(
                draftMessage = "",
                playerSpeech = message,
                dialogue = it.dialogue.plus(DialogueLine("Player", message)).trimDialogue()
            )
        }
        askOpenRouter(message)
    }

    fun requestVoiceInput() {
        viewModelScope.launch {
            _effects.emit(QuestEffect.LaunchVoiceInput)
        }
    }

    fun onVoiceInput(text: String?) {
        val message = text?.trim().orEmpty()
        if (message.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Voice input did not return any text.") }
            return
        }

        _uiState.update { it.copy(draftMessage = message) }
        submitDraftMessage()
    }

    fun onVoiceUnavailable(message: String?) {
        _uiState.update {
            it.copy(errorMessage = message ?: "Speech recognition is not available on this device.")
        }
    }

    fun onExternalVideoUnavailable(message: String?) {
        _uiState.update {
            it.copy(errorMessage = message ?: "No app is available to open the masterclass video.")
        }
    }

    private fun askOpenRouter(playerMessage: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isNpcThinking = true,
                    errorMessage = null,
                    npcSpeech = "Thinking through the route..."
                )
            }

            val state = _uiState.value
            val context = QuestAiContext(
                phase = state.phase,
                playerLandmark = state.playerLandmark,
                npcLandmark = state.npcLandmark,
                discoveredLogo = state.discoveredLogo,
                activeSubTasks = state.activeSubTasks,
                playerMessage = playerMessage
            )

            openRouterRepository.generateNpcCommand(context)
                .onSuccess(::applyNpcCommand)
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isNpcThinking = false,
                            npcSpeech = "The AI route failed. Check your OpenRouter key or network.",
                            errorMessage = error.message ?: "OpenRouter request failed.",
                            dialogue = it.dialogue
                                .plus(DialogueLine("ForgeGuide", "The AI route failed."))
                                .trimDialogue()
                        )
                    }
                }
        }
    }

    private fun applyNpcCommand(response: NPCCommandResponse) {
        _uiState.update { current ->
            val commandPhase = when (response.command) {
                NPCCommand.START_CAMERA -> GamePhase.OPEN_CAMERA
                NPCCommand.START_VIDEO -> GamePhase.MASTERCLASS_VIDEO
                else -> response.nextPhase ?: current.phase
            }
            val nextPhase = if (
                current.phase == GamePhase.OPEN_ROUTER_UNLOCKED &&
                response.targetLandmark == Landmark.MASTERCLASS_ZONE &&
                response.nextPhase == null
            ) {
                GamePhase.MASTERCLASS_VIDEO
            } else {
                commandPhase
            }

            val playerLandmark = when (response.command) {
                NPCCommand.MOVE_PLAYER -> response.targetLandmark ?: current.playerLandmark
                else -> current.playerLandmark
            }
            val npcLandmark = when (response.command) {
                NPCCommand.MOVE_NPC,
                NPCCommand.ADVANCE_PHASE,
                NPCCommand.START_VIDEO,
                NPCCommand.ADD_SUBTASKS,
                NPCCommand.GUESS_TECH_TERM -> response.targetLandmark ?: current.npcLandmark

                else -> current.npcLandmark
            }

            current.copy(
                phase = nextPhase,
                playerLandmark = playerLandmark,
                npcLandmark = npcLandmark,
                npcSpeech = response.speech,
                isNpcThinking = false,
                lastGuess = response.guessedTechTerm ?: current.lastGuess,
                activeSubTasks = (current.activeSubTasks + response.subTasks)
                    .distinct()
                    .takeLast(5),
                errorMessage = null,
                dialogue = current.dialogue
                    .plus(DialogueLine(response.npcName, response.speech))
                    .trimDialogue()
            )
        }
    }

    companion object {
        fun factory(
            repository: OpenRouterRepository = OpenRouterServiceFactory.createRepository()
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return QuestViewModel(repository) as T
                }
            }
        }
    }
}

private fun List<DialogueLine>.trimDialogue(): List<DialogueLine> = takeLast(8)
