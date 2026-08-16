# Leaderboard & Master Quest Synchronization Architecture

This document details the **Hackathon Leaderboard System**, **Moderator Control Deck**, and the **Cross-Screen Master Quest Synchronization Pipeline** in NeuralForge.

---

## 1. High-Level Flow

```
┌───────────────────────────────┐
│     Event Game Tab (⚔)        │
│ • Organizer creates context   │
│ • AI generates Dynamic Quest  │
└───────────────┬───────────────┘
                │
                ▼
┌───────────────────────────────┐
│     SharedGameState (State)   │
│ • Holds active Master Quest   │
│ • Correlates Target Landmark  │
└───────┬───────────────┬───────┘
        │               │
        ▼               ▼
┌──────────────────┐ ┌──────────────────────────────────┐
│  Quest Tab (⚡)   │ │      Leaderboard Tab (🏆)        │
│ • Glowing Star   │ │ • Live Verified Standings        │
│   on 2D Map      │ │ • Top 3 Cyber Podium             │
│ • Landmark Task  │ │ • EXIF & OCR Verification Proofs │
│   Quick-Travel   │ │ • Moderator Control Deck:        │
│ • Simple NPC Tip │ │   - Award Bonus Points           │
│                  │ │   - Manual Verification Override │
│                  │ │   - Score Reset                  │
└──────────────────┘ └──────────────────────────────────┘
```

---

## 2. Leaderboard Features

### 🏆 1. Live Cyber Podium
* Renders the Top 3 competitors with high-contrast Gold (🥇), Silver (🥈), and Bronze (🥉) styling.
* Displays score, completed task counts, and last verified mission.

### 🛡️ 2. Verification Proof Chips
* Each competitor row displays digital proof badges:
  * `🛡️ EXIF ✓`: Authenticated hardware manufacturer (vivo/iQOO) & live timestamp.
  * `🔍 ML OCR ✓`: Verified text tokens detected on-device via Google ML Kit.

### 👑 3. Moderator Control Deck
* Toggleable via the **MODERATOR VIEW** button.
* Allows event judges / organizers to:
  * Award `+50 Bonus` points for creative real-world problem solving.
  * Trigger `🛡️ Verify Override` to manually approve edge cases.
  * Reset leaderboard scores between rounds or workshops.

---

## 3. Master Quest Synchronization

When an event organizer or moderator generates a dynamic task in the **Event Game** tab (e.g. *"Find an iQOO Z11 and scan its screen"* or *"Ask the moderator for the red code"*):

1. **`SharedGameState`** intercepts the quest and automatically correlates the appropriate 2D office landmark:
   * Keywords like `iqoo`, `z11`, `phone` ➔ **iQOO Logo Wall / Camera Marker**
   * Keywords like `moderator`, `host`, `speaker` ➔ **NPC Stage / Desk Bob**
   * Keywords like `server`, `rack`, `latency` ➔ **Server Rack**
   * Keywords like `water`, `cooler`, `sponsor` ➔ **Water Cooler**
   * Keywords like `video`, `masterclass` ➔ **Masterclass Zone**

2. **2D Map Visual Indicator**:
   * The correlated landmark on the canvas renders a glowing **Golden Star & Pulsating Dual-Ring Beacon**.

3. **Landmark Controls Banner**:
   * A prominent **⭐ Event Task** banner appears with a **🎯 Quick-Travel** button that immediately navigates the player to the target location.

4. **ForgeGuide NPC Console**:
   * Displays the Master Event Task in simple, understandable terms directly inside the NPC's dialogue transcript.
