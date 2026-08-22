package com.kunalv.regenos.lifelog

import com.kunalv.regenos.lifelog.data.local.LifelogDay
import com.kunalv.regenos.lifelog.data.local.LifelogEntry
import com.kunalv.regenos.lifelog.data.remote.DayDto
import com.kunalv.regenos.lifelog.data.remote.EntryDto
import com.kunalv.regenos.lifelog.data.remote.SheetsSyncService
import com.kunalv.regenos.lifelog.data.remote.SyncResponse
import com.kunalv.regenos.lifelog.data.sync.SecureConfigStore
import com.kunalv.regenos.lifelog.data.sync.SyncCheckpointStore
import com.kunalv.regenos.lifelog.data.sync.SyncEngine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.*

class SyncEngineTest {
    private lateinit var fakeDao: FakeLifelogDao
    private lateinit var syncCheckpointStore: SyncCheckpointStore
    private lateinit var secureConfigStore: SecureConfigStore
    private lateinit var syncService: SheetsSyncService
    private lateinit var syncEngine: SyncEngine

    @Before
    fun setup() {
        fakeDao = FakeLifelogDao()
        syncCheckpointStore = mock(SyncCheckpointStore::class.java)
        secureConfigStore = mock(SecureConfigStore::class.java)
        syncService = mock(SheetsSyncService::class.java)
        
        `when`(secureConfigStore.appsScriptUrlFlow).thenReturn(flowOf("http://example.com"))
        `when`(secureConfigStore.appsScriptTokenFlow).thenReturn(flowOf("token"))
        `when`(syncCheckpointStore.lastSyncTimestamp).thenReturn(flowOf(1000L))

        syncEngine = SyncEngine(fakeDao, syncCheckpointStore, secureConfigStore, syncService)
    }

    @Test
    fun `test local wins when server data is older`() = runBlocking {
        // Arrange
        val localEntry = LifelogEntry("entry1", "day1", 1000L, "NOTE", "Local content", 2000L, false)
        fakeDao.insertEntry(localEntry) // Local timestamp 2000

        // Server returns the same entry but older timestamp (1500)
        val olderServerEntry = EntryDto("entry1", "day1", 1000L, "NOTE", "Old server content", 1500L, false)
        
        `when`(syncService.syncWithAppsScript(anyString(), anyString(), anyLong(), anyList(), anyList()))
            .thenReturn(SyncResponse(serverEntries = listOf(olderServerEntry), newSyncCheckpoint = 2000L, ok = true))

        // Act
        val result = syncEngine.performSync()

        // Assert
        assertTrue(result)
        assertEquals(1, fakeDao.entries.size)
        // Ensure local content survived
        assertEquals("Local content", fakeDao.entries.first().content)
        assertEquals(2000L, fakeDao.entries.first().lastModifiedAt)
    }

    @Test
    fun `test server wins when server data is newer`() = runBlocking {
        // Arrange
        val localEntry = LifelogEntry("entry1", "day1", 1000L, "NOTE", "Local content", 2000L, false)
        fakeDao.insertEntry(localEntry) // Local timestamp 2000

        // Server returns the same entry but newer timestamp (2500)
        val newerServerEntry = EntryDto("entry1", "day1", 1000L, "NOTE", "New server content", 2500L, false)
        
        `when`(syncService.syncWithAppsScript(anyString(), anyString(), anyLong(), anyList(), anyList()))
            .thenReturn(SyncResponse(serverEntries = listOf(newerServerEntry), newSyncCheckpoint = 2500L, ok = true))

        // Act
        val result = syncEngine.performSync()

        // Assert
        assertTrue(result)
        assertEquals(1, fakeDao.entries.size)
        // Ensure server content overwrote local
        assertEquals("New server content", fakeDao.entries.first().content)
        assertEquals(2500L, fakeDao.entries.first().lastModifiedAt)
    }
}
