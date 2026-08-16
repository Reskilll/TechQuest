# OpenRouter Integration & Mock System Analysis

This document provides a comprehensive technical analysis of how **OpenRouter** is integrated, structured, and queried within the NeuralForge codebase, along with a detailed breakdown of the local mock/fallback systems.

---

## 1. Architectural Layout

The OpenRouter integration is decoupled into standard clean architecture layers:

```
                  ┌───────────────────────────────┐
                  │           UI Layer            │
                  │   QuestRoute & EventRoute     │
                  └───────────────┬───────────────┘
                                  ▼
                  ┌───────────────────────────────┐
                  │        ViewModel Layer        │
                  │ QuestVM & EventGameViewModel  │
                  └───────────────┬───────────────┘
                                  ▼
                  ┌───────────────────────────────┐
                  │       Repository Layer        │
                  │ OpenRouterRepo & EventQuestRepo│
                  └───────────────┬───────────────┘
                                  ▼
                  ┌───────────────────────────────┐
                  │       Network Interface       │
                  │  OpenRouterApi & HTTP Client  │
                  └───────────────────────────────┘
```

---

## 2. API Client & HTTP Configuration

### Connection Setup
* **Location:** [`OpenRouterServiceFactory.kt`](file:///Users/yashdaga/Downloads/NeuralForge2/app/src/main/java/com/example/neuralforge/data/openrouter/OpenRouterServiceFactory.kt)
* **Base URL:** `https://openrouter.ai/api/v1/`
* **HTTP Client (`OkHttpClient`):**
  * **Connect Timeout:** 20 seconds
  * **Read Timeout:** 30 seconds
  * **Headers Configured:**
    * `Accept`: `application/json`
    * `X-Title`: `NeuralForge Quest` (displays the app name in your OpenRouter analytics console)
    * `Authorization`: `Bearer <API_KEY>` (injected dynamically via compiled Gradle settings)
  * **Logging Interceptor:** `HttpLoggingInterceptor` (logs endpoint activity using `HttpLoggingInterceptor.Level.BASIC` on debug builds, disabled on release builds).

### Retrofit Service
* **Location:** [`OpenRouterApi.kt`](file:///Users/yashdaga/Downloads/NeuralForge2/app/src/main/java/com/example/neuralforge/data/openrouter/OpenRouterApi.kt)
* **Endpoint:** `POST chat/completions`
* **Payload:** Uses `Retrofit` with `ScalarsConverterFactory` to accept a JSON-string request body and return the raw JSON string response for manual extraction.

---

## 3. Supported & Configured OpenRouter Models

The default model is configured at the Gradle level in [`build.gradle.kts`](file:///Users/yashdaga/Downloads/NeuralForge2/app/build.gradle.kts) and can be overridden dynamically at build time using the `OPENROUTER_MODEL` variable in `local.properties`.

The application is optimized for the following OpenRouter model options, categorized by performance:

### 🏆 Champion (Default)
* **`minimax/minimax-01` (MiniMax M3):** Selected as the primary champion model due to its high instruction-following quality, strict JSON generation reliability, and excellent cost-to-performance ratio for dynamic dialog generation.

### ⭐ Recommended Models
* **`deepseek/deepseek-chat` (DeepSeek V4 Pro):** Optimized for low latency and smart reasoning capabilities.
* **`deepseek/deepseek-chat-v4-flash` (DeepSeek V4 Flash):** Ideal for rapid, ultra-fast dialogue turns during real-time game updates.
* **`deepseek/mimo-v2.5-pro` (MiMo V2.5 Pro):** Flagship agentic model tailored for complex quest structuring.
* **`qwen/qwen-max` (Qwen 3.7 Max):** Highly robust model for strong logical reasoning and complex game-master instructions.

### 🔄 Alternative Models
* **`deepseek/mimo-v2.5` (MiMo V2.5):** A lighter version of the agentic model with fast processing times.
* **`laguna/laguna-m1` (Laguna M1):** General-purpose option.
* **`owl/owl-alpha` (OWL Alpha):** General-purpose alternative.

### 💡 Standard fallback options
* `google/gemini-2.5-flash`
* `anthropic/claude-sonnet-4`
* `openai/gpt-4o-mini`

---

## 4. Usage Spotlights (The Two Game Masters)

The codebase splits the LLM query logic between two distinct files representing two different AI NPCs. Both enforce strict JSON outputs via the payload configuration: `.put("response_format", JSONObject().put("type", "json_object"))`.

### Spot A: ForgeGuide NPC (Structured 2D Quest)
* **Location:** [`OpenRouterRepository.kt`](file:///Users/yashdaga/Downloads/NeuralForge2/app/src/main/java/com/example/neuralforge/data/openrouter/OpenRouterRepository.kt)
* **API Payload Setup:**
  ```json
  {
    "model": "minimax/minimax-01",
    "temperature": 0.7,
    "max_tokens": 500,
    "response_format": { "type": "json_object" },
    "messages": [
      { "role": "system", "content": "..." },
      { "role": "user", "content": "..." }
    ]
  }
  ```
* **System Prompt Constraints:**
  * Must answer only in valid JSON conforming to a strict schema.
  * Must stay in character as **ForgeGuide** (under 140 character limit for speech bubbles).
  * Must command navigation and milestones (e.g. `SAY`, `MOVE_NPC`, `ADVANCE_PHASE`).
  * Enforced JSON schema:
    ```json
    {
      "npcName": "ForgeGuide",
      "speech": "speech text",
      "command": "SAY|MOVE_NPC|MOVE_PLAYER|ADVANCE_PHASE|START_CAMERA|START_VIDEO|ADD_SUBTASKS|GUESS_TECH_TERM",
      "targetLandmark": "ENTRANCE|DESK_BOB|WATER_COOLER|IQOO_LOGO_WALL|CAMERA_MARKER|MASTERCLASS_ZONE|NPC_STAGE|SERVER_RACK|null",
      "nextPhase": "JOIN_OFFICE|FIND_IQOO_LOGO|OPEN_CAMERA|OPEN_ROUTER_UNLOCKED|MASTERCLASS_VIDEO|AI_GUESSING_QUEST|null",
      "guessedTechTerm": "guessed term or null",
      "subTasks": ["list of strings"],
      "confidence": 0.6
    }
    ```
* **Response Processing:**
  * Uses `OpenRouterResponseParser` to strip raw markdown blocks (if any) and parse the JSON string, mapping fields back into the Kotlin data class `NPCCommandResponse`.

---

### Spot B: EventMaster NPC (Dynamic Scavenger Hunt)
* **Location:** [`EventQuestRepository.kt`](file:///Users/yashdaga/Downloads/NeuralForge2/app/src/main/java/com/example/neuralforge/data/openrouter/EventQuestRepository.kt)
* **Prompt Integration:**
  Injects the free-text `eventContext` input directly into the system instructions:
  ```
  CURRENT EVENT CONTEXT: "$eventContext"
  ```
* **System Prompt Constraints:**
  * Must assume the persona of **EventMaster** (mysterious, dramatic).
  * Must construct a real-world task derived directly from the provided event context parameters.
  * Enforced JSON schema:
    ```json
    {
      "dialogue": "Challenge line (under 140 characters)",
      "npc_action": "TALKING|POINTING|CELEBRATING|WHISPERING|CHALLENGING",
      "trigger_quest": "DYNAMIC_EVENT_TASK",
      "quest_instructions": "Real-world scavenger task details"
    }
    ```
* **Response Processing:**
  * Maps response choices to the `DynamicQuest` domain model, verifying fields like `dialogue` and `questInstructions`.

---

### Spot C: Multimodal Vision Task & Image Verification (Zero-Trust Live Capture)
* **Location:** [`OpenRouterRepository.kt`](file:///Users/yashdaga/Downloads/NeuralForge2/app/src/main/java/com/example/neuralforge/data/openrouter/OpenRouterRepository.kt) & [`EventQuestRepository.kt`](file:///Users/yashdaga/Downloads/NeuralForge2/app/src/main/java/com/example/neuralforge/data/openrouter/EventQuestRepository.kt)
* **Image Processing (`ImageEncoder.kt`):**
  * Reads the live `FileProvider` camera capture URI.
  * Downsamples the image to a maximum dimension of 1024px to preserve high fidelity while keeping latency under 1.5s.
  * Encodes to standard Base64 JPEG data URL (`data:image/jpeg;base64,...`).
* **Multimodal Vision Request Payload:**
  ```json
  {
    "model": "google/gemini-2.0-flash-001",
    "temperature": 0.7,
    "max_tokens": 400,
    "response_format": { "type": "json_object" },
    "messages": [
      {
        "role": "system",
        "content": "You are the AI Game Master evaluating physical scavenger hunt submissions..."
      },
      {
        "role": "user",
        "content": [
          { "type": "text", "text": "QUEST OBJECTIVE: ... OCR TOKENS: ... EXIF: ..." },
          { "type": "image_url", "image_url": { "url": "data:image/jpeg;base64,..." } }
        ]
      }
    ]
  }
  ```
* **Verification Response Schema:**
  ```json
  {
    "verdict": "AUTHENTICATED|VERIFIED|FLAGGED",
    "commentary": "Dramatic Game Master breakdown describing visual features and confirming physical authenticity.",
    "bonusScore": 120
  }
  ```
* **UI Integration:**
  * Injects the live model identifier and AI commentary directly into the on-screen **Verification Report Card** (`3. OpenRouter AI Game Master`) and syncs awarded points to the live **Leaderboard**.

---

## 4. Local Mock & Fallback Systems

To ensure robust performance when offline, when the server is unreachable, or when testing without configuration keys, the repository layer checks:
```kotlin
override val isConfigured: Boolean = apiKey.isNotBlank()
```
If `isConfigured` is `false`, it intercepts queries and immediately redirects execution to local keyword generators.

### ForgeGuide Local Mock (`LocalNpcCommandGenerator`)
When in local demo mode, ForgeGuide mimics game progress by reading the player's active state:
1. **Logo Verification Phase (`OPEN_ROUTER_UNLOCKED`):**
   * Automatically triggers a phase transition.
   * Returns a local clue directing the player to the next zone (`MASTERCLASS_ZONE`).
2. **Guessing Phase (`AI_GUESSING_QUEST`):**
   * Uses a keyword parser to check the incoming player chat context:
     * *Matches:* `"compose"` or `"ui"` ➔ Guesses **"Jetpack Compose"**
     * *Matches:* `"router"`, `"model"`, or `"llm"` ➔ Guesses **"OpenRouter"**
     * *Matches:* `"camera"` or `"scan"` ➔ Guesses **"CameraX"**
     * *Matches:* `"retrofit"` or `"api"` ➔ Guesses **"Retrofit"**
     * *Matches:* `"state"` or `"flow"` ➔ Guesses **"StateFlow"**
     * *No Matches:* Selects a random technology term (e.g. `"Vector Database"`, `"Prompt Engineering"`).
   * Randomly assigns 1 to 3 side quests from a static pool:
     * *"Name one Compose state holder."*
     * *"Move to the server rack and inspect latency."*
     * *"Find the water cooler and explain caching in 8 words."*
     * *"Return to Bob's desk and summarize the API payload."*

---

### EventMaster Local Mock (`LocalEventQuestGenerator`)
Matches keywords inside the organizer's free-text event descriptions to output themed quests:

| Trigger Keywords | NPC Action | Local Dialogue | Generated Task Instructions |
|---|---|---|---|
| `iqoo`, `z11`, `phone`, `smartphone` | `POINTING` | "A relic of power hides in plain sight. Seek the iQOO Z11!" | "Find an iQOO Z11 on display and take a picture of its screen showing the home page." |
| `moderator`, `host`, `organizer`, `speaker` | `WHISPERING` | "The keeper of secrets walks among you. Find them!" | "Find the event moderator and ask them for the secret red code. Report it back." |
| `hackathon`, `coding`, `build`, `project` | `CHALLENGING` | "The forge is hot! Show me what you have built!" | "Take a screenshot of your current project running and show it to the nearest judge." |
| `booth`, `stall`, `sponsor`, `partner` | `POINTING` | "Allies hide in merchant stalls. Seek their token!" | "Visit the nearest sponsor booth, collect their sticker, and bring it to the registration desk." |
| `camera`, `photo`, `selfie`, `picture` | `CELEBRATING` | "Capture the moment before it fades, adventurer!" | "Take a group selfie with at least 3 other participants and share it on social media." |

#### Generic Fallback (No keywords matched)
If none of the above keywords are found in the event description, the mock system draws randomly from these lists:
* **Dialogues:**
  * *"The quest board glows with unfinished business. Step forward!"*
  * *"Adventurer! The realm needs your skills. Accept this challenge!"*
  * *"A new trial awaits. Prove your worth in the arena of reality!"*
* **Instructions:**
  * *"Find something unique at this event and take a picture of it."*
  * *"Introduce yourself to someone new and exchange tech stacks."*
  * *"Find the event schedule board and report the next session topic."*
