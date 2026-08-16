package com.example.neuralforge.data.openrouter

import android.util.Log
import com.example.neuralforge.domain.game.GamePhase
import com.example.neuralforge.domain.game.Landmark
import com.example.neuralforge.domain.game.NPCCommand
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.random.Random

data class QuestAiContext(
    val phase: GamePhase,
    val playerLandmark: Landmark,
    val npcLandmark: Landmark,
    val discoveredLogo: Boolean,
    val activeSubTasks: List<String>,
    val playerMessage: String
)

interface OpenRouterRepository {
    val modelName: String
    val isConfigured: Boolean

    suspend fun generateNpcCommand(context: QuestAiContext): Result<NPCCommandResponse>

    /**
     * Executes a multimodal vision chat completion sending both image pixels and forensics to OpenRouter.
     */
    suspend fun analyzeImageWithVision(
        imageBase64: String?,
        taskContext: String,
        ocrText: String,
        make: String,
        model: String,
        timestamp: String
    ): Result<TaskAiAnalysis>
}

class DefaultOpenRouterRepository(
    private val api: OpenRouterApi,
    private val apiKey: String,
    private val configuredModel: String = "minimax/minimax-01"
) : OpenRouterRepository {

    override val modelName: String
        get() = com.example.neuralforge.data.state.SharedGameState.selectedModel.value.id

    override val isConfigured: Boolean = apiKey.isNotBlank()

    override suspend fun generateNpcCommand(context: QuestAiContext): Result<NPCCommandResponse> {
        if (!isConfigured) {
            return Result.success(LocalNpcCommandGenerator.generate(context))
        }

        return runCatching {
            Log.i("NeuralForge:OpenRouter", "Requesting NPC Command with model: $modelName...")
            val rawResponse = api.createChatCompletion(buildRequestBody(context))
            OpenRouterResponseParser.parse(rawResponse)
        }.recoverCatching { error ->
            Log.w("NeuralForge:OpenRouter", "AI command generation encountered error (${error.message}). Seamlessly recovering with local NPC generator.", error)
            LocalNpcCommandGenerator.generate(context)
        }
    }

    companion object {
        private const val TAG = "NeuralForge:VisionAI"
        const val VISION_MODEL = "google/gemini-2.5-flash"
    }

    override suspend fun analyzeImageWithVision(
        imageBase64: String?,
        taskContext: String,
        ocrText: String,
        make: String,
        model: String,
        timestamp: String
    ): Result<TaskAiAnalysis> {
        Log.i(TAG, "─── [3/3] OPENROUTER MULTIMODAL VISION AI ───")
        Log.i(TAG, "  • API Endpoint       : https://openrouter.ai/api/v1/chat/completions")
        Log.i(TAG, "  • Vision Model       : $VISION_MODEL")
        Log.i(TAG, "  • Task Context       : \"$taskContext\"")
        Log.i(TAG, "  • Image Attached     : ${!imageBase64.isNullOrBlank()} (Payload size: ${imageBase64?.length ?: 0} chars)")
        Log.i(TAG, "  • Forensics Input    : $make $model @ $timestamp")

        if (!isConfigured) {
            Log.w(TAG, "  ⚠️ OpenRouter API Key not configured. Running in Local Simulation Mode.")
            val isTargetPresent = ocrText.contains("iqoo", ignoreCase = true) ||
                    ocrText.contains("vivo", ignoreCase = true) ||
                    ocrText.contains("logo", ignoreCase = true) ||
                    ocrText.contains("z11", ignoreCase = true)

            val analysis = if (isTargetPresent) {
                TaskAiAnalysis(
                    verdict = "AUTHENTICATED",
                    commentary = "Local Vision Analysis: iQOO marker verified on $make $model. Signal approved!",
                    bonusScore = 120,
                    modelName = "$modelName (Offline)"
                )
            } else {
                TaskAiAnalysis(
                    verdict = "FLAGGED",
                    commentary = "Local Vision Analysis: Target logo not detected in photo. Please aim at the iQOO logo wall.",
                    bonusScore = 0,
                    modelName = "$modelName (Offline)"
                )
            }

            Log.i(TAG, "  • Offline Verdict    : ${analysis.verdict} | Bonus: +${analysis.bonusScore} pts")
            return Result.success(analysis)
        }

        return runCatching {
            val startTime = System.currentTimeMillis()
            val requestBody = buildVisionRequestBody(
                imageBase64 = imageBase64,
                taskContext = taskContext,
                ocrText = ocrText,
                make = make,
                model = model,
                timestamp = timestamp
            )
            val rawResponse = api.createChatCompletion(requestBody)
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

    private fun buildVisionRequestBody(
        imageBase64: String?,
        taskContext: String,
        ocrText: String,
        make: String,
        model: String,
        timestamp: String
    ): RequestBody {
        val systemPrompt = """
            You are ForgeGuide AI, the strict Game Master in a high-tech cyberpunk scavenger hunt.
            Your job is to critically evaluate whether the submitted camera photo matches the quest objective: "$taskContext".

            CRITICAL EVALUATION RULES:
            1. If the photo clearly displays an iQOO logo, iQOO smartphone, vivo/iQOO branding, or digital iQOO display matching the objective, set "verdict" to "AUTHENTICATED", "bonusScore" to 120, and write an exciting in-character praise describing the visual details detected.
            2. If the photo does NOT show an iQOO logo or related device (e.g. shows a random floor, face, keyboard, blank wall, desk, or wrong object), set "verdict" to "FLAGGED", "bonusScore" to 0, and write an in-character explanation stating exactly what is visible in the photo and why it was rejected.

            Return ONLY a valid JSON object matching this schema:
            {
              "verdict": "AUTHENTICATED|FLAGGED",
              "commentary": "1-2 sentence Game Master breakdown of the visual evidence and verdict.",
              "bonusScore": 120
            }
        """.trimIndent()

        val textPrompt = """
            QUEST OBJECTIVE: "$taskContext"
            DETECTED OCR TOKENS: "${ocrText.take(300)}"
            HARDWARE FORENSICS: "$make $model"
            CAPTURE TIMESTAMP: "$timestamp"

            Analyze this live photo submission. Return your vision verification verdict.
        """.trimIndent()

        val userContent = JSONArray()
        userContent.put(JSONObject().put("type", "text").put("text", textPrompt))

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
            .put("model", VISION_MODEL)
            .put("temperature", 0.2)
            .put("max_tokens", 400)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("messages", messages)

        return payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    }

    private fun buildRequestBody(context: QuestAiContext): RequestBody {
        val messages = JSONArray()
            .put(
                JSONObject()
                    .put("role", "system")
                    .put("content", systemPrompt())
            )
            .put(
                JSONObject()
                    .put("role", "user")
                    .put("content", userPrompt(context))
            )

        val payload = JSONObject()
            .put("model", modelName)
            .put("temperature", 0.7)
            .put("max_tokens", 500)
            .put("messages", messages)

        return payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    }

    private fun systemPrompt(): String {
        return """
            You are ForgeGuide, an AI NPC in a 2D Android quest.
            Return only strict JSON. Do not wrap it in markdown.
            The JSON object must match this schema exactly:
            {
              "npcName": "ForgeGuide",
              "speech": "short in-character speech bubble",
              "command": "SAY|MOVE_NPC|MOVE_PLAYER|ADVANCE_PHASE|START_CAMERA|START_VIDEO|ADD_SUBTASKS|GUESS_TECH_TERM",
              "targetLandmark": "ENTRANCE|DESK_BOB|WATER_COOLER|IQOO_LOGO_WALL|CAMERA_MARKER|MASTERCLASS_ZONE|NPC_STAGE|SERVER_RACK|null",
              "nextPhase": "JOIN_OFFICE|FIND_IQOO_LOGO|OPEN_CAMERA|OPEN_ROUTER_UNLOCKED|MASTERCLASS_VIDEO|AI_GUESSING_QUEST|null",
              "guessedTechTerm": "a guessed tech term or null",
              "subTasks": ["0 to 3 tiny quests"],
              "confidence": 0.0
            }
            Keep speech under 140 characters.
        """.trimIndent()
    }

    private fun userPrompt(context: QuestAiContext): String {
        return """
            Current phase: ${context.phase.name}
            Player landmark: ${context.playerLandmark.name}
            NPC landmark: ${context.npcLandmark.name}
            Logo discovered: ${context.discoveredLogo}
            Active sub-tasks: ${context.activeSubTasks.joinToString().ifBlank { "none" }}
            Player message: ${context.playerMessage}

            Quest rules:
            - After camera verification, guide the player to MASTERCLASS_ZONE and nextPhase MASTERCLASS_VIDEO.
            - After the masterclass, run AI_GUESSING_QUEST and guess a tech term from player clues.
            - Use MOVE_NPC or MOVE_PLAYER only when targetLandmark is not null.
            - Use ADD_SUBTASKS or GUESS_TECH_TERM in the final phase.
        """.trimIndent()
    }
}

object OpenRouterResponseParser {
    fun parse(apiResponse: String): NPCCommandResponse {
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

    fun parseContent(content: String): NPCCommandResponse {
        val jsonText = extractJsonObject(content)
        val commandJson = JSONObject(jsonText)

        return NPCCommandResponse(
            npcName = commandJson.optString("npcName", "ForgeGuide"),
            speech = commandJson.optString("speech", "Signal received."),
            command = NPCCommand.fromWire(commandJson.optString("command", "SAY")),
            targetLandmark = Landmark.fromWire(commandJson.optNullableString("targetLandmark")),
            nextPhase = GamePhase.fromWire(commandJson.optNullableString("nextPhase")),
            guessedTechTerm = commandJson.optNullableString("guessedTechTerm"),
            subTasks = commandJson.optStringArray("subTasks"),
            confidence = commandJson.optDouble("confidence", 0.6).toFloat().coerceIn(0f, 1f)
        )
    }

    private fun extractJsonObject(content: String): String {
        val start = content.indexOf('{')
        val end = content.lastIndexOf('}')
        require(start >= 0 && end > start) { "OpenRouter response did not include a JSON object." }
        return content.substring(start, end + 1)
    }
}

private object LocalNpcCommandGenerator {
    private val guessingTasks = listOf(
        "Name one Compose state holder.",
        "Move to the server rack and inspect latency.",
        "Ask the NPC for a one-word architecture clue.",
        "Find the water cooler and explain caching in 8 words.",
        "Return to Bob's desk and summarize the API payload."
    )

    fun generate(context: QuestAiContext): NPCCommandResponse {
        return when (context.phase) {
            GamePhase.OPEN_ROUTER_UNLOCKED -> NPCCommandResponse(
                npcName = "ForgeGuide",
                speech = "Local demo clue: signal verified. Head to the masterclass zone.",
                command = NPCCommand.ADVANCE_PHASE,
                targetLandmark = Landmark.MASTERCLASS_ZONE,
                nextPhase = GamePhase.MASTERCLASS_VIDEO,
                guessedTechTerm = null,
                subTasks = listOf("Watch the tech masterclass feed."),
                confidence = 0.82f
            )

            GamePhase.AI_GUESSING_QUEST -> {
                val term = guessTerm(context.playerMessage)
                NPCCommandResponse(
                    npcName = "ForgeGuide",
                    speech = "I am guessing $term. Take these side quests while I recalibrate.",
                    command = NPCCommand.GUESS_TECH_TERM,
                    targetLandmark = listOf(
                        Landmark.SERVER_RACK,
                        Landmark.WATER_COOLER,
                        Landmark.DESK_BOB
                    ).random(),
                    nextPhase = GamePhase.AI_GUESSING_QUEST,
                    guessedTechTerm = term,
                    subTasks = guessingTasks.shuffled().take(Random.nextInt(1, 4)),
                    confidence = Random.nextDouble(0.58, 0.92).toFloat()
                )
            }

            else -> NPCCommandResponse(
                npcName = "ForgeGuide",
                speech = "Local demo mode is active. Keep exploring the office landmarks.",
                command = NPCCommand.SAY,
                targetLandmark = context.npcLandmark,
                nextPhase = null,
                guessedTechTerm = null,
                subTasks = emptyList(),
                confidence = 0.65f
            )
        }
    }

    private fun guessTerm(message: String): String {
        val normalized = message.lowercase()
        return when {
            "compose" in normalized || "ui" in normalized -> "Jetpack Compose"
            "router" in normalized || "model" in normalized || "llm" in normalized -> "OpenRouter"
            "camera" in normalized || "scan" in normalized -> "CameraX"
            "retrofit" in normalized || "api" in normalized -> "Retrofit"
            "state" in normalized || "flow" in normalized -> "StateFlow"
            else -> listOf("Kotlin", "Neural Network", "Vector Database", "Prompt Engineering").random()
        }
    }
}

private fun JSONObject.optNullableString(name: String): String? {
    if (!has(name) || isNull(name)) return null
    return optString(name).takeUnless { it.isBlank() || it.equals("null", ignoreCase = true) }
}

private fun JSONObject.optStringArray(name: String): List<String> {
    val array = optJSONArray(name) ?: return emptyList()
    return List(array.length()) { index -> array.optString(index) }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(max(0, array.length()))
}
