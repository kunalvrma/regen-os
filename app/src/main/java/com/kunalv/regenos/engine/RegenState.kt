package com.kunalv.regenos.engine

/** UI state for the live screen, computed from the current time and engine data. */
data class RegenUiState(
    val currentSegment: Segment = RegenEngine.SEGMENTS[0],
    val checkpointContent: CheckpointContent? = null,
    val nextCheckpoint: Segment = RegenEngine.SEGMENTS[2],
    val nextCheckpointName: String = "forge",
    val clockTime: String = "--:--",
    val clockAmPm: String = "--",
    val logicalDayName: String = "loading",
    val isWorkday: Boolean = true,
    val isWorkdayOverride: Boolean? = null,
    val countdown: String = "...",
    val shiftedMinutes: Int = 720,
    val activeTiers: List<TierData> = emptyList(),
    val blurb: String = "",
    val badgeText: String = "checkpoint",
    val openLabel: String = ""
)
