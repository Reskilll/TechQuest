# 🚀 TechQuest — Team Submission

> **Fork this repo → build your app on your fork → open a Pull Request back to `Reskilll/TechQuest`.**
> Your Pull Request is your official submission. Fill in this README as you go.

---

## 👥 Team

| | |
|---|---|
| **Team name** | AuraTry Team |
| **Members** | Ayush |
| **City / Venue** | Remote |

---

## 🎯 App

| | |
|---|---|
| **App name** | AuraTry AR |
| **Theme** | Fun & social |
| **One-liner** | A live digital AR try-on experience with an AI stylist commentary. |

### What we built
AuraTry AR is a native Android application that provides a live digital try-on experience on stage. It overlays AR clothing on the user's camera feed and calls an AI model to generate a funny stylist pitch when an outfit is selected, which is then spoken out loud using Text-To-Speech alongside haptic feedback.

### How the AI is used
- **Model:** `minimax/minimax-m3` (via OpenRouter)
- **What the AI does:** Acts as an energetic, funny AI fashion stylist at a live tech hackathon to generate a 1-sentence hilarious pitch under 12 words for the selected outfit.
- **AI pattern:** Generate

---

## ▶️ How to run it

```bash
# 1. Clone (your fork)
git clone https://github.com/<your-username>/TechQuest.git
cd TechQuest

# 2. Add your OpenRouter key as described below, then open in Android Studio
#    (let Gradle finish syncing before you Run)
```

**OpenRouter setup**
- Base URL: `https://openrouter.ai/api/v1`
- Model: `_your model_`
- API key: stored as _e.g. a `local.properties` value / environment variable_ — **never committed** (see below).

**Build the APK**
- Android Studio → `Build → Build Bundle(s)/APK(s) → Build APK(s)`
- Output: `app/build/outputs/apk/debug/app-debug.apk`

---

## 📱 Demo

- **APK:** _link or `app-debug.apk` in the repo_
- **Screen recording:** _link to a short video of the app running on the iQOO_
- **Screenshots:** _optional_

---

## 🧰 Tech stack
- Android (Kotlin / Java) · Android Studio
- OpenRouter API (LLM)
- _anything else you used_

---

## ✅ Submission checklist
- [x] This README is filled in (team, theme, how to run)
- [x] The API key is **NOT** in the repo (see `.gitignore` below)
- [ ] Final code pushed to **your fork**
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
