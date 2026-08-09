# 🚀 TechQuest — Team Submission

> **Fork this repo → build your app on your fork → open a Pull Request back to `Reskilll/TechQuest`.**
> Your Pull Request is your official submission. Fill in this README as you go.

---

## 👥 Team

| | |
|---|---|
| **Team name** | **Bug Free Squad** |
| **Members** | Syed Saad Ur Rahman, Astha Kumari, Bhanodai Gupta |
| **City / Venue** | Hyderabad |

---

## 🎯 App

| | |
|---|---|
| **App name** | **AI DARE — Human vs AI** |
| **Theme** | **Simple game** |
| **One-liner** | A 60-second challenge that measures your reaction, memory and logic, then has an AI roast and coach you on your actual numbers. |

### What we built

AI DARE is a 60-second arcade challenge built for passing a phone around at a
launch event. One global timer runs across three mini-games — a **memory**
round (recall a colour at a random position in a 5-colour sequence), a
**reaction** round (three targets, timed from real paint via double-`rAF`, with
false-start detection), and a **logic** round (an AI-generated puzzle).

Your raw stats are normalised into three 0–100 axes — REACTION, MEMORY,
LOGIC — and a pure local rule function sorts you into one of **8 personas**
(APEX, Speed Demon, The Archive, Cold Logic, The Sniper, Chaos Genius,
The All-Rounder, Warming Up). The AI then writes a verdict about *that* persona
using *your* numbers. Every run can be posted to a **live leaderboard**, so a
group can compete over a session.

It's for anyone at a demo booth: zero instructions, one tap to start, a result
worth screenshotting, and a scoreboard that makes people queue up for a rematch.

### How the AI is used

- **Model:** `openai/gpt-4o-mini` (via OpenRouter)
- **What the AI does:**
  1. **Writes the result copy** — a personalised verdict, strength, weakness and
     coaching tip, generated from the player's real stats (avg reaction ms,
     fastest tap, correct/wrong counts, per-axis scores) for their already-decided
     persona.
  2. **Generates the puzzles** — a fresh set every session, so no two players get
     the same questions.
- **AI pattern:** **Generate** (structured JSON generation, strictly validated)

**The AI never gates the app.** Every AI call has a 4-second `AbortController`
timeout, never returns a 500, and falls back to hardcoded content. The result
screen renders the fallback copy *immediately* and only swaps in AI text if it
arrives. **The game is fully playable offline.**

**We don't trust the model's answer keys.** An LLM writing its own multiple-choice
answers gets them wrong often enough to ruin a demo — during testing it gave us
`3+5*2 → 10` and `A, C, E, G → H`. So the server **recomputes every answer** it
can (arithmetic parser, plus arithmetic/geometric/Fibonacci/alternating/prime/
quadratic sequence rules and letter sequences), silently repairs a mis-keyed
index, and **drops any puzzle whose answer it cannot prove**.

---

## ▶️ How to run it

This is a **web app** (PWA) packaged as an Android **TWA APK** — not an Android
Studio project, so there's no Gradle sync. It runs three ways:

```bash
# 1. Clone (your fork)
git clone https://github.com/samad001z/TechQuest.git
cd TechQuest/ai-dare

# 2a. Simplest — just open the file. Fully playable, AI falls back.
#     open index.html

# 2b. Any static server
python -m http.server 8080

# 2c. With the AI + leaderboard endpoints
npm i -g vercel
vercel dev
```

**Or skip all of it:** open **https://ai-dare.vercel.app** on the phone →
Chrome **⋮ → Install app**.

**OpenRouter setup**
- Base URL: `https://openrouter.ai/api/v1`
- Model: `openai/gpt-4o-mini`
- API key: read from `process.env.OPENROUTER_API_KEY` **inside serverless
  functions only** — it is never sent to the browser. Locally it goes in
  `ai-dare/.env` (gitignored); in production it's a Vercel environment variable.
  Copy `ai-dare/.env.example` to get started.

**Build the APK**
- Built with [PWABuilder](https://www.pwabuilder.com) → Android → Google Play
- Package ID `app.vercel.ai_dare.twa`, verified against
  `ai-dare/.well-known/assetlinks.json` so it launches fullscreen with no
  browser address bar
- Installed and tested on a **OnePlus Nord CE 3 Lite (Android 15)**:
  `adb install -r ai-dare.apk`

---

## 📱 Demo

- **Live app:** https://ai-dare.vercel.app
- **APK:** https://ai-dare.vercel.app/ai-dare.apk — also committed at [`ai-dare/ai-dare.apk`](ai-dare/ai-dare.apk)
- **Screen recording:** _add link_
- **Full technical write-up:** [`ai-dare/README.md`](ai-dare/README.md)
- **Pitch notes:** [`PITCH.md`](PITCH.md)

---

## 🧰 Tech stack

- **Frontend:** a single `index.html` — no framework, no bundler, no build step, zero dependencies
- **Backend:** Vercel serverless functions (Node.js, ES modules)
- **AI:** OpenRouter — `openai/gpt-4o-mini`
- **Leaderboard:** Upstash Redis sorted set (`ZADD` / `ZREVRANGE`) over its REST API
- **Offline/install:** Web App Manifest + service worker (cache-first shell, `/api` never cached)
- **Android packaging:** PWABuilder Trusted Web Activity
- **Icons:** generated with Python + Pillow ([`ai-dare/tools/make_icons.py`](ai-dare/tools/make_icons.py))

Built for a 144 Hz demo device: animation is **transform and opacity only**, no
`backdrop-filter`, no blur, no animated shadows, no canvas.

---

## ✅ Submission checklist
- [x] This README is filled in (team, theme, how to run)
- [x] The API key is **NOT** in the repo (see `.gitignore` below)
- [x] Final code pushed to **your fork**
- [x] APK and/or a screen recording added or linked
- [x] **Pull Request opened** from your fork → `Reskilll/TechQuest` **before the deadline**
- [x] PR title = your **team name**

---

<!-- 🔒 Keep your key out of the repo. Add these lines to a .gitignore file:

local.properties
*.apk
.env
*.keystore

-->

<sub>Built at **TechQuest · AI Tech Workshop** — iQOO Connect × Reskilll.</sub>
