package com.kunalv.regenos.lifelog

import androidx.paging.PagingSource
import com.kunalv.regenos.lifelog.data.local.LifelogDao
import com.kunalv.regenos.lifelog.data.local.LifelogDay
import com.kunalv.regenos.lifelog.data.local.LifelogEntry
import com.kunalv.regenos.lifelog.data.repository.LifelogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class LifelogRepositoryTest {

    private lateinit var fakeDao: FakeLifelogDao
    private lateinit var repository: LifelogRepository

    @Before
    fun setup() {
        fakeDao = FakeLifelogDao()
        repository = LifelogRepository(fakeDao)
    }

    @Test
    fun `test double start is rejected`() = runBlocking {
        // Arrange
        val existingDay = LifelogDay("id1", 1000L, null, "ACTIVE", null, null, 1000L, false)
        fakeDao.insertDay(existingDay)

        // Act
        val result = repository.startNewDay()

        // Assert
        assertFalse("Second startNewDay should be rejected", result)
        assertEquals("Only one day should exist", 1, fakeDao.days.size)
    }

    @Test
    fun `test orphaned ping gets null dayId`() = runBlocking {
        // Arrange (No active day)

        // Act
        repository.logPing("hello")

        // Assert
        assertEquals(1, fakeDao.entries.size)
        val entry = fakeDao.entries.first()
        assertNull("Orphaned ping should have null dayId", entry.dayId)
        assertEquals("hello", entry.content)
        assertEquals("HOURLY_PING", entry.entryType)
    }
}

class FakeLifelogDao : LifelogDao {
    val days = mutableListOf<LifelogDay>()
    val entries = mutableListOf<LifelogEntry>()

    override fun insertDay(day: LifelogDay) {
        val idx = days.indexOfFirst { it.dayId == day.dayId }
        if (idx >= 0) days[idx] = day else days.add(day)
    }

    override fun insertDays(days: List<LifelogDay>) {
        days.forEach { insertDay(it) }
    }

    override fun getActiveDay(): LifelogDay? {
        return days.firstOrNull { it.status == "ACTIVE" }
    }

    override fun observeActiveDay(): Flow<LifelogDay?> {
        return flowOf(getActiveDay())
    }

    override fun getCompletedDaysPaged(): PagingSource<Int, LifelogDay> {
        throw NotImplementedError()
    }

    override fun insertEntry(entry: LifelogEntry) {
        val idx = entries.indexOfFirst { it.entryId == entry.entryId }
        if (idx >= 0) entries[idx] = entry else entries.add(entry)
    }

    override fun insertEntries(entries: List<LifelogEntry>) {
        entries.forEach { insertEntry(it) }
    }

    override fun observeEntriesForDay(dayId: String): Flow<List<LifelogEntry>> {
        return flowOf(entries.filter { it.dayId == dayId })
    }

    override fun getEntriesForDay(dayId: String): List<LifelogEntry> {
        return entries.filter { it.dayId == dayId }
    }

    override fun getDirtyDays(lastSync: Long): List<LifelogDay> {
        return days.filter { it.lastModifiedAt > lastSync }
    }

    override fun getDirtyEntries(lastSync: Long): List<LifelogEntry> {
        return entries.filter { it.lastModifiedAt > lastSync }
    }

    override fun getAllDays(): List<LifelogDay> = days
    override fun getAllEntries(): List<LifelogEntry> = entries
}


