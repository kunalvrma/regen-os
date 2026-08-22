package com.kunalv.regenos.lifelog.data.sync

import com.kunalv.regenos.lifelog.data.local.LifelogDao
import com.kunalv.regenos.lifelog.data.local.LifelogDay
import com.kunalv.regenos.lifelog.data.local.LifelogEntry
import com.kunalv.regenos.lifelog.data.remote.DayDto
import com.kunalv.regenos.lifelog.data.remote.EntryDto
import com.kunalv.regenos.lifelog.data.remote.SheetsSyncService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SyncEngine(
    private val lifelogDao: LifelogDao,
    private val syncCheckpointStore: SyncCheckpointStore,
    private val secureConfigStore: SecureConfigStore,
    private val syncService: SheetsSyncService = SheetsSyncService()
) {
    private val syncMutex = Mutex()

    suspend fun performSync(): Boolean = syncMutex.withLock {
        val url = secureConfigStore.appsScriptUrlFlow.first()
        val token = secureConfigStore.appsScriptTokenFlow.first()
        
        if (url.isBlank() || token.isBlank()) {
            return false
        }

        val lastSync = syncCheckpointStore.lastSyncTimestamp.first()
        
        val dirtyDays = withContext(Dispatchers.IO) { lifelogDao.getDirtyDays(lastSync) }
        val dirtyEntries = withContext(Dispatchers.IO) { lifelogDao.getDirtyEntries(lastSync) }
        
        val dirtyDayDtos = dirtyDays.map { day ->
            DayDto(
                dayId = day.dayId,
                startTimestamp = day.startTimestamp,
                endTimestamp = day.endTimestamp,
                status = day.status,
                aiSummaryJson = day.aiSummaryJson,
                mirrorToast = day.mirrorToast,
                lastModifiedAt = day.lastModifiedAt,
                isDeleted = day.isDeleted
            )
        }
        val dirtyEntryDtos = dirtyEntries.map { entry ->
            EntryDto(
                entryId = entry.entryId,
                dayId = entry.dayId,
                timestamp = entry.timestamp,
                entryType = entry.entryType,
                content = entry.content,
                lastModifiedAt = entry.lastModifiedAt,
                isDeleted = entry.isDeleted
            )
        }

        val response = syncService.syncWithAppsScript(
            url = url,
            authToken = token,
            deviceLastSync = lastSync,
            dirtyDays = dirtyDayDtos,
            dirtyEntries = dirtyEntryDtos
        )
        
        if (!response.ok) {
            return false
        }
        
        // Apply server changes using client-side LWW logic
        if (response.serverDays.isNotEmpty()) {
            val allLocalDays = withContext(Dispatchers.IO) { lifelogDao.getAllDays() }.associateBy { it.dayId }
            val winningServerDays = response.serverDays.filter { dto ->
                val local = allLocalDays[dto.dayId]
                local == null || dto.lastModifiedAt > local.lastModifiedAt
            }.map { dto ->
                LifelogDay(
                    dayId = dto.dayId,
                    startTimestamp = dto.startTimestamp,
                    endTimestamp = dto.endTimestamp,
                    status = dto.status,
                    aiSummaryJson = dto.aiSummaryJson,
                    mirrorToast = dto.mirrorToast,
                    lastModifiedAt = dto.lastModifiedAt,
                    isDeleted = dto.isDeleted
                )
            }
            if (winningServerDays.isNotEmpty()) {
                withContext(Dispatchers.IO) { lifelogDao.insertDays(winningServerDays) }
            }
        }
        
        if (response.serverEntries.isNotEmpty()) {
            val allLocalEntries = withContext(Dispatchers.IO) { lifelogDao.getAllEntries() }.associateBy { it.entryId }
            val winningServerEntries = response.serverEntries.filter { dto ->
                val local = allLocalEntries[dto.entryId]
                local == null || dto.lastModifiedAt > local.lastModifiedAt
            }.map { dto ->
                LifelogEntry(
                    entryId = dto.entryId,
                    dayId = dto.dayId,
                    timestamp = dto.timestamp,
                    entryType = dto.entryType,
                    content = dto.content,
                    lastModifiedAt = dto.lastModifiedAt,
                    isDeleted = dto.isDeleted
                )
            }
            if (winningServerEntries.isNotEmpty()) {
                withContext(Dispatchers.IO) { lifelogDao.insertEntries(winningServerEntries) }
            }
        }
        
        if (response.newSyncCheckpoint > 0L) {
            syncCheckpointStore.updateCheckpoint(response.newSyncCheckpoint)
        }
        
        return true
    }
}
