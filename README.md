# 🚀 TechQuest — Team Submission

<<<<<<< HEAD
=======
> **Fork this repo → build your app on your fork → open a Pull Request back to `Reskilll/TechQuest`.**
> Your Pull Request is your official submission. Fill in this README as you go.

---

>>>>>>> 9658782956828a9ebd2429839e51c87ec5500129
## 👥 Team

| | |
|---|---|
<<<<<<< HEAD
| **Team name** | Agent X |
| **Members** | Soha, Kaif, Harshitha |
| **City / Venue** | Hyderabad |
=======
| **Team name** | _e.g. Team Nova_ |
| **Members** | _Name 1, Name 2, Name 3_ |
| **City / Venue** | _Pune / Hyderabad / Bengaluru / Chennai_ |
>>>>>>> 9658782956828a9ebd2429839e51c87ec5500129

---

## 🎯 App

| | |
|---|---|
<<<<<<< HEAD
| **App name** | PhoneMate |
| **Theme** | Utility app |
| **One-liner** | A context-aware AI assistant that uses real-time battery, storage, and app usage data to accurately troubleshoot your Android device. |

### What we built
PhoneMate is an intelligent device health assistant that stops AI hallucination in its tracks. Instead of offering generic support advice, it hooks directly into Android's native hardware APIs (`UsageStatsManager`, `BatteryManager`, and `StatFs`). When you ask why your phone is draining battery or running out of space, PhoneMate cross-references your **real-time system metrics** with a built-in device manual. It then delivers an honest, data-backed answer alongside dynamic, inline charts—strictly refusing to guess or invent numbers it doesn't have.

### How the AI is used
- **Model:** `meta-llama/llama-3.1-8b-instruct` (via OpenRouter)
- **What the AI does:** Interprets user troubleshooting queries, analyzes injected real-time hardware telemetry (battery %, charging state, storage limits, and precise app foreground times), and provides grounded, highly-specific support advice.
- **AI pattern:** Chat · Extract · Summarise (Strict Grounding Pattern)
=======
| **App name** | _Your app name_ |
| **Theme** | _Pick one:_ Simple game · Utility app · Productivity · Fun & social · Learning tool · Creative tool |
| **One-liner** | _What your app does, in one sentence._ |

### What we built
_A short paragraph: what the app does and who it's for._

### How the AI is used
- **Model:** _e.g. `openai/gpt-4o-mini` (via OpenRouter)_
- **What the AI does:** _e.g. generates quiz questions from a topic the user types._
- **AI pattern:** _Chat · Summarise · Classify · Generate · Extract · Vision_
>>>>>>> 9658782956828a9ebd2429839e51c87ec5500129

---

## ▶️ How to run it

```bash
<<<<<<< HEAD
# 1. Clone the repository
git clone https://github.com/<your-username>/TechQuest.git
cd TechQuest

# 2. Open the project in Android Studio
#    (Let Gradle finish syncing before you attempt to Run)
=======
# 1. Clone (your fork)
git clone https://github.com/<your-username>/TechQuest.git
cd TechQuest

# 2. Add your OpenRouter key as described below, then open in Android Studio
#    (let Gradle finish syncing before you Run)
>>>>>>> 9658782956828a9ebd2429839e51c87ec5500129
```

**OpenRouter setup**
- Base URL: `https://openrouter.ai/api/v1`
<<<<<<< HEAD
- Model: `meta-llama/llama-3.1-8b-instruct`
- API key: Create a `local.properties` file in the root directory (if it doesn't exist) and add your key as an environment variable to keep it secure. *(Note: During local hacking, it might be in `NetworkConfig.kt`, but ensure it is removed before public commit!)*
=======
- Model: `_your model_`
- API key: stored as _e.g. a `local.properties` value / environment variable_ — **never committed** (see below).
>>>>>>> 9658782956828a9ebd2429839e51c87ec5500129

**Build the APK**
- Android Studio → `Build → Build Bundle(s)/APK(s) → Build APK(s)`
- Output: `app/build/outputs/apk/debug/app-debug.apk`

---

## 📱 Demo

<<<<<<< HEAD
- **APK:** [phonemate.apk](phonemate.apk)
=======
- **APK:** _link or `app-debug.apk` in the repo_
- **Screen recording:** _link to a short video of the app running on the iQOO_
- **Screenshots:** _optional_
>>>>>>> 9658782956828a9ebd2429839e51c87ec5500129

---

## 🧰 Tech stack
<<<<<<< HEAD
- **Android UI:** Jetpack Compose (Kotlin)
- **Architecture:** MVVM (Model-View-ViewModel)
- **LLM Integration:** Retrofit & OkHttp (Network Layer)
- **AI API:** OpenRouter API (Llama 3.1 8B)
- **Native Android APIs:** `UsageStatsManager`, `AppOpsManager`, `BatteryManager`, `StatFs`
=======
- Android (Kotlin / Java) · Android Studio
- OpenRouter API (LLM)
- _anything else you used_
>>>>>>> 9658782956828a9ebd2429839e51c87ec5500129

---

## ✅ Submission checklist
<<<<<<< HEAD
- [x] This README is filled in (team, theme, how to run)
- [x] The API key is **NOT** in the repo (see `.gitignore` below)
- [x] Final code pushed to **your fork**
=======
- [ ] This README is filled in (team, theme, how to run)
- [ ] The API key is **NOT** in the repo (see `.gitignore` below)
- [ ] Final code pushed to **your fork**
>>>>>>> 9658782956828a9ebd2429839e51c87ec5500129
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
