# NeuralForge – Architecture Overview

## High-Level Architecture

```
┌──────────────────────────────────────────────────────────────┐
│                        MainActivity                          │
│              (NavHost: Quest ↔ Event Game)                   │
├──────────────────────────┬───────────────────────────────────┤
│      Quest Tab           │        Event Game Tab             │
│   ┌──────────────┐       │    ┌────────────────────┐         │
│   │  QuestRoute  │       │    │  EventGameRoute    │         │
│   │  (Compose)   │       │    │  (Compose)         │         │
│   └──────┬───────┘       │    └────────┬───────────┘         │
│          │               │             │                     │
│   ┌──────┴───────┐       │    ┌────────┴───────────┐         │
│   │QuestViewModel│       │    │EventGameViewModel  │         │
│   └──────┬───────┘       │    └────────┬───────────┘         │
│          │               │             │                     │
├──────────┴───────────────┴─────────────┴─────────────────────┤
│                        Data Layer                            │
│  ┌─────────────────────┐   ┌──────────────────────────┐      │
│  │ OpenRouterRepository│   │ EventQuestRepository     │      │
│  │ (ForgeGuide NPC)    │   │ (EventMaster NPC)        │      │
│  └─────────┬───────────┘   └──────────┬───────────────┘      │
│            │                          │                      │
│            └──────────┬───────────────┘                      │
│                       │                                      │
│              ┌────────┴────────┐                             │
│              │  OpenRouterApi  │  ← Retrofit (shared)        │
│              └────────┬────────┘                             │
│                       │                                      │
│            ┌──────────┴──────────┐                           │
│            │ OpenRouterService   │                           │
│            │ Factory             │  ← OkHttp + Auth          │
│            └──────────┬──────────┘                           │
│                       │                                      │
├───────────────────────┼──────────────────────────────────────┤
│                       ▼                                      │
│            OpenRouter API (v1)                               │
│         https://openrouter.ai/api/v1/                        │
└──────────────────────────────────────────────────────────────┘
```

---

## Layers

### 1. Domain Layer (`domain/game/`)

Pure Kotlin data classes and enums with **zero Android dependencies**.

| File | Purpose |
|---|---|
| `GamePhase.kt` | Six quest phases (JOIN_OFFICE → AI_GUESSING_QUEST) |
| `Landmark.kt` | Eight map landmarks with normalized (x, y) positions |
| `QuestModels.kt` | `NPCCommand`, `DialogueLine`, `QuestUiState` for ForgeGuide |
| `EventQuestModels.kt` | `DynamicQuest`, `EventGameUiState` for EventMaster |

### 2. Data Layer (`data/openrouter/`)

Handles all communication with the OpenRouter API and response parsing.

| File | Purpose |
|---|---|
| `OpenRouterApi.kt` | Retrofit interface – single `POST` endpoint |
| `OpenRouterServiceFactory.kt` | Builds OkHttp client, Retrofit instance, and repositories |
| `OpenRouterRepository.kt` | ForgeGuide: system prompt, context building, response parsing |
| `EventQuestRepository.kt` | EventMaster: event-context prompt, JSON parsing, local fallback |
| `NPCCommandResponse.kt` | Data class for ForgeGuide's structured response |

**Key design decision:** Both repositories share the same `OpenRouterApi` Retrofit interface and the same API key. The `OpenRouterServiceFactory` provides factory methods for both.

### 3. UI Layer (`ui/`)

Jetpack Compose screens following the unidirectional data flow pattern:
`UI Event → ViewModel → Repository → State Update → Recompose`

| Package | Content |
|---|---|
| `ui/quest/` | `QuestRoute` + `QuestViewModel` – the original ForgeGuide quest flow |
| `ui/eventgame/` | `EventGameRoute` + `EventGameViewModel` – the new EventMaster flow |
| `ui/components/` | Shared composables: `GridBackground`, `SectionContainer`, etc. |
| `ui/theme/` | Colors, typography, Material theme configuration |

### 4. Navigation

`MainActivity` uses Jetpack Navigation Compose (`NavHost`) with a bottom navigation bar:

| Route | Screen | NPC |
|---|---|---|
| `quest` | ForgeGuide 2D office quest | ForgeGuide (Amber/Cyan) |
| `event_game` | Dynamic event scavenger hunt | EventMaster (Magenta/ElectricBlue) |

---

## NPC Characters

### ForgeGuide

- **Role:** Office quest guide in a 2D pixel-art world
- **Accent colors:** Amber + Cyan
- **AI System Prompt:** Structured command/response with game phases, landmarks, and sub-tasks
- **Response Format:** Complex JSON with `command`, `targetLandmark`, `nextPhase`, `guessedTechTerm`, `subTasks`

### EventMaster

- **Role:** Autonomous Game Master for live-event scavenger hunts
- **Accent colors:** Magenta + Electric Blue
- **AI System Prompt:** Free-form event context → real-world task generation
- **Response Format:** Simple JSON with `dialogue`, `npc_action`, `trigger_quest`, `quest_instructions`

---

## OpenRouter Integration Flow

```
1. User triggers an action (e.g., "Ask EventMaster for a Quest")
        │
2. ViewModel calls Repository.generateDynamicQuest(context)
        │
3. Repository checks: isConfigured (API key present)?
        │
   ┌────┴────┐
   │  YES    │  NO → LocalEventQuestGenerator.generate(context)
   │         │        └── Returns keyword-matched DynamicQuest
   │         │
4. │  Build system prompt with event context
   │  Build JSON request body
   │  Call OpenRouterApi.createChatCompletion(body)
   │         │
5. │  Parse response → extract JSON from content
   │  Map to DynamicQuest data class
   │         │
6. └── Return Result<DynamicQuest> to ViewModel
        │
7. ViewModel updates StateFlow → UI recomposes
```

---

## Local Demo Mode

When `OPENROUTER_API_KEY` is blank:

- **ForgeGuide** uses `LocalNpcCommandGenerator` — phase-aware responses with hard-coded quests
- **EventMaster** uses `LocalEventQuestGenerator` — keyword-matching against event context strings

This allows the app to be fully functional without an API key for demos and offline events.
