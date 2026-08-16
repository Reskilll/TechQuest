package com.example.neuralforge.ui.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.neuralforge.data.leaderboard.LeaderboardRepository
import com.example.neuralforge.data.state.SharedGameState
import com.example.neuralforge.domain.game.DynamicQuest
import com.example.neuralforge.domain.leaderboard.LeaderboardEntry
import com.example.neuralforge.domain.leaderboard.LeaderboardFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LeaderboardUiState(
    val entries: List<LeaderboardEntry> = emptyList(),
    val filter: LeaderboardFilter = LeaderboardFilter.ALL,
    val activeMasterQuest: DynamicQuest? = null,
    val isModeratorMode: Boolean = false,
    val statusMessage: String? = null
)

class LeaderboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(LeaderboardUiState())
    val uiState: StateFlow<LeaderboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                LeaderboardRepository.entries,
                _uiState,
                SharedGameState.activeMasterQuest
            ) { allEntries, state, masterQuest ->
                val filtered = when (state.filter) {
                    LeaderboardFilter.ALL -> allEntries
                    LeaderboardFilter.EXIF_VERIFIED -> allEntries.filter { it.isExifVerified }
                    LeaderboardFilter.TOP_3 -> allEntries.take(3)
                }
                Triple(filtered, masterQuest, state.isModeratorMode)
            }.collectLatest { (filteredEntries, masterQuest, isMod) ->
                _uiState.update {
                    it.copy(
                        entries = filteredEntries,
                        activeMasterQuest = masterQuest,
                        isModeratorMode = isMod
                    )
                }
            }
        }
    }

    fun onFilterSelected(filter: LeaderboardFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun toggleModeratorMode() {
        _uiState.update { it.copy(isModeratorMode = !it.isModeratorMode) }
    }

    fun addBonusPoints(playerName: String, points: Int = 50) {
        LeaderboardRepository.addBonusPoints(playerName, points)
        _uiState.update { it.copy(statusMessage = "Added +$points pts to $playerName") }
    }

    fun overrideVerification(playerName: String) {
        LeaderboardRepository.overrideVerification(playerName)
        _uiState.update { it.copy(statusMessage = "Manually verified $playerName") }
    }

    fun resetLeaderboard() {
        LeaderboardRepository.resetLeaderboard()
        _uiState.update { it.copy(statusMessage = "Leaderboard reset to default") }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
