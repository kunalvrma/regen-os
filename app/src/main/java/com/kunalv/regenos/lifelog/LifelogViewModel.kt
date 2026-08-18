package com.kunalv.regenos.lifelog

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kunalv.regenos.ai.GeminiParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LifelogViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LifelogRepository(application)
    private val geminiParser = GeminiParser(application)

    private val _uiState = MutableStateFlow(LifelogUiState())
    val uiState: StateFlow<LifelogUiState> = _uiState.asStateFlow()

    private val _showQuickLog = MutableStateFlow(false)
    val showQuickLog: StateFlow<Boolean> = _showQuickLog.asStateFlow()

    init {
        loadCachedEntries()
        syncQueue()
    }

    private fun loadCachedEntries() {
        val cached = repository.getCachedEntries()
        _uiState.value = _uiState.value.copy(
            recentEntries = cached.takeLast(20).reversed(),
            isLoading = false
        )
    }

    fun showQuickLogModal() {
        _showQuickLog.value = true
    }

    fun hideQuickLogModal() {
        _showQuickLog.value = false
    }

    fun submitEntry(text: String, mood: Mood?, energy: Energy?, onComplete: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true)

            // Parse with AI
            val parsedActivities = geminiParser.parseActivities(text)

            // Create entries for each parsed activity
            val now = System.currentTimeMillis()
            val entries = parsedActivities.mapIndexed { index, parsed ->
                LifelogEntry(
                    timestamp = now - (index * 1000L), // Slight offset for ordering
                    activity = parsed.activity,
                    mood = parsed.mood ?: mood,
                    energy = parsed.energy ?: energy,
                    inferredCategory = parsed.category,
                    synced = false
                )
            }

            // Add to queue and cache
            entries.forEach { entry ->
                repository.addToQueue(entry)
            }
            repository.cacheEntries(entries)

            // Update UI
            val updatedRecent = (entries + _uiState.value.recentEntries).take(20)
            _uiState.value = _uiState.value.copy(
                recentEntries = updatedRecent,
                isSubmitting = false
            )

            // Attempt sync
            syncQueue()

            onComplete()
        }
    }

    fun logMissedPing(timestamp: Long) {
        repository.addMissedPing(timestamp)
        checkMissedPingsForSleep()
    }

    private fun checkMissedPingsForSleep() {
        val pings = repository.getMissedPings()
        if (pings.size < 4) return

        // Check for 4+ consecutive missed pings
        val sorted = pings.sortedBy { it.timestamp }
        var consecutive = 1
        var sleepStart: Long? = null

        for (i in 1 until sorted.size) {
            val diff = sorted[i].timestamp - sorted[i - 1].timestamp
            if (diff <= 60 * 60 * 1000) { // Within 1 hour
                consecutive++
                if (sleepStart == null) sleepStart = sorted[i - 1].timestamp
            } else {
                consecutive = 1
                sleepStart = null
            }
        }

        if (consecutive >= 4 && sleepStart != null) {
            _uiState.value = _uiState.value.copy(
                possibleSleepStart = sleepStart
            )
        }
    }

    fun confirmSleep(sleepEnd: Long) {
        val sleepStart = _uiState.value.possibleSleepStart ?: return

        viewModelScope.launch {
            val entry = LifelogEntry(
                activity = "slept",
                inferredCategory = "rest",
                timestamp = sleepStart
            )
            repository.addToQueue(entry)
            repository.clearMissedPingsBefore(sleepEnd)

            _uiState.value = _uiState.value.copy(possibleSleepStart = null)
            syncQueue()
        }
    }

    fun syncQueue() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true)

            when (val result = repository.syncQueue()) {
                is LifelogRepository.SyncResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        syncStatus = "Synced ${result.count} entries",
                        isSyncing = false
                    )
                }
                is LifelogRepository.SyncResult.Partial -> {
                    _uiState.value = _uiState.value.copy(
                        syncStatus = "Synced ${result.synced}, ${result.failed} pending",
                        isSyncing = false
                    )
                }
                is LifelogRepository.SyncResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        syncStatus = "Offline - ${result.message}",
                        isSyncing = false
                    )
                }
            }
        }
    }

    fun setAppsScriptUrl(url: String) {
        repository.appsScriptUrl = url
    }

    fun setGeminiApiKey(key: String) {
        repository.geminiApiKey = key
    }
}

data class LifelogUiState(
    val recentEntries: List<LifelogEntry> = emptyList(),
    val missedPings: Int = 0,
    val possibleSleepStart: Long? = null,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val isSyncing: Boolean = false,
    val syncStatus: String = ""
)
