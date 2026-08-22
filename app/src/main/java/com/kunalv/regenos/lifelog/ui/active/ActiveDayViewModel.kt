package com.kunalv.regenos.lifelog.ui.active

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kunalv.regenos.lifelog.data.local.AppDatabase
import com.kunalv.regenos.lifelog.data.local.LifelogDay
import com.kunalv.regenos.lifelog.data.local.LifelogEntry
import com.kunalv.regenos.lifelog.data.repository.LifelogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ActiveDayViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).lifelogDao()
    private val repository = LifelogRepository(dao)

    private val _activeDay = MutableStateFlow<LifelogDay?>(null)
    val activeDay: StateFlow<LifelogDay?> = _activeDay

    private val _activeEntries = MutableStateFlow<List<LifelogEntry>>(emptyList())
    val activeEntries: StateFlow<List<LifelogEntry>> = _activeEntries

    init {
        viewModelScope.launch {
            repository.activeDayFlow.collectLatest { day ->
                _activeDay.value = day
                if (day != null) {
                    repository.observeEntriesForDay(day.dayId).collectLatest { entries ->
                        _activeEntries.value = entries
                    }
                } else {
                    _activeEntries.value = emptyList()
                }
            }
        }
    }

    fun startDay() {
        viewModelScope.launch {
            repository.startNewDay()
        }
    }

    fun endDay() {
        viewModelScope.launch {
            repository.endCurrentDay() // Will trigger GeminiSummaryWorker separately or I should start the worker here
            
            // Trigger WorkManager for Gemini summary
            val dayId = _activeDay.value?.dayId
            if (dayId != null) {
                val data = androidx.work.Data.Builder().putString(com.kunalv.regenos.ai.GeminiSummaryWorker.KEY_DAY_ID, dayId).build()
                val request = androidx.work.OneTimeWorkRequestBuilder<com.kunalv.regenos.ai.GeminiSummaryWorker>()
                    .setInputData(data)
                    .build()
                androidx.work.WorkManager.getInstance(getApplication()).enqueue(request)
            }
        }
    }

    fun logManualNote(content: String) {
        viewModelScope.launch {
            repository.logPing(content, isManual = true)
        }
    }
}
