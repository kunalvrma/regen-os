package com.kunalv.regenos.lifelog.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
@Entity(
    tableName = "LifelogEntry",
    foreignKeys = [
        ForeignKey(
            entity = LifelogDay::class,
            parentColumns = ["dayId"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["dayId"])]
)
data class LifelogEntry(
    @PrimaryKey val entryId: String,
    val dayId: String?,
    val timestamp: Long,
    val entryType: String, // "DAY_STARTED", "DAY_ENDED", "HOURLY_PING", "MANUAL_NOTE"
    val content: String,
    val lastModifiedAt: Long,
    val isDeleted: Boolean = false
)


