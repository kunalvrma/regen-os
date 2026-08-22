package com.kunalv.regenos.lifelog.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class DayDto(
    val dayId: String,
    val startTimestamp: Long,
    val endTimestamp: Long? = null,
    val status: String,
    val aiSummaryJson: String? = null,
    val mirrorToast: String? = null,
    val lastModifiedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class EntryDto(
    val entryId: String,
    val dayId: String?,
    val timestamp: Long,
    val entryType: String,
    val content: String,
    val lastModifiedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncRequest(
    val deviceLastSync: Long,
    val authToken: String,
    val days: List<DayDto>,
    val entries: List<EntryDto>
)

@Serializable
data class SyncResponse(
    val serverDays: List<DayDto> = emptyList(),
    val serverEntries: List<EntryDto> = emptyList(),
    val newSyncCheckpoint: Long = 0L,
    val ok: Boolean = false,
    val error: String? = null
)

