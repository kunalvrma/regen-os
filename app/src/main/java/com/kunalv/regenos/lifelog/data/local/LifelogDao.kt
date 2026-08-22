package com.kunalv.regenos.lifelog.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LifelogDao {

    // --- DAY QUERIES ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertDay(day: LifelogDay)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertDays(days: List<LifelogDay>)

    @Query("SELECT * FROM LifelogDay WHERE status = 'ACTIVE' LIMIT 1")
    fun getActiveDay(): LifelogDay?

    @Query("SELECT * FROM LifelogDay WHERE status = 'ACTIVE' LIMIT 1")
    fun observeActiveDay(): Flow<LifelogDay?>

    @Query("SELECT * FROM LifelogDay WHERE status = 'COMPLETED' AND isDeleted = 0 ORDER BY startTimestamp DESC")
    fun getCompletedDaysPaged(): PagingSource<Int, LifelogDay>

    @Query("SELECT * FROM LifelogDay")
    fun getAllDays(): List<LifelogDay>

    // --- ENTRY QUERIES ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertEntry(entry: LifelogEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertEntries(entries: List<LifelogEntry>)

    @Query("SELECT * FROM LifelogEntry WHERE dayId = :dayId AND isDeleted = 0 ORDER BY timestamp ASC")
    fun observeEntriesForDay(dayId: String): Flow<List<LifelogEntry>>

    @Query("SELECT * FROM LifelogEntry WHERE dayId = :dayId AND isDeleted = 0 ORDER BY timestamp ASC")
    fun getEntriesForDay(dayId: String): List<LifelogEntry>

    @Query("SELECT * FROM LifelogEntry")
    fun getAllEntries(): List<LifelogEntry>

    // --- SYNC QUERIES ---

    @Query("SELECT * FROM LifelogDay WHERE lastModifiedAt > :checkpoint")
    fun getDirtyDays(checkpoint: Long): List<LifelogDay>

    @Query("SELECT * FROM LifelogEntry WHERE lastModifiedAt > :checkpoint")
    fun getDirtyEntries(checkpoint: Long): List<LifelogEntry>
}



