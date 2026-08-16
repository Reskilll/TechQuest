# Event Quest Feature – Technical Documentation

## Overview

The **Event Quest** system adds a second NPC character, **EventMaster**, to the NeuralForge app. Unlike ForgeGuide (who guides players through a structured 2D office quest), EventMaster is an autonomous Game Master that generates **real-world tasks** dynamically based on free-text event context.

This is designed for **live events** like hackathons, meetups, and product launches where organizers want to gamify the experience with AI-generated scavenger hunt tasks.

---

## How It Works

### Flow

```
Organizer types event context
  → "We're at the iQOO hackathon. The iQOO Z11 is on display at booth 3."

Player taps "Ask EventMaster for a Quest"
  → AI generates a contextual task

EventMaster responds with JSON:
{
  "dialogue": "A powerful artifact gleams at booth 3. Seek it out!",
  "npc_action": "POINTING",
  "trigger_quest": "DYNAMIC_EVENT_TASK",
  "quest_instructions": "Go to booth 3, find the iQOO Z11, and take a photo of its camera specs."
}

Player sees the quest → opens camera → completes the task
```

### Screen Components

| Component | Description |
|---|---|
| **Header** | "EVENT QUEST" title + AI connection status badge |
| **Context Input** | Multi-line text field for event context |
| **Generate Button** | Triggers AI quest generation (magenta themed) |
| **Active Quest Card** | Displays NPC dialogue, action badge, and task instructions |
| **Camera Button** | Opens device camera for task completion |
| **Quest History** | Scrollable list of all previously generated quests |
| **Error Banner** | Shown when API calls fail or context is empty |

---

## JSON Schema

The EventMaster NPC always returns this exact JSON structure:

```json
{
  "dialogue": "string (< 140 chars) – In-character speech from EventMaster",
  "npc_action": "TALKING | POINTING | CELEBRATING | WHISPERING | CHALLENGING",
  "trigger_quest": "DYNAMIC_EVENT_TASK",
  "quest_instructions": "string (< 200 chars) – The real-world task for the player"
}
```

### Field Details

| Field | Type | Description |
|---|---|---|
| `dialogue` | `String` | The NPC's dramatic in-character speech. Kept under 140 characters for readability. |
| `npc_action` | `String` | The NPC's current physical action. Used to display an action badge on the quest card. |
| `trigger_quest` | `String` | Always `"DYNAMIC_EVENT_TASK"`. Used as a quest-type identifier. |
| `quest_instructions` | `String` | The actual task the player must complete in the real world. Actionable and specific. |

---

## System Prompt

The system prompt sent to OpenRouter is the core of the feature. Here's the template:

```
You are EventMaster, an autonomous Game Master NPC in a mixed-reality scavenger hunt.
You speak with dramatic flair and a sense of mystery.

CURRENT EVENT CONTEXT: "{eventContext}"

Your responsibilities:
1. Generate a creative, contextual task based on the EVENT CONTEXT provided above.
   - If the context mentions a product (e.g. "iQOO Z11"), create a task involving that product.
   - If the context mentions a person or role (e.g. "Moderator"), create a task involving them.
   - Be specific and creative with the real-world task.
2. Output a strict JSON response. Do not wrap it in markdown.

JSON Schema (follow exactly):
{
  "dialogue": "A short, in-character line challenging the player (under 140 chars)",
  "npc_action": "TALKING|POINTING|CELEBRATING|WHISPERING|CHALLENGING",
  "trigger_quest": "DYNAMIC_EVENT_TASK",
  "quest_instructions": "The specific real-world task for the player"
}
```

### Customizing the Prompt

To modify EventMaster's behavior, edit the `systemPrompt()` method in [`EventQuestRepository.kt`](../app/src/main/java/com/example/neuralforge/data/openrouter/EventQuestRepository.kt). Key areas to customize:

- **Character personality**: Change "dramatic flair and mystery" to any persona
- **NPC actions**: Add or remove action types from the `npc_action` enum
- **Task constraints**: Adjust character limits or add safety rules
- **Context instructions**: Add domain-specific rules (e.g., "always include the event hashtag")

---

## Example Event Contexts & Expected Outputs

### Example 1: Product Launch

**Input:**
```
We are at the iQOO Z11 launch event. The phone is on display at the main stage. 
There are 3 demo stations around the venue.
```

**Expected Output:**
```json
{
  "dialogue": "The Z11 awaits at the main stage. But can you find ALL three demo stations?",
  "npc_action": "CHALLENGING",
  "trigger_quest": "DYNAMIC_EVENT_TASK",
  "quest_instructions": "Visit all 3 iQOO Z11 demo stations, take a photo at each one, and report which station has the fastest charging demo."
}
```

### Example 2: Hackathon

**Input:**
```
It's a 24-hour hackathon. Teams are building AI projects. 
The moderator Sarah has a secret code for bonus points.
```

**Expected Output:**
```json
{
  "dialogue": "Sarah holds the key to bonus power. But she only reveals it to the worthy!",
  "npc_action": "WHISPERING",
  "trigger_quest": "DYNAMIC_EVENT_TASK",
  "quest_instructions": "Find moderator Sarah and tell her the phrase 'Neural Forge activated' to receive the secret bonus code."
}
```

### Example 3: Conference

**Input:**
```
Tech conference with sponsor booths. Google, Microsoft, and AWS have 
booths in Hall B. There's a keynote at 3 PM.
```

**Expected Output:**
```json
{
  "dialogue": "Three titans await in Hall B. Collect their tokens before the keynote bell!",
  "npc_action": "POINTING",
  "trigger_quest": "DYNAMIC_EVENT_TASK",
  "quest_instructions": "Visit the Google, Microsoft, and AWS booths in Hall B. Collect a sticker from each before the 3 PM keynote begins."
}
```

---

## Local Fallback (Offline Mode)

When no OpenRouter API key is configured, the app uses `LocalEventQuestGenerator` which matches keywords in the event context:

| Keywords Detected | Generated Task Theme |
|---|---|
| `iqoo`, `z11`, `phone`, `smartphone` | Find and photograph the product |
| `moderator`, `host`, `organizer`, `speaker` | Find a person and get a secret code |
| `hackathon`, `coding`, `build`, `project` | Show your project to a judge |
| `booth`, `stall`, `sponsor`, `partner` | Visit a booth and collect a token |
| `camera`, `photo`, `selfie`, `picture` | Take a group photo |
| *(no match)* | Generic exploration / networking task |

The local generator ensures the app is fully functional for demos and events without internet access.

---

## Code Structure

```
app/src/main/java/com/example/neuralforge/
├── domain/game/
│   └── EventQuestModels.kt         ← DynamicQuest + EventGameUiState
├── data/openrouter/
│   └── EventQuestRepository.kt     ← AI integration + local fallback
│       ├── EventQuestRepository     ← Interface
│       ├── DefaultEventQuestRepository ← OpenRouter implementation
│       ├── EventQuestResponseParser ← JSON parsing
│       └── LocalEventQuestGenerator ← Offline fallback
└── ui/eventgame/
    ├── EventGameRoute.kt            ← Compose UI
    └── EventGameViewModel.kt        ← State management
```

---

## API Configuration

The EventMaster uses the same OpenRouter API key and model as ForgeGuide. Configuration is done through `local.properties`:

```properties
OPENROUTER_API_KEY=sk-or-v1-your-key-here
OPENROUTER_MODEL=google/gemini-2.5-flash
```

See [SETUP.md](./SETUP.md) for detailed instructions.
