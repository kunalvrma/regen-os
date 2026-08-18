package com.kunalv.regenos.lifelog

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class LifelogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val activity: String,
    val mood: Mood? = null,
    val energy: Energy? = null,
    val inferredCategory: String? = null,
    val inferredContext: String? = null,
    val synced: Boolean = false
)

@Serializable
enum class Mood { GOOD, NEUTRAL, BAD }

@Serializable
enum class Energy { HIGH, MEDIUM, LOW }

data class ParsedActivity(
    val activity: String,
    val category: String?,
    val mood: Mood?,
    val energy: Energy?
)

@Serializable
data class MissedPing(
    val timestamp: Long,
    val acknowledged: Boolean = false
)

data class SleepPeriod(
    val startTimestamp: Long,
    val endTimestamp: Long,
    val durationHours: Float
)

data class ActivityBlock(
    val category: String,
    val startTimestamp: Long,
    val endTimestamp: Long,
    val entries: List<LifelogEntry>
)
