package com.kunalv.regenos

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kunalv.regenos.engine.*
import com.kunalv.regenos.notifications.NotificationScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * ViewModel that drives the live view by computing RegenUiState from the clock.
 * Ticks every 15 seconds. Persists workday override in SharedPreferences.
 */
class RegenViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences =
        application.getSharedPreferences("regen_prefs", Application.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(RegenUiState())
    val uiState: StateFlow<RegenUiState> = _uiState.asStateFlow()

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val dayNames = listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday")

    init {
        // Schedule notifications on init
        NotificationScheduler.scheduleAllAlarms(application)
        // Start the tick loop
        viewModelScope.launch {
            while (true) {
                _uiState.value = computeState()
                delay(15_000)
            }
        }
    }

    /** Flip dark mode and remember it. Triggered by long-pressing the ring. */
    fun toggleDarkMode() {
        val next = !_isDarkMode.value
        prefs.edit().putBoolean("dark_mode", next).apply()
        _isDarkMode.value = next
    }

    /** Cycle the work day override: auto → !auto → auto-value → auto */
    fun toggleWorkday() {
        val now = Calendar.getInstance()
        val auto = RegenEngine.autoIsWorkday(now)
        val current = getWorkdayOverride()

        val newOverride: Boolean? = when {
            current == null -> !auto
            current != auto -> auto
            else -> null
        }

        setWorkdayOverride(newOverride)
        _uiState.value = computeState()
    }

    private fun getWorkdayOverride(): Boolean? {
        return if (prefs.contains("workday_override")) {
            prefs.getBoolean("workday_override", false)
        } else null
    }

    private fun setWorkdayOverride(value: Boolean?) {
        if (value == null) {
            prefs.edit().remove("workday_override").apply()
        } else {
            prefs.edit().putBoolean("workday_override", value).apply()
        }
    }

    private fun currentIsWorkday(now: Calendar): Boolean {
        return getWorkdayOverride() ?: RegenEngine.autoIsWorkday(now)
    }

    private fun computeState(): RegenUiState {
        val now = Calendar.getInstance()
        val shifted = RegenEngine.getShiftedMinutes(now)
        val seg = RegenEngine.findSegment(shifted)
        val next = RegenEngine.nextCheckpointAfter(seg)
        val content = if (seg.type == SegmentType.CHECKPOINT) RegenEngine.CARD_CONTENT[seg.id] else null
        val isWork = currentIsWorkday(now)
        val override = getWorkdayOverride()
        val auto = RegenEngine.autoIsWorkday(now)
        val logDay = RegenEngine.logicalDay(now)

        // Clock display
        var h = now.get(Calendar.HOUR_OF_DAY)
        val m = now.get(Calendar.MINUTE)
        val amPm = if (h >= 12) "pm" else "am"
        h = h % 12
        if (h == 0) h = 12
        val clockTime = "$h:${m.toString().padStart(2, '0')}"

        // Day tag
        val dayTag = "${dayNames[logDay]} · ${if (isWork) "workday" else "off day"}"

        // Work toggle text
        val workDayText = if (override == null) {
            "working today: auto (${if (auto) "yes" else "no"})"
        } else {
            "working today: ${if (override) "yes" else "no"} (override)"
        }

        // Blurb
        val blurb = when {
            seg.type == SegmentType.SLEEP -> "nothing's due. the system's off until i wake — that's the point."
            seg.type == SegmentType.OPEN -> {
                val label = if (seg.label == "__WORK__") {
                    if (isWork) "work — nothing due right now" else "open evening"
                } else seg.label
                "nothing due right now. next: ${seg.nextLabel ?: "..."}."
            }
            content != null && seg.id == "midpoint" -> {
                if (isWork) content.blurbWork ?: content.blurb else content.blurbOff ?: content.blurb
            }
            content != null -> content.blurb
            else -> ""
        }

        // Active tiers (including conditionals if day matches)
        val activeTiers = mutableListOf<TierData>()
        if (content != null) {
            activeTiers.addAll(content.tiers)
            content.conditionals?.forEach { cond ->
                if (RegenEngine.testCondition(cond.test, now)) {
                    activeTiers.add(cond.tierData)
                }
            }
        }

        // Badge text
        val badgeText = when (seg.type) {
            SegmentType.CHECKPOINT -> "checkpoint"
            SegmentType.OPEN -> "open"
            SegmentType.SLEEP -> "asleep"
        }

        // Open label for display
        val openLabel = if (seg.type == SegmentType.OPEN) {
            if (seg.label == "__WORK__") {
                if (isWork) "Work — Nothing Due Right Now" else "Open Evening"
            } else {
                seg.label.replaceFirstChar { it.uppercase() }
            }
        } else ""

        // Next checkpoint name
        val nextName = if (next.type == SegmentType.SLEEP) "sleep"
        else RegenEngine.CARD_CONTENT[next.id]?.name?.lowercase() ?: next.label

        return RegenUiState(
            currentSegment = seg,
            checkpointContent = content,
            nextCheckpoint = next,
            nextCheckpointName = nextName,
            clockTime = clockTime,
            clockAmPm = amPm,
            logicalDayName = dayTag,
            isWorkday = isWork,
            isWorkdayOverride = override,
            countdown = RegenEngine.countdownTo(next.start, shifted),
            shiftedMinutes = shifted,
            activeTiers = activeTiers,
            blurb = blurb,
            badgeText = badgeText,
            openLabel = openLabel
        )
    }
}
