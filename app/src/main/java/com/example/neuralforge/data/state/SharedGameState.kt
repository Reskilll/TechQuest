package com.example.neuralforge.data.state

import com.example.neuralforge.domain.game.DynamicQuest
import com.example.neuralforge.domain.game.Landmark
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Supported OpenRouter model tiers optimized for live image analysis,
 * EXIF metadata reasoning, and dynamic Game Master quest orchestration.
 */
enum class OpenRouterModelTier(
    val id: String,
    val displayName: String,
    val tierLabel: String,
    val badge: String
) {
    MINIMAX_M3(
        id = "minimax/minimax-01",
        displayName = "MiniMax M3",
        tierLabel = "Champion 🏆",
        badge = "🏆 Champion"
    ),
    DEEPSEEK_V4_PRO(
        id = "deepseek/deepseek-chat",
        displayName = "DeepSeek V4 Pro",
        tierLabel = "Fast & Smart ⚡",
        badge = "⚡ Fast & Smart"
    ),
    DEEPSEEK_V4_FLASH(
        id = "deepseek/deepseek-chat-v4-flash",
        displayName = "DeepSeek V4 Flash",
        tierLabel = "Recommended 🚀",
        badge = "🚀 Recommended"
    );

    companion object {
        val DEFAULT = MINIMAX_M3

        fun fromModelId(modelId: String): OpenRouterModelTier {
            return entries.firstOrNull { it.id.equals(modelId, ignoreCase = true) } ?: DEFAULT
        }
    }
}

/**
 * Singleton state holder that bridges the Event Game Master Quests
 * with the 2D Map Landmarks, OpenRouter model selections, and the ForgeGuide NPC Console.
 */
object SharedGameState {

    private val _selectedModel = MutableStateFlow(OpenRouterModelTier.MINIMAX_M3)
    val selectedModel: StateFlow<OpenRouterModelTier> = _selectedModel.asStateFlow()

    private val _activeMasterQuest = MutableStateFlow<DynamicQuest?>(null)
    val activeMasterQuest: StateFlow<DynamicQuest?> = _activeMasterQuest.asStateFlow()

    private val _masterQuestLandmark = MutableStateFlow<Landmark?>(null)
    val masterQuestLandmark: StateFlow<Landmark?> = _masterQuestLandmark.asStateFlow()

    fun selectModel(tier: OpenRouterModelTier) {
        _selectedModel.value = tier
    }

    fun cycleNextModel(): OpenRouterModelTier {
        val next = when (_selectedModel.value) {
            OpenRouterModelTier.MINIMAX_M3 -> OpenRouterModelTier.DEEPSEEK_V4_PRO
            OpenRouterModelTier.DEEPSEEK_V4_PRO -> OpenRouterModelTier.DEEPSEEK_V4_FLASH
            OpenRouterModelTier.DEEPSEEK_V4_FLASH -> OpenRouterModelTier.MINIMAX_M3
        }
        _selectedModel.value = next
        return next
    }

    /**
     * Updates the active master quest and maps it to a target 2D map landmark.
     */
    fun setMasterQuest(quest: DynamicQuest?) {
        _activeMasterQuest.value = quest
        _masterQuestLandmark.value = if (quest != null) {
            correlateLandmark(quest.questInstructions + " " + quest.dialogue)
        } else {
            null
        }
    }

    /**
     * Correlates quest keywords to the most appropriate office map landmark.
     */
    fun findCorrelatedLandmark(quest: DynamicQuest): Landmark {
        return correlateLandmark(quest.questInstructions + " " + quest.dialogue)
    }

    private fun correlateLandmark(text: String): Landmark {
        val lower = text.lowercase()
        return when {
            lower.contains("iqoo") || lower.contains("z11") || lower.contains("logo") || lower.contains("phone") ->
                Landmark.IQOO_LOGO_WALL

            lower.contains("server") || lower.contains("rack") || lower.contains("cloud") || lower.contains("latency") ->
                Landmark.SERVER_RACK

            lower.contains("water") || lower.contains("cooler") || lower.contains("sponsor") || lower.contains("stall") ->
                Landmark.WATER_COOLER

            lower.contains("camera") || lower.contains("photo") || lower.contains("selfie") || lower.contains("scan") ->
                Landmark.CAMERA_MARKER

            lower.contains("video") || lower.contains("masterclass") || lower.contains("presentation") || lower.contains("stage") ->
                Landmark.MASTERCLASS_ZONE

            lower.contains("moderator") || lower.contains("host") || lower.contains("organizer") || lower.contains("speaker") ->
                Landmark.NPC_STAGE

            lower.contains("desk") || lower.contains("bob") || lower.contains("code") || lower.contains("password") ->
                Landmark.DESK_BOB

            else -> Landmark.NPC_STAGE
        }
    }
}
