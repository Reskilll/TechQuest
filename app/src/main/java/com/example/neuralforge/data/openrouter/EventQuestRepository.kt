package com.example.neuralforge.data.openrouter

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

    override val modelName: String
        get() = com.example.neuralforge.data.state.SharedGameState.selectedModel.value.id

    override val isConfigured: Boolean = apiKey.isNotBlank()

    override suspend fun generateDynamicQuest(eventContext: String): Result<DynamicQuest> {
        if (!isConfigured) {
            return Result.success(LocalEventQuestGenerator.generate(eventContext))
        }

        return runCatching {
            val rawResponse = api.createChatCompletion(buildQuestRequestBody(eventContext))
            EventQuestResponseParser.parse(rawResponse)
        }
    }

    override suspend fun analyzeAndVerifyTask(
        imageBase64: String?,
        taskInstructions: String,
        extractedOcrText: String,
        deviceHardware: String,
        timestamp: String
    ): Result<TaskAiAnalysis> {
        if (!isConfigured) {
            return Result.success(
                TaskAiAnalysis(
                    verdict = "VERIFIED",
                    commentary = "Local Simulation: Target verified on $deviceHardware. Well done adventurer!",
                    bonusScore = 100,
                    modelName = "$modelName (Offline)"
                )
            )
        }

        return runCatching {
            val rawResponse = api.createChatCompletion(
                buildVerificationRequestBody(imageBase64, taskInstructions, extractedOcrText, deviceHardware, timestamp)
            )
            EventQuestResponseParser.parseTaskAnalysis(rawResponse, modelName)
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
            .put("response_format", JSONObject().put("type", "json_object"))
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
            Inspect the submitted image pixels, OCR text, and hardware metadata to evaluate task completion.
            
            Return ONLY strict JSON adhering to this schema:
            {
              "verdict": "VERIFIED|AUTHENTICATED|PARTIAL",
              "commentary": "A dramatic 1-2 sentence in-character review acknowledging what was detected in the photo and EXIF metadata.",
              "bonusScore": 100
            }
        """.trimIndent()

        val userPrompt = """
            ASSIGNED TASK: "$taskInstructions"
            EXTRACTED OCR TEXT FROM PHOTO: "${extractedOcrText.take(300)}"
            HARDWARE FORENSICS: "$deviceHardware"
            CAPTURE TIMESTAMP: "$timestamp"
            
            Evaluate this submission and award bonus points (80-150 pts).
        """.trimIndent()

        val userContent = JSONArray()
        userContent.put(JSONObject().put("type", "text").put("text", userPrompt))

        if (!imageBase64.isNullOrBlank()) {
            userContent.put(
                JSONObject()
                    .put("type", "image_url")
                    .put(
                        "image_url",
                        JSONObject().put("url", "data:image/jpeg;base64,$imageBase64")
                    )
            )
        }

        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", userContent))

        val payload = JSONObject()
            .put("model", modelName)
            .put("temperature", 0.7)
            .put("max_tokens", 350)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("messages", messages)

        return payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    }

    private fun questSystemPrompt(eventContext: String): String {
        return """
            You are EventMaster, an autonomous Game Master NPC in a mixed-reality scavenger hunt.
            You speak with dramatic flair and a sense of mystery.

            CURRENT EVENT CONTEXT: "$eventContext"

            Your responsibilities:
            1. Generate a creative, contextual task based on the EVENT CONTEXT provided above.
               - If the context mentions a product (e.g. "iQOO Z11"), create a task involving that product.
               - If the context mentions a person or role (e.g. "Moderator"), create a task involving them.
               - Be specific and creative with the real-world task.
            2. Output a strict JSON response. Do not wrap it in markdown.

            JSON Schema (follow exactly):
            {
              "dialogue": "A short, in-character line challenging the player (under 140 chars)",
              "npc_action": "TALKING|POINTING|CELEBRATING|WHISPERING|CHALLENGING",
              "trigger_quest": "DYNAMIC_EVENT_TASK",
              "quest_instructions": "The specific real-world task for the player"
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
        val content = root
            .getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .getString("content")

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
        val content = root
            .getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .getString("content")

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
