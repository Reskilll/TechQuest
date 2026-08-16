package com.example.neuralforge.data.leaderboard

import com.example.neuralforge.domain.leaderboard.LeaderboardEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Repository managing live leaderboard data, competitor rankings,
 * and moderator control actions.
 */
object LeaderboardRepository {

    private val initialEntries = listOf(
        LeaderboardEntry(
            rank = 1,
            playerName = "Team ByteForge",
            score = 420,
            completedTasks = 4,
            lastTaskName = "iQOO Z11 Screen Scan",
            isExifVerified = true,
            isOcrVerified = true,
            timestampText = "1 min ago"
        ),
        LeaderboardEntry(
            rank = 2,
            playerName = "CyberVanguard",
            score = 380,
            completedTasks = 3,
            lastTaskName = "Server Rack Inspection",
            isExifVerified = true,
            isOcrVerified = true,
            timestampText = "4 mins ago"
        ),
        LeaderboardEntry(
            rank = 3,
            playerName = "You (Player)",
            score = 350,
            completedTasks = 3,
            lastTaskName = "iQOO Logo Wall Verified",
            isExifVerified = true,
            isOcrVerified = true,
            timestampText = "Just now",
            isCurrentPlayer = true
        ),
        LeaderboardEntry(
            rank = 4,
            playerName = "iQOO Devs",
            score = 310,
            completedTasks = 2,
            lastTaskName = "Moderator Secret Code",
            isExifVerified = true,
            isOcrVerified = true,
            timestampText = "12 mins ago"
        ),
        LeaderboardEntry(
            rank = 5,
            playerName = "NeuralHacks",
            score = 240,
            completedTasks = 2,
            lastTaskName = "Water Cooler Checkpoint",
            isExifVerified = false,
            isOcrVerified = true,
            timestampText = "18 mins ago"
        ),
        LeaderboardEntry(
            rank = 6,
            playerName = "CodeNinjas",
            score = 180,
            completedTasks = 1,
            lastTaskName = "Desk Bob Sync",
            isExifVerified = true,
            isOcrVerified = false,
            timestampText = "25 mins ago"
        )
    )

    private val _entries = MutableStateFlow(sortAndRank(initialEntries))
    val entries: StateFlow<List<LeaderboardEntry>> = _entries.asStateFlow()

    /**
     * Awards points and logs completed task for a player (typically the active user).
     */
    fun recordTaskCompletion(
        playerName: String = "You (Player)",
        taskName: String,
        points: Int = 100,
        isExifVerified: Boolean = true,
        isOcrVerified: Boolean = true
    ) {
        _entries.update { list ->
            val updated = list.map { entry ->
                if (entry.playerName == playerName) {
                    entry.copy(
                        score = entry.score + points,
                        completedTasks = entry.completedTasks + 1,
                        lastTaskName = taskName,
                        isExifVerified = isExifVerified,
                        isOcrVerified = isOcrVerified,
                        timestampText = "Just now"
                    )
                } else {
                    entry
                }
            }
            sortAndRank(updated)
        }
    }

    /**
     * Moderator Action: Adds bonus points to a player.
     */
    fun addBonusPoints(playerName: String, points: Int) {
        _entries.update { list ->
            val updated = list.map { entry ->
                if (entry.playerName == playerName) {
                    entry.copy(score = entry.score + points)
                } else {
                    entry
                }
            }
            sortAndRank(updated)
        }
    }

    /**
     * Moderator Action: Manually marks verification as approved.
     */
    fun overrideVerification(playerName: String) {
        _entries.update { list ->
            val updated = list.map { entry ->
                if (entry.playerName == playerName) {
                    entry.copy(isExifVerified = true, isOcrVerified = true)
                } else {
                    entry
                }
            }
            sortAndRank(updated)
        }
    }

    /**
     * Moderator Action: Resets scores to initial state.
     */
    fun resetLeaderboard() {
        _entries.value = sortAndRank(initialEntries)
    }

    private fun sortAndRank(list: List<LeaderboardEntry>): List<LeaderboardEntry> {
        return list.sortedByDescending { it.score }
            .mapIndexed { index, entry ->
                entry.copy(rank = index + 1)
            }
    }
}
