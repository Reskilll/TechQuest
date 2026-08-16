package com.example.neuralforge.domain.leaderboard

/**
 * Represents a competitor or team on the scavenger hunt leaderboard.
 *
 * @property rank              The current leaderboard rank (1-indexed).
 * @property playerName        Competitor name or team handle.
 * @property score             Total accumulated quest points.
 * @property completedTasks    Number of real-world tasks completed and verified.
 * @property lastTaskName      Name/summary of the most recently verified task.
 * @property isExifVerified    True if EXIF hardware & timestamp anti-cheat checks passed.
 * @property isOcrVerified     True if ML Kit on-device vision OCR keyword check passed.
 * @property timestampText     Time the last task was completed (e.g. "2 mins ago").
 * @property isCurrentPlayer   True if this entry belongs to the active device player.
 */
data class LeaderboardEntry(
    val rank: Int,
    val playerName: String,
    val score: Int,
    val completedTasks: Int,
    val lastTaskName: String,
    val isExifVerified: Boolean,
    val isOcrVerified: Boolean,
    val timestampText: String,
    val isCurrentPlayer: Boolean = false
)

/**
 * Filter mode for the leaderboard view.
 */
enum class LeaderboardFilter {
    ALL,
    EXIF_VERIFIED,
    TOP_3
}
