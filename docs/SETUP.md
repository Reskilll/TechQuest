# NeuralForge – Setup Guide

## Prerequisites

| Requirement | Version |
|---|---|
| Android Studio | Ladybug (2024.2.1) or later |
| JDK | 11+ (bundled with Android Studio) |
| Android SDK | API 35 (compileSdk) / API 26 (minSdk) |
| Kotlin | 2.1.0 |
| Device / Emulator | Android 8.0+ (API 26) |

---

## 1. Clone the Project

```bash
git clone <your-repo-url>
cd NeuralForge2
```

---

## 2. Configure API Keys

The app uses **OpenRouter** to power its AI NPCs (ForgeGuide and EventMaster).

### Option A: Copy the sample (recommended)

```bash
# From the project root:
cp .env.sample local.properties
```

Then open `local.properties` and replace the placeholder values:

```properties
# Your actual OpenRouter key
OPENROUTER_API_KEY=sk-or-v1-xxxxxxxxxxxxxxxxxxxxxxxx

# Model to use (default is fine for most cases)
OPENROUTER_MODEL=google/gemini-2.5-flash

# Android SDK path (usually already present from Android Studio)
sdk.dir=/Users/<you>/Library/Android/sdk
```

### Option B: Add keys directly to local.properties

If `local.properties` already exists (Android Studio creates it), just append:

```properties
OPENROUTER_API_KEY=sk-or-v1-xxxxxxxxxxxxxxxxxxxxxxxx
OPENROUTER_MODEL=google/gemini-2.5-flash
```

### Getting an OpenRouter API Key

1. Go to [openrouter.ai](https://openrouter.ai)
2. Sign up / log in
3. Navigate to **Keys** → [openrouter.ai/keys](https://openrouter.ai/keys)
4. Click **Create Key**
5. Copy the key (starts with `sk-or-v1-...`)

> **Note:** If you leave `OPENROUTER_API_KEY` blank, the app runs in **local demo mode** — both NPCs generate responses offline using keyword-matching logic. No network calls are made.

---

## 3. Build & Run

### From Android Studio

1. Open the project folder in Android Studio
2. Wait for Gradle sync to complete
3. Select a device/emulator from the toolbar
4. Click **Run ▶**

### From the command line

```bash
# Debug build
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug

# Run tests
./gradlew test
```

---

## 4. Available OpenRouter Models

Browse all models at [openrouter.ai/models](https://openrouter.ai/models). Here are our ranked picks:

### 🏆 Champion

| Model | Speed | Quality | Cost |
|---|---|---|---|
| `minimax/minimax-01` – **MiniMax M3** | Medium | ★★★★★ | $$ |

### ⭐ Recommended

| Model | Speed | Quality | Cost |
|---|---|---|---|
| `deepseek/deepseek-chat` – **DeepSeek V4 Pro** | ⚡ Fast | ★★★★★ | $ |
| `deepseek/deepseek-chat-v4-flash` – **DeepSeek V4 Flash** | ⚡⚡ Ultra | ★★★★☆ | $ |
| `deepseek/mimo-v2.5-pro` – **MiMo V2.5 Pro** | ⚡ Fast | ★★★★★ | $$ |
| `qwen/qwen-max` – **Qwen 3.7 Max** | Medium | ★★★★☆ | $$ |

### 🔄 Alternatives

| Model | Speed | Quality | Cost |
|---|---|---|---|
| `deepseek/mimo-v2.5` – **MiMo V2.5** | ⚡ Fast | ★★★★☆ | $ |
| `laguna/laguna-m1` – **Laguna M1** | Medium | ★★★★☆ | $$ |
| `owl/owl-alpha` – **OWL Alpha** | Medium | ★★★★☆ | $$ |

### 💡 Also Works

| Model | Speed | Quality | Cost |
|---|---|---|---|
| `google/gemini-2.5-flash` | ⚡ Fast | ★★★★☆ | $ |
| `google/gemini-2.5-pro` | Medium | ★★★★★ | $$ |
| `anthropic/claude-sonnet-4` | Medium | ★★★★★ | $$$ |
| `openai/gpt-4o-mini` | ⚡ Fast | ★★★☆☆ | $ |

Change the model by editing `OPENROUTER_MODEL` in `local.properties`.

---

## 5. Project Structure Quick Reference

```
NeuralForge2/
├── app/src/main/java/com/example/neuralforge/
│   ├── MainActivity.kt              ← App entry + navigation
│   ├── data/openrouter/             ← API layer (Retrofit + OpenRouter)
│   │   ├── OpenRouterApi.kt         ← Retrofit interface
│   │   ├── OpenRouterServiceFactory.kt ← DI factory
│   │   ├── OpenRouterRepository.kt  ← ForgeGuide AI logic
│   │   ├── EventQuestRepository.kt  ← EventMaster AI logic
│   │   └── NPCCommandResponse.kt   ← Response model
│   ├── domain/game/                 ← Domain models
│   │   ├── GamePhase.kt             ← Quest phases enum
│   │   ├── Landmark.kt             ← Map landmarks
│   │   ├── QuestModels.kt          ← ForgeGuide models
│   │   └── EventQuestModels.kt     ← EventMaster models
│   └── ui/
│       ├── quest/                   ← ForgeGuide quest screen
│       ├── eventgame/               ← EventMaster event screen
│       ├── components/              ← Shared UI components
│       └── theme/                   ← Colors, typography
├── .env.sample                      ← Environment template
├── docs/                            ← Documentation
└── local.properties                 ← Your secrets (git-ignored)
```

---

## Troubleshooting

| Problem | Solution |
|---|---|
| "LOCAL DEMO" badge in app | Add your `OPENROUTER_API_KEY` to `local.properties` and rebuild |
| Build fails with "sdk.dir" error | Ensure `local.properties` has the correct `sdk.dir` path |
| API calls return errors | Check your key at [openrouter.ai/keys](https://openrouter.ai/keys), ensure it has credits |
| Camera doesn't open | Grant camera permission in device Settings → Apps → NeuralForge |
| Gradle sync fails | Run `./gradlew --stop` then re-sync, or update Android Studio |
