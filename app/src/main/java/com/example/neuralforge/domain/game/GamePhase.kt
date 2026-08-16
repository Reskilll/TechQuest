package com.example.neuralforge.domain.game

enum class GamePhase(
    val label: String,
    val mission: String
) {
    JOIN_OFFICE(
        label = "Join Office",
        mission = "Spawn inside the office and meet ForgeGuide."
    ),
    FIND_IQOO_LOGO(
        label = "Find iQOO Logo",
        mission = "Explore the map and locate the hidden iQOO logo wall."
    ),
    OPEN_CAMERA(
        label = "Open Camera",
        mission = "Scan the physical logo with the native camera."
    ),
    OPEN_ROUTER_UNLOCKED(
        label = "OpenRouter Unlocked",
        mission = "Send quest context to the AI NPC and decode the next clue."
    ),
    MASTERCLASS_VIDEO(
        label = "Masterclass Video",
        mission = "Watch the embedded tech masterclass before the final quest."
    ),
    AI_GUESSING_QUEST(
        label = "AI Guessing Quest",
        mission = "Use text or voice while the NPC guesses tech terms and assigns tasks."
    );

    companion object {
        fun fromWire(value: String?): GamePhase? {
            val normalized = value
                ?.trim()
                ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                ?.uppercase()
                ?.replace("-", "_")
                ?.replace(" ", "_")
                ?: return null

            return entries.firstOrNull { it.name == normalized }
        }
    }
}
