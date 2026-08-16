# NeuralForge – Feature Catalog

A complete inventory of all features in the NeuralForge Android app.

---

## 🎮 Game Modes

### 1. ForgeGuide Quest (Quest Tab)

The original structured quest flow set in a 2D pixel-art office environment.

| Aspect | Details |
|---|---|
| **NPC** | ForgeGuide (Amber/Cyan accent) |
| **Style** | Phase-based, linear progression |
| **Map** | Top-down pixel-art office with 8 landmarks |
| **Input** | Text + voice (speech recognition) |
| **AI Role** | Responds with structured commands (move, advance phase, guess, etc.) |

**Quest Phases:**

| # | Phase | Mission |
|---|---|---|
| 1 | Join Office | Spawn and meet ForgeGuide at Bob's desk |
| 2 | Find iQOO Logo | Explore the map to find the hidden iQOO logo wall |
| 3 | Open Camera | Scan the physical iQOO logo with the device camera |
| 4 | OpenRouter Unlocked | Send context to the AI NPC for the next clue |
| 5 | Masterclass Video | Watch an embedded tech masterclass on YouTube |
| 6 | AI Guessing Quest | Give text/voice clues while the NPC guesses tech terms |

---

### 2. EventMaster Event Game (Event Game Tab)

A dynamic scavenger hunt system for live events, powered by AI.

| Aspect | Details |
|---|---|
| **NPC** | EventMaster (Magenta/Electric Blue accent) |
| **Style** | Free-form, context-driven |
| **Map** | None — tasks are real-world |
| **Input** | Free-text event context |
| **AI Role** | Generates real-world tasks based on event context |

**Key Features:**
- Free-text event context input (describe your event)
- AI-generated quests with dramatic NPC dialogue
- Quest history tracking
- Camera integration for task completion
- Works offline with keyword-based fallback

See [EVENT_QUEST_FEATURE.md](./EVENT_QUEST_FEATURE.md) for detailed documentation.

---

## 🗺️ 2D Pixel-Art Map

An interactive top-down office map used in the Quest tab.

| Feature | Details |
|---|---|
| **Rendering** | Compose Canvas with pixel-art sprites |
| **Animation** | Smooth position interpolation (`Animatable`) |
| **Interaction** | Tap-to-move (nearest landmark detection) |
| **Landmarks** | 8 locations (Entrance, Desk Bob, Water Cooler, iQOO Logo Wall, Camera Marker, Masterclass Zone, NPC Stage, Server Rack) |
| **Speech Bubbles** | Real-time NPC and player speech overlays |
| **Sprites** | Pixel-art characters with body/accent colors |

---

## 📷 Camera & Logo Scanning

| Feature | Details |
|---|---|
| **Intent** | `MediaStore.ACTION_IMAGE_CAPTURE` |
| **Use in Quest** | Verifying the physical iQOO logo scan |
| **Use in Event Game** | Completing real-world tasks |
| **Fallback** | Error message if no camera app is available |
| **Permission** | `CAMERA` permission in manifest |

---

## 🎤 Voice Input

| Feature | Details |
|---|---|
| **Engine** | Android Speech Recognition (`RecognizerIntent`) |
| **Use** | AI Guessing Quest phase — voice tech clues to ForgeGuide |
| **Fallback** | Error message if speech recognition is unavailable |
| **Permission** | `RECORD_AUDIO` permission in manifest |

---

## 🎬 Masterclass Video

| Feature | Details |
|---|---|
| **Player** | Embedded `WebView` with YouTube iframe |
| **URL** | Configurable YouTube embed URL |
| **Options** | In-app playback + external YouTube app |
| **Progression** | "Complete" button advances to the next phase |

---

## 🤖 AI Tech Term Guessing

The final phase of the ForgeGuide quest where the NPC guesses tech terms.

| Feature | Details |
|---|---|
| **Input** | Text field + voice button |
| **AI Behavior** | Receives clues → returns guessed term + sub-tasks |
| **Sub-tasks** | Up to 3 mini-quests assigned alongside the guess |
| **Confidence** | AI returns a confidence score (0.0 – 1.0) |

---

## 🔌 OpenRouter Integration

Both NPCs (ForgeGuide and EventMaster) are powered by the same OpenRouter backend.

| Feature | Details |
|---|---|
| **API** | OpenRouter Chat Completions (`/api/v1/chat/completions`) |
| **Client** | OkHttp + Retrofit with scalars converter |
| **Auth** | Bearer token from `OPENROUTER_API_KEY` |
| **Model** | Configurable via `OPENROUTER_MODEL` |
| **Response Format** | `json_object` mode enforced |
| **Fallback** | Full local demo mode when API key is missing |

### Supported Models

| Tier | Model | Recommended For |
|---|---|---|
| 🏆 Champion | `minimax/minimax-01` – MiniMax M3 | Default — top overall quality |
| ⭐ Recommended | `deepseek/deepseek-chat` – DeepSeek V4 Pro | Fast & smart |
| ⭐ Recommended | `deepseek/deepseek-chat-v4-flash` – DeepSeek V4 Flash | Ultra-fast, budget |
| ⭐ Recommended | `deepseek/mimo-v2.5-pro` – MiMo V2.5 Pro | Agentic flagship |
| ⭐ Recommended | `qwen/qwen-max` – Qwen 3.7 Max | Strong reasoning |
| 🔄 Alternative | `deepseek/mimo-v2.5` – MiMo V2.5 | Lighter agentic model |
| 🔄 Alternative | `laguna/laguna-m1` – Laguna M1 | General purpose |
| 🔄 Alternative | `owl/owl-alpha` – OWL Alpha | General purpose |
| 💡 Also Works | `google/gemini-2.5-flash` | Fast, cost-effective |
| 💡 Also Works | `anthropic/claude-sonnet-4` | Best instruction following |
| 💡 Also Works | `openai/gpt-4o-mini` | Budget OpenAI option |

---

## 🧭 Navigation

| Feature | Details |
|---|---|
| **Framework** | Jetpack Navigation Compose |
| **Pattern** | Bottom navigation bar with 2 tabs |
| **Tabs** | Quest (⚡) and Event Game (⚔) |
| **State** | Back stack saved/restored per tab |
| **Default** | Quest tab is the start destination |

---

## 🎨 Design System

| Element | Value |
|---|---|
| **Background** | `#050505` (Black900) with grid overlay |
| **ForgeGuide Colors** | Amber (`#FFBF00`) + Cyan (`#00FFFF`) |
| **EventMaster Colors** | Magenta (`#FF00FF`) + Electric Blue (`#007FFF`) |
| **Accent** | Neon Green (`#39FF14`) for buttons + progress |
| **Panels** | Semi-transparent `Black800` with 1px borders |
| **Typography** | Material 3 defaults |
| **Shape** | 4dp rounded corners |

---

## 📋 Permissions

| Permission | Required | Used By |
|---|---|---|
| `INTERNET` | Yes | OpenRouter API calls |
| `CAMERA` | No (optional) | Logo scanning, task completion |
| `RECORD_AUDIO` | No (optional) | Voice input for tech clues |
