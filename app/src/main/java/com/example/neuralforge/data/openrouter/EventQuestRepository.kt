package com.example.neuralforge.data.openrouter

import android.util.Log
import com.example.neuralforge.domain.game.DynamicQuest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

/**
 * Result of an OpenRouter LLM evaluation of a player's submitted task photo.
 */
data class TaskAiAnalysis(
    val verdict: String,
    val commentary: String,
    val bonusScore: Int,
    val modelName: String
)

/**
 * Repository contract for generating dynamic event quests and evaluating task submissions via OpenRouter.
 */
interface EventQuestRepository {
    val modelName: String
    val isConfigured: Boolean

    /**
     * Generates a [DynamicQuest] from the given free-text [eventContext].
     */
    suspend fun generateDynamicQuest(eventContext: String): Result<DynamicQuest>

    /**
     * Uses OpenRouter LLM (multimodal vision if imageBase64 provided) to evaluate the photo submission based on task instructions,
     * image pixels, extracted on-device OCR text, device metadata, and timestamp.
     */
    suspend fun analyzeAndVerifyTask(
        imageBase64: String? = null,
        taskInstructions: String,
        extractedOcrText: String,
        deviceHardware: String,
        timestamp: String
    ): Result<TaskAiAnalysis>
}

/**
 * Default implementation that calls the OpenRouter chat-completion endpoint
 * with the EventMaster prompts, then parses the response JSON.
 */
