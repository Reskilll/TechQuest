# 🚀 TechQuest — Team Submission

## 👥 Team

| | |
|---|---|
| **Team name** | Agent X |
| **Members** | Soha, Kaif, Harshitha |
| **City / Venue** | Hyderabad |

---

## 🎯 App

| | |
|---|---|
| **App name** | PhoneMate |
| **Theme** | Utility app |
| **One-liner** | A context-aware AI assistant that uses real-time battery, storage, and app usage data to accurately troubleshoot your Android device. |

### What we built
PhoneMate is an intelligent device health assistant that stops AI hallucination in its tracks. Instead of offering generic support advice, it hooks directly into Android's native hardware APIs (`UsageStatsManager`, `BatteryManager`, and `StatFs`). When you ask why your phone is draining battery or running out of space, PhoneMate cross-references your **real-time system metrics** with a built-in device manual. It then delivers an honest, data-backed answer alongside dynamic, inline charts—strictly refusing to guess or invent numbers it doesn't have.

### How the AI is used
- **Model:** `meta-llama/llama-3.1-8b-instruct` (via OpenRouter)
- **What the AI does:** Interprets user troubleshooting queries, analyzes injected real-time hardware telemetry (battery %, charging state, storage limits, and precise app foreground times), and provides grounded, highly-specific support advice.
- **AI pattern:** Chat · Extract · Summarise (Strict Grounding Pattern)

---

## ▶️ How to run it

```bash
# 1. Clone the repository
git clone https://github.com/sohakousar/TechQuest.git
cd TechQuest

# 2. Open the project in Android Studio
#    (Let Gradle finish syncing before you attempt to Run)
```

**OpenRouter setup**
- Base URL: `https://openrouter.ai/api/v1`
- Model: `meta-llama/llama-3.1-8b-instruct`
- API key: Create a `local.properties` file in the root directory (if it doesn't exist) and add your key as an environment variable to keep it secure. 
  
  **For the NetworkConfig:** Copy `app/src/main/java/com/example/phonemate/network/NetworkConfig.kt.template` to `NetworkConfig.kt` and paste your API key inside. Do NOT commit your real key!

**Build the APK**
- Android Studio → `Build → Build Bundle(s)/APK(s) → Build APK(s)`
- Output: `app/build/outputs/apk/debug/app-debug.apk`

---

## 📱 Demo

- **APK:** [phonemate.apk](phonemate.apk)

---

## 🧰 Tech stack
- **Android UI:** Jetpack Compose (Kotlin)
- **Architecture:** MVVM (Model-View-ViewModel)
- **LLM Integration:** Retrofit & OkHttp (Network Layer)
- **AI API:** OpenRouter API (Llama 3.1 8B)
- **Native Android APIs:** `UsageStatsManager`, `AppOpsManager`, `BatteryManager`, `StatFs`

---

## ✅ Submission checklist
- [x] This README is filled in (team, theme, how to run)
- [x] The API key is **NOT** in the repo (see `.gitignore` below)
- [x] Final code pushed to **your fork**
- [ ] APK and/or a screen recording added or linked
- [ ] **Pull Request opened** from your fork → `Reskilll/TechQuest` **before the deadline**
- [ ] PR title = your **team name**

---

<!-- 🔒 Keep your key out of the repo. Add these lines to a .gitignore file:

local.properties
*.apk
.env
*.keystore

-->

<sub>Built at **TechQuest · AI Tech Workshop** — iQOO Connect × Reskilll.</sub>
