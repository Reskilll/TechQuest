package com.example.phonemate.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.phonemate.R
import com.example.phonemate.data.FaqRepository
import com.example.phonemate.domain.DeviceSnapshot
import com.example.phonemate.domain.DeviceStatsProvider
import com.example.phonemate.domain.PromptBuilder
import com.example.phonemate.network.LlmClient
import com.example.phonemate.network.LlmClientImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class ChartType {
    APP_USAGE, STORAGE, NONE
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false,
    val attachedChart: ChartType = ChartType.NONE
)

enum class InsightSeverity {
    HIGH, LOW, NEUTRAL
}

data class ProactiveInsightState(
    val isLoading: Boolean = false,
    val insightText: String? = null,
    val severity: InsightSeverity = InsightSeverity.NEUTRAL
)

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val currentDeviceSnapshot: DeviceSnapshot? = null,
    val proactiveInsight: ProactiveInsightState = ProactiveInsightState(),
    val hasUsagePermission: Boolean = false
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val deviceStatsProvider = DeviceStatsProvider(application)
    private val appUsageProvider = com.example.phonemate.domain.AppUsageProvider(application)
    private val llmClient: LlmClient = LlmClientImpl()

    init {
        checkPermissions()
        fetchProactiveInsight()
    }

    fun checkPermissions() {
        val hasPermission = appUsageProvider.hasUsageStatsPermission()
        _uiState.value = _uiState.value.copy(hasUsagePermission = hasPermission)
        updateDeviceStats()
    }
    
    private fun fetchProactiveInsight() {
        val snapshot = deviceStatsProvider.getSnapshot()
        _uiState.value = _uiState.value.copy(
            proactiveInsight = ProactiveInsightState(isLoading = true)
        )

        val batteryPct = snapshot.batteryPercentage
        val storagePct = if (snapshot.totalStorageGb > 0) (snapshot.usedStorageGb / snapshot.totalStorageGb) * 100f else 0f
        
        val notableStat: String
        val severity: InsightSeverity

        if (batteryPct < 30 && !snapshot.isCharging) {
            notableStat = "Battery is low at $batteryPct% and not charging."
            severity = InsightSeverity.HIGH
        } else if (storagePct > 85f) {
            notableStat = "Storage is almost full (${storagePct.toInt()}% used)."
            severity = InsightSeverity.HIGH
        } else if (batteryPct > 80 || snapshot.isCharging) {
            notableStat = "Battery is in a good state ($batteryPct%)."
            severity = InsightSeverity.LOW
        } else {
            notableStat = "Phone health is stable. Battery at $batteryPct%, storage at ${storagePct.toInt()}% used."
            severity = InsightSeverity.NEUTRAL
        }

        viewModelScope.launch {
            val prompt = PromptBuilder.buildProactiveInsightPrompt(snapshot, notableStat)
            
            val result = withTimeoutOrNull(3000) {
                llmClient.getAnswer(prompt)
            }
            
            val insightText = if (result != null && result.isSuccess) {
                result.getOrNull()
            } else {
                null
            }
            
            if (insightText.isNullOrBlank()) {
                val fallbackText = when (severity) {
                    InsightSeverity.HIGH -> if (batteryPct < 30) {
                        getApplication<Application>().getString(R.string.fallback_insight_battery_low, batteryPct)
                    } else {
                        getApplication<Application>().getString(R.string.fallback_insight_storage_high, storagePct.toInt())
                    }
                    InsightSeverity.LOW -> getApplication<Application>().getString(R.string.fallback_insight_battery_good, batteryPct)
                    InsightSeverity.NEUTRAL -> getApplication<Application>().getString(R.string.fallback_insight_all_good, batteryPct)
                }
                
                _uiState.value = _uiState.value.copy(
                    proactiveInsight = ProactiveInsightState(
                        isLoading = false,
                        insightText = fallbackText,
                        severity = severity
                    )
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    proactiveInsight = ProactiveInsightState(
                        isLoading = false,
                        insightText = insightText,
                        severity = severity
                    )
                )
            }
        }
    }

    fun updateDeviceStats() {
        _uiState.value = _uiState.value.copy(
            currentDeviceSnapshot = deviceStatsProvider.getSnapshot()
        )
    }

    fun sendMessage(userText: String) {
        if (userText.isBlank()) return

        val userMessage = ChatMessage(text = userText.trim(), isUser = true)
        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages + userMessage,
            isLoading = true
        )

        updateDeviceStats()

        val lowerText = userText.lowercase()
        val chartType = when {
            lowerText.contains("battery") || lowerText.contains("drain") || lowerText.contains("app") || lowerText.contains("usage") -> ChartType.APP_USAGE
            lowerText.contains("storage") || lowerText.contains("space") -> ChartType.STORAGE
            else -> ChartType.NONE
        }

        viewModelScope.launch {
            val snapshot = _uiState.value.currentDeviceSnapshot
                ?: deviceStatsProvider.getSnapshot()

            val relevantFaqs = FaqRepository.getRelevantEntries(userText)
            val prompt = PromptBuilder.buildPrompt(userText, relevantFaqs, snapshot)

            val result = try {
                llmClient.getAnswer(prompt)
            } catch (e: Exception) {
                Result.failure(e)
            }

            _uiState.value = if (result.isSuccess) {
                val answerText = result.getOrNull()
                if (answerText.isNullOrBlank()) {
                    val errorMessage = ChatMessage(
                        text = "I couldn't generate an answer right now.",
                        isUser = false,
                        isError = true
                    )
                    _uiState.value.copy(
                        messages = _uiState.value.messages + errorMessage,
                        isLoading = false
                    )
                } else {
                    val assistantMessage = ChatMessage(
                        text = answerText,
                        isUser = false,
                        attachedChart = if (_uiState.value.hasUsagePermission || chartType == ChartType.STORAGE) chartType else ChartType.NONE
                    )
                    _uiState.value.copy(
                        messages = _uiState.value.messages + assistantMessage,
                        isLoading = false
                    )
                }
            } else {
                val errorMessage = ChatMessage(
                    text = "Hmm, I'm having trouble connecting. Let's try again in a moment.",
                    isUser = false,
                    isError = true
                )
                _uiState.value.copy(
                    messages = _uiState.value.messages + errorMessage,
                    isLoading = false
                )
            }
        }
    }
}