class DefaultEventQuestRepository(
    private val api: OpenRouterApi,
    private val apiKey: String,
    private val configuredModel: String = "minimax/minimax-01"
) : EventQuestRepository {

    companion object {
        private const val TAG = "NeuralForge:VisionAI"
        const val VISION_MODEL = "google/gemini-2.5-flash"
    }

    override val modelName: String
        get() = com.example.neuralforge.data.state.SharedGameState.selectedModel.value.id

    override val isConfigured: Boolean = apiKey.isNotBlank()

    override suspend fun generateDynamicQuest(eventContext: String): Result<DynamicQuest> {
        if (!isConfigured) {
            return Result.success(LocalEventQuestGenerator.generate(eventContext))
        }

        return runCatching {
            Log.i(TAG, "Requesting Dynamic Quest from OpenRouter with model: $modelName...")
            val rawResponse = api.createChatCompletion(buildQuestRequestBody(eventContext))
            EventQuestResponseParser.parse(rawResponse)
        }.recoverCatching { error ->
            Log.w(TAG, "Dynamic quest generation failed (${error.message}). Seamlessly falling back to local quest generator.", error)
            LocalEventQuestGenerator.generate(eventContext)
        }
    }

    override suspend fun analyzeAndVerifyTask(
        imageBase64: String?,
        taskInstructions: String,
        extractedOcrText: String,
        deviceHardware: String,
        timestamp: String
    ): Result<TaskAiAnalysis> {
        Log.i(TAG, "─── [3/3] OPENROUTER MULTIMODAL VISION AI (EventMaster) ───")
        Log.i(TAG, "  • API Endpoint       : https://openrouter.ai/api/v1/chat/completions")
        Log.i(TAG, "  • Vision Model       : $VISION_MODEL")
        Log.i(TAG, "  • Task Objective     : \"$taskInstructions\"")
        Log.i(TAG, "  • Image Attached     : ${!imageBase64.isNullOrBlank()} (Payload size: ${imageBase64?.length ?: 0} chars)")
        Log.i(TAG, "  • Hardware Forensics : $deviceHardware @ $timestamp")

        if (!isConfigured) {
            Log.w(TAG, "  ⚠️ OpenRouter API Key not configured. Running in Local Simulation Mode.")
            val isOcrMatched = extractedOcrText.isNotBlank()
            val analysis = if (isOcrMatched) {
                TaskAiAnalysis(
                    verdict = "VERIFIED",
                    commentary = "Local Simulation: Target verified on $deviceHardware. Well done adventurer!",
                    bonusScore = 100,
                    modelName = "$modelName (Offline)"
                )
            } else {
                TaskAiAnalysis(
                    verdict = "FLAGGED",
                    commentary = "Local Simulation: Objective text not detected in photo. Please retry capturing the target.",
                    bonusScore = 0,
                    modelName = "$modelName (Offline)"
                )
            }

            Log.i(TAG, "  • Offline Verdict    : ${analysis.verdict} | Bonus: +${analysis.bonusScore} pts")
            return Result.success(analysis)
        }

        return runCatching {
            val startTime = System.currentTimeMillis()
            val rawResponse = api.createChatCompletion(
                buildVerificationRequestBody(imageBase64, taskInstructions, extractedOcrText, deviceHardware, timestamp)
            )
            val elapsedMs = System.currentTimeMillis() - startTime
            val analysis = EventQuestResponseParser.parseTaskAnalysis(rawResponse, VISION_MODEL)

            Log.i(TAG, "  • Response Received  : 200 OK (${elapsedMs}ms)")
            Log.i(TAG, "  • AI Verdict         : ${analysis.verdict}")
            Log.i(TAG, "  • AI Commentary      : \"${analysis.commentary}\"")
            Log.i(TAG, "  • Bonus Points       : +${analysis.bonusScore} pts")

            analysis
        }.onFailure { error ->
            Log.e(TAG, "  ❌ OpenRouter Vision Request Failed: ${error.message}", error)
        }
    }

    // ── Request construction ────────────────────────────────────────────

    private fun buildQuestRequestBody(eventContext: String): RequestBody {
        val messages = JSONArray()
            .put(
                JSONObject()
                    .put("role", "system")
                    .put("content", questSystemPrompt(eventContext))
            )
            .put(
                JSONObject()
                    .put("role", "user")
                    .put("content", "Give me a quest!")
            )

        val payload = JSONObject()
            .put("model", modelName)
            .put("temperature", 0.8)
            .put("max_tokens", 400)
            .put("messages", messages)

        return payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    }

    private fun buildVerificationRequestBody(
        imageBase64: String?,
        taskInstructions: String,
        extractedOcrText: String,
        deviceHardware: String,
        timestamp: String
    ): RequestBody {
        val systemPrompt = """
            You are EventMaster, an autonomous AI Game Master reviewing a photo submission in a mixed-reality scavenger hunt.
            Your job is to strictly evaluate whether the submitted image matches the quest objective: "$taskInstructions".

            CRITICAL EVALUATION RULES:
            1. If the photo accurately and clearly fulfills the assigned task, set "verdict" to "VERIFIED", "bonusScore" to 100, and write an enthusiastic review praising the submission.
            2. If the photo is wrong, unrelated, blank, or fails to fulfill the task objective, set "verdict" to "FLAGGED", "bonusScore" to 0, and write an in-character explanation stating what is in the photo and why it was rejected.

            Return ONLY strict JSON adhering to this schema:
            {
              "verdict": "VERIFIED|FLAGGED",
              "commentary": "1-2 sentence in-character review explaining what was detected and the decision.",
              "bonusScore": 100
            }
        """.trimIndent()

        val userContent = JSONArray().apply {
            put(
                JSONObject()
                    .put("type", "text")
                    .put(
                        "text",
                        """
                            QUEST OBJECTIVE: $taskInstructions
                            DEVICE FORENSICS: $deviceHardware @ $timestamp
                            ON-DEVICE OCR EXTRACTED: "${extractedOcrText.ifBlank { "No text tokens detected" }}"
                            
                            Inspect the attached image against the objective and return JSON verification.
                        """.trimIndent()
                    )
            )

            if (!imageBase64.isNullOrBlank()) {
                put(
                    JSONObject()
                        .put("type", "image_url")
                        .put(
                            "image_url",
                            JSONObject()
                                .put("url", "data:image/jpeg;base64,$imageBase64")
                                .put("detail", "low")
                        )
                )
            }
        }

        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", userContent))

        val payload = JSONObject()
            .put("model", VISION_MODEL)
            .put("temperature", 0.2)
            .put("max_tokens", 400)
            .put("messages", messages)

        return payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    }

    private fun questSystemPrompt(eventContext: String): String {
        return """
            You are EventMaster, an autonomous AI Game Master for a live scavenger hunt.
            The event context is: "$eventContext".

            Generate a creative real-world scavenger hunt quest for participants.
            Return ONLY a valid JSON object matching this schema exactly:
            {
              "dialogue": "Dramatic 1-2 sentence speech from EventMaster to the player",
              "npc_action": "TALKING|POINTING|WHISPERING|CHALLENGING|CELEBRATING",
              "trigger_quest": "DYNAMIC_EVENT_TASK",
              "quest_instructions": "Clear, actionable real-world task for the player to do right now at the event"
            }

            Keep the dialogue dramatic and under 140 characters.
            Keep quest_instructions under 200 characters and actionable.
        """.trimIndent()
    }
}

// ── Response Parsing ────────────────────────────────────────────────────

/**
 * Extracts data models from the raw OpenRouter API response envelope.
 */
object EventQuestResponseParser {

    fun parse(apiResponse: String): DynamicQuest {
        val root = JSONObject(apiResponse)
        if (root.has("error")) {
            val errorObj = root.optJSONObject("error")
            val errorMsg = errorObj?.optString("message") ?: root.optString("error")
            throw IllegalStateException("OpenRouter API Error: $errorMsg")
        }

        val choices = root.optJSONArray("choices")
        if (choices == null || choices.length() == 0) {
            throw IllegalStateException("OpenRouter returned no choices: ${apiResponse.take(200)}")
        }

        val firstChoice = choices.getJSONObject(0)
        val messageObj = firstChoice.optJSONObject("message")
        val content = messageObj?.optString("content") ?: firstChoice.optString("text", "")
        if (content.isBlank()) {
            throw IllegalStateException("OpenRouter returned empty message content.")
        }

        return parseContent(content)
    }

