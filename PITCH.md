# AI DARE — Pitch Notes

**Team:** Bug Free Squad · Syed Saad Ur Rahman, Astha Kumari, Bhanodai Gupta
**Venue:** Hyderabad · **Theme:** Simple game
**Try it:** https://ai-dare.vercel.app

---

## The one-line pitch

> **AI DARE is a 60-second game that tests how fast your brain and thumb really are — then an AI tells you what kind of player you are, using your own numbers.**

---

## The problem

At a phone launch event, two things are true:

1. **People are standing around with nothing to do.** They wait in queues. They pick up a demo phone, tap around for ten seconds, and put it back down. Nothing makes them stay.

2. **Nothing on the demo phone actually proves the phone is fast.** A spec sheet says "144Hz display" and "low touch latency." Those are just numbers on a poster. Nobody *feels* them.

And there is a third problem with the usual fix. If you put a quiz game on the phone, **everyone gets the same questions**. The second person in the queue has already watched the first person play. There is no reason to try.

**So the problem we picked:** make something a stranger can pick up with zero instructions, finish in 60 seconds, feel the phone's speed while playing, and want to hand to their friend and say *"beat that."*

---

## What we built

A 60-second challenge with three mini-games, one after another:

| Round | What you do | What it measures |
|---|---|---|
| **1. Memory** | Five coloured circles flash for 2.5 seconds. Then we ask: *what was the 4th colour?* | How well you hold things in your head |
| **2. Reaction** | A target appears at a random spot after a random delay. Tap it. Three times. | How fast your thumb is |
| **3. Logic** | One puzzle. Four options. Pick fast. | How fast you think |

One timer runs for the whole 60 seconds. When it hits zero, you're done — wherever you are.

Then you get a result:

- **A score out of 1000**, counting up.
- **Three bars** — REACTION, MEMORY, LOGIC — each out of 100.
- **A persona.** One of 8: 👑 APEX, ⚡ Speed Demon, 🧠 The Archive, 🧩 Cold Logic, 🎯 The Sniper, 🎲 Chaos Genius, 🛡️ The All-Rounder, 🌱 Warming Up.
- **An AI verdict** written about *you* — your strength, your weakness, and one tip that quotes your actual numbers. Not generic praise.
- **A leaderboard** you can put your name on, so the whole room competes.

**Why the reaction round matters for iQOO:** it is a live, honest test of the phone's touch response and refresh rate. The player isn't reading a spec — they're seeing their own millisecond number on screen. The phone is doing the selling.

---

## How the AI is used

We use **OpenRouter** with the model **`openai/gpt-4o-mini`**. It does two jobs:

**1. It writes your result.**
We send it your real numbers — average reaction time, fastest tap, how many you got right, your three scores — and it writes a strength, a weakness, a verdict, and a coaching tip about your persona.

**2. It writes the puzzles.**
Every session asks the AI for a fresh set of puzzles. This is what fixes the "everyone gets the same questions" problem. Person #2 in the queue gets different questions from person #1.

### One important design decision

**The AI does not decide your score or your persona.** Our own code does that, with fixed rules. The AI only *writes about* a result it cannot change.

We did this on purpose. If the AI decided the score, the game would be unfair and unrepeatable — the same performance could get two different results. Now the game is fair, and the AI is the part that makes it feel personal.

---

## Two hard problems we actually solved

### 1. The AI was giving wrong answers to its own puzzles

This nearly ruined the whole thing. When we asked the AI to write puzzles, it also wrote the answer key — and it got them **wrong**. Real examples from our testing:

- `What is 3+5*2?` — it marked **10** as correct. The answer is **13**.
- `A, C, E, G, ?` — it marked **H** as correct. The answer is **I**.

If we had shipped that, a player would tap the right answer and the game would say **WRONG**. In front of the people who made the phone. That is the worst possible bug.

**Our fix: we don't trust the AI's answer.** Our server solves every puzzle itself, using real maths — an arithmetic parser we wrote, plus rules for number patterns (adding, doubling, Fibonacci, squares, primes, alternating) and letter patterns.

- If the AI marked the wrong option, we **silently fix it**.
- If the correct answer isn't even in the four options, we **throw the puzzle away**.
- If a puzzle has more than one possible answer, we **throw it away too**.

After this fix, we pulled 4 fresh sets and checked all 17 puzzles by hand. Every single answer was correct.

### 2. The app must never wait on the internet

An AI call takes 2–3 seconds. A 60-second game cannot stop and wait, and event WiFi is always bad.

So we built it this way:

- Every AI call **gives up after 4 seconds**.
- The result screen shows **our own written text immediately** — the moment the game ends.
- If the AI reply arrives, it **quietly fades in** and replaces the text.
- **There is never a loading spinner.** You never see an empty box.

The result: **if the internet dies completely, the game still works from start to finish.** You lose the personalised text and the leaderboard. You lose nothing else. It even works with the phone in airplane mode, because we cache the whole app on the device.

---

## Tech stack

**The app**
- One single `index.html` file — all the code, styling and game logic
- **No framework, no libraries, no build step, zero dependencies**

Why? Because it loads instantly and there is nothing to break. On a demo phone on bad WiFi, that matters more than any framework.

**The backend** — 3 small serverless functions on Vercel
- `puzzles.js` — asks the AI for puzzles, then checks every answer
- `verdict.js` — asks the AI to write your result
- `leaderboard.js` — saves scores and returns the top 10

**The rest**
| Part | What we used |
|---|---|
| AI | OpenRouter (`openai/gpt-4o-mini`) |
| Leaderboard | Upstash Redis — a sorted set, which ranks scores automatically |
| Works offline | Service worker + web app manifest |
| Android app | PWABuilder → a real installable APK |
| App icon | Made with Python and Pillow |

**Built for a fast phone.** We only animate using `transform` and `opacity` — the two things a phone's GPU handles best. No blur, no shadows moving, no canvas. The whole app is built to never drop a frame on a 144Hz screen.

**Security.** The OpenRouter API key lives only on the server. It is never sent to the browser, and it is not in our GitHub repo.

---

## The 30-second live demo

1. Open the app. Tap **START**.
2. Play through all three rounds — about 40 seconds.
3. Land on the result. Point at the **reaction number in milliseconds** — *"that's this phone's touch response, measured live."*
4. Read the **AI verdict** out loud. It mentions their real numbers.
5. Type a name, hit **Submit**, and show the **leaderboard**.
6. Hand the phone to the next person: *"beat that."*

---

## What's next

- **Head-to-head mode** — two people, same puzzles, side by side.
- **Room codes** — a private leaderboard for one venue or one group.
- **Difficulty that adapts** — if you keep scoring 900+, the puzzles get harder.
- **Share card** — an image of your result, ready to post.

---

## Questions we expect, and our answers

**"Isn't this just a reaction test?"**
The reaction round is one third of it. The memory and logic rounds are what separate a fast thumb from a fast brain — that's the whole point of the persona.

**"What if the AI is down?"**
The game plays exactly the same. You get our written result instead of the AI one. We built it that way from day one.

**"What if the AI writes a bad puzzle?"**
Our server solves it independently and either fixes the answer or deletes the puzzle. We showed the two real bugs this caught above.

**"Why not a normal Android app?"**
It's a web app wrapped as a real installable Android APK. Same result on the phone — a launcher icon, fullscreen, no browser bar — but it also runs on any phone through a link, which is much better for an event where you can't install on everyone's device.

**"How do you stop someone faking a high score?"**
Right now the leaderboard trusts the client, but the server clamps everything to a legal range — you cannot post more than 1000, and names are cleaned. Full server-side validation of a run is on our list.
