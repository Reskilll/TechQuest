package com.example.neuralforge.domain.game

data class MapPoint(val x: Float, val y: Float)

enum class Landmark(
    val label: String,
    val point: MapPoint
) {
    ENTRANCE("Entrance", MapPoint(0.12f, 0.82f)),
    DESK_BOB("Desk Bob", MapPoint(0.28f, 0.44f)),
    WATER_COOLER("Water Cooler", MapPoint(0.72f, 0.34f)),
    IQOO_LOGO_WALL("iQOO Logo Wall", MapPoint(0.86f, 0.64f)),
    CAMERA_MARKER("Camera Marker", MapPoint(0.88f, 0.80f)),
    MASTERCLASS_ZONE("Masterclass Zone", MapPoint(0.55f, 0.78f)),
    NPC_STAGE("NPC Stage", MapPoint(0.46f, 0.24f)),
    SERVER_RACK("Server Rack", MapPoint(0.16f, 0.22f));

    companion object {
        fun fromWire(value: String?): Landmark? {
            val normalized = value
                ?.trim()
                ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                ?.uppercase()
                ?.replace("-", "_")
                ?.replace(" ", "_")
                ?: return null

            return entries.firstOrNull { landmark ->
                landmark.name == normalized ||
                    landmark.label.uppercase().replace(" ", "_") == normalized
            }
        }
    }
}