    fun parseContent(content: String): DynamicQuest {
        val jsonText = extractJsonObject(content)
        val json = JSONObject(jsonText)

        return DynamicQuest(
            dialogue = json.optString("dialogue", "The quest awaits, adventurer."),
            npcAction = json.optString("npc_action", "TALKING"),
            triggerQuest = json.optString("trigger_quest", "DYNAMIC_EVENT_TASK"),
            questInstructions = json.optString("quest_instructions", "Explore and report back.")
        )
    }

    fun parseTaskAnalysis(apiResponse: String, modelName: String): TaskAiAnalysis {
        val root = JSONObject(apiResponse)
        if (root.has("error")) {
            val errorObj = root.optJSONObject("error")
            val errorMsg = errorObj?.optString("message") ?: root.optString("error")
            throw IllegalStateException("OpenRouter API Error: $errorMsg")
        }

        val choices = root.optJSONArray("choices")
        if (choices == null || choices.length() == 0) {
            throw IllegalStateException("OpenRouter returned no choices: ${apiResponse.take(200)}")
        }

        val firstChoice = choices.getJSONObject(0)
        val messageObj = firstChoice.optJSONObject("message")
        val content = messageObj?.optString("content") ?: firstChoice.optString("text", "")
        if (content.isBlank()) {
            throw IllegalStateException("OpenRouter returned empty message content.")
        }

        val jsonText = extractJsonObject(content)
        val json = JSONObject(jsonText)

        return TaskAiAnalysis(
            verdict = json.optString("verdict", "VERIFIED"),
            commentary = json.optString("commentary", "EventMaster confirms task completion!"),
            bonusScore = json.optInt("bonusScore", 100),
            modelName = modelName
        )
    }

    private fun extractJsonObject(content: String): String {
        val start = content.indexOf('{')
        val end = content.lastIndexOf('}')
        require(start >= 0 && end > start) {
            "OpenRouter response did not include a JSON object."
        }
        return content.substring(start, end + 1)
    }
}

// ── Local Fallback ──────────────────────────────────────────────────────

private object LocalEventQuestGenerator {

    private data class ContextRule(
        val keywords: List<String>,
        val dialogue: String,
        val action: String,
        val instructions: String
    )

    private val rules = listOf(
        ContextRule(
            keywords = listOf("iqoo", "z11", "phone", "smartphone"),
            dialogue = "A relic of power hides in plain sight. Seek the iQOO Z11!",
            action = "POINTING",
            instructions = "Find an iQOO Z11 on display and take a picture of its screen showing the home page."
        ),
        ContextRule(
            keywords = listOf("moderator", "host", "organizer", "speaker"),
            dialogue = "The keeper of secrets walks among you. Find them!",
            action = "WHISPERING",
            instructions = "Find the event moderator and ask them for the secret red code. Report it back."
        ),
        ContextRule(
            keywords = listOf("hackathon", "coding", "build", "project"),
            dialogue = "The forge is hot! Show me what you have built!",
            action = "CHALLENGING",
            instructions = "Take a screenshot of your current project running and show it to the nearest judge."
        ),
        ContextRule(
            keywords = listOf("booth", "stall", "sponsor", "partner"),
            dialogue = "Allies hide in merchant stalls. Seek their token!",
            action = "POINTING",
            instructions = "Visit the nearest sponsor booth, collect their sticker, and bring it to the registration desk."
        ),
        ContextRule(
            keywords = listOf("camera", "photo", "selfie", "picture"),
            dialogue = "Capture the moment before it fades, adventurer!",
            action = "CELEBRATING",
            instructions = "Take a group selfie with at least 3 other participants and share it on social media."
        )
    )

    private val genericDialogues = listOf(
        "The quest board glows with unfinished business. Step forward!",
        "Adventurer! The realm needs your skills. Accept this challenge!",
        "A new trial awaits. Prove your worth in the arena of reality!"
    )

    private val genericInstructions = listOf(
        "Find something unique at this event and take a picture of it.",
        "Introduce yourself to someone new and exchange tech stacks.",
        "Find the event schedule board and report the next session topic."
    )

    fun generate(eventContext: String): DynamicQuest {
        val normalized = eventContext.lowercase()
        val matched = rules.firstOrNull { rule ->
            rule.keywords.any { it in normalized }
        }

        return if (matched != null) {
            DynamicQuest(
                dialogue = matched.dialogue,
                npcAction = matched.action,
                triggerQuest = "DYNAMIC_EVENT_TASK",
                questInstructions = matched.instructions
            )
        } else {
            DynamicQuest(
                dialogue = genericDialogues[Random.nextInt(genericDialogues.size)],
                npcAction = "TALKING",
                triggerQuest = "DYNAMIC_EVENT_TASK",
                questInstructions = genericInstructions[Random.nextInt(genericInstructions.size)]
            )
        }
    }
}
