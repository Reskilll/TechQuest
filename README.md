# 🚀 TechQuest — Team Submission

> **Fork this repo → build your app on your fork → open a Pull Request back to `Reskilll/TechQuest`.**
> Your Pull Request is your official submission. Fill in this README as you go.

---

## 👥 Team

| | |
|---|---|
| **Team name** | Mirage Nova|
| **Members** | Muskaan, Jyothisri, Vijaya |
| **City / Venue** | Hyderabad |

---

## 🎯 App

| | |
|---|---|
| **App name** |UniRide|
| **Theme** | Utility app  |
| **One-liner** | Compares everyday city ride fares across Uber, Ola, and Rapido to help users find the cheapest option. |

### What we built
_UniRIDE is a city-focused ride comparison app designed for everyday short-distance travel in Hyderabad. Users enter their pickup and destination, choose a ride type such as Bike, Scooty, Auto, Cab, or Cab XL, and compare estimated fares and ETAs across Uber, Ola, and Rapido in one place. The app highlights the cheapest option and also provides a Pool/Shared Ride feature where users can add multiple stops and split the fare among passengers based on their individual journeys.._

### How the AI is used
- **Model:** _e.g. `openai/gpt-4o-mini` (via OpenRouter)_
- **What the AI does:**Analyzes the user's trip and ride information to provide intelligent ride recommendations, such as identifying the most cost-effective option and assisting with shared-ride fare allocation.._
- **AI pattern:** _Classify · Recommend · Extract_

---

## ▶️ How to run it

```bash
# 1. Clone (your fork)
git clone https://github.com/<mkhanamm>/team_12.git
cd team_12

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
- [ ] This README is filled in (team, theme, how to run)
- [ ] The API key is **NOT** in the repo (see `.gitignore` below)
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
