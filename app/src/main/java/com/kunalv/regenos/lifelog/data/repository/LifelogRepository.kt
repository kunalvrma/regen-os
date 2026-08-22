package com.kunalv.regenos.lifelog.data.repository

import com.kunalv.regenos.lifelog.data.local.LifelogDao
import com.kunalv.regenos.lifelog.data.local.LifelogDay
import com.kunalv.regenos.lifelog.data.local.LifelogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

class LifelogRepository(private val dao: LifelogDao) {

    val activeDayFlow = dao.observeActiveDay()

    suspend fun getActiveDay(): LifelogDay? = withContext(Dispatchers.IO) {
        dao.getActiveDay()
    }

    suspend fun startNewDay(): Boolean = withContext(Dispatchers.IO) {
        val current = dao.getActiveDay()
        if (current != null) {
            return@withContext false
        }
        
        val now = System.currentTimeMillis()
        val dayId = UUID.randomUUID().toString()
        
        val newDay = LifelogDay(
            dayId = dayId,
            startTimestamp = now,
            endTimestamp = null,
            status = "ACTIVE",
            lastModifiedAt = now
        )
        dao.insertDay(newDay)
        
        val entry = LifelogEntry(
            entryId = UUID.randomUUID().toString(),
            dayId = dayId,
            timestamp = now,
            entryType = "DAY_STARTED",
            content = "DAY STARTED",
            lastModifiedAt = now
        )
        dao.insertEntry(entry)
        
        true
    }

    suspend fun endCurrentDay(aiSummaryJson: String? = null, mirrorToast: String? = null): Boolean = withContext(Dispatchers.IO) {
        val current = dao.getActiveDay() ?: return@withContext false
        
        val now = System.currentTimeMillis()
        val completedDay = current.copy(
            endTimestamp = now,
            status = "COMPLETED",
            aiSummaryJson = aiSummaryJson ?: current.aiSummaryJson,
            mirrorToast = mirrorToast ?: current.mirrorToast,
            lastModifiedAt = now
        )
        dao.insertDay(completedDay)
        
        val entry = LifelogEntry(
            entryId = UUID.randomUUID().toString(),
            dayId = current.dayId,
            timestamp = now,
            entryType = "DAY_ENDED",
            content = "DAY ENDED",
            lastModifiedAt = now
        )
        dao.insertEntry(entry)
        
        true
    }
    
    suspend fun updateDaySummary(dayId: String, aiSummaryJson: String?, mirrorToast: String?) = withContext(Dispatchers.IO) {
        val days = dao.getAllDays().filter { it.dayId == dayId }
        if (days.isNotEmpty()) {
            val day = days.first()
            val updated = day.copy(
                aiSummaryJson = aiSummaryJson,
                mirrorToast = mirrorToast,
                lastModifiedAt = System.currentTimeMillis()
            )
            dao.insertDay(updated)
        }
    }

    suspend fun logPing(content: String, isManual: Boolean = false) = withContext(Dispatchers.IO) {
        val current = dao.getActiveDay()
        val now = System.currentTimeMillis()
        
        val entry = LifelogEntry(
            entryId = UUID.randomUUID().toString(),
            dayId = current?.dayId,
            timestamp = now,
            entryType = if (isManual) "MANUAL_NOTE" else "HOURLY_PING",
            content = content,
            lastModifiedAt = now
        )
        
        dao.insertEntry(entry)
    }
    
    fun observeEntriesForDay(dayId: String) = dao.observeEntriesForDay(dayId)
    
    suspend fun getEntriesForDay(dayId: String) = withContext(Dispatchers.IO) { dao.getEntriesForDay(dayId) }
    
    fun getCompletedDaysPaged() = dao.getCompletedDaysPaged()
}
