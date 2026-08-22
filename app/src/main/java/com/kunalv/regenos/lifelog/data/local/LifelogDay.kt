package com.kunalv.regenos.lifelog.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
@Entity(
    tableName = "LifelogDay",
    indices = [Index(value = ["status", "startTimestamp"])]
)
data class LifelogDay(
    @PrimaryKey val dayId: String,
    val startTimestamp: Long,
    val endTimestamp: Long? = null,
    val status: String, // "ACTIVE" or "COMPLETED"
    val aiSummaryJson: String? = null,
    val mirrorToast: String? = null,
    val lastModifiedAt: Long,
    val isDeleted: Boolean = false
)


