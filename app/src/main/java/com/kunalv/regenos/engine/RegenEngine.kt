package com.kunalv.regenos.engine

import java.util.Calendar

/** The type of a time segment in the daily loop. */
enum class SegmentType { CHECKPOINT, OPEN, SLEEP }

/** Tier severity levels for checkpoint items. */
enum class TierLevel { RED, AMBER, SAGE }

/** A time segment in the 24-hour loop. Times are in minutes from midnight, noon-shifted. */
data class Segment(
    val id: String,
    val type: SegmentType,
    val start: Int,
    val end: Int,
    val label: String,
    val window: String = "",
    val order: Int? = null,
    val nextLabel: String? = null
)

/** A group of items at a specific tier level within a checkpoint. */
data class TierData(
    val level: TierLevel,
    val label: String,
    val items: List<String>
)

/** A conditional tier that only appears on certain days. */
data class ConditionalTier(
    val test: String,
    val tierData: TierData
)

/** Content to display for a checkpoint segment. */
data class CheckpointContent(
    val name: String,
    val blurb: String = "",
    val blurbWork: String? = null,
    val blurbOff: String? = null,
    val tiers: List<TierData>,
    val conditionals: List<ConditionalTier>? = null
)

/**
 * The core regen/os engine. Holds all segment data, checkpoint content,
 * and time math functions. Direct port of the web version's JS logic.
 */
object RegenEngine {
    const val TOTAL_CHECKPOINTS = 6

    val SEGMENTS = listOf(
        Segment("morning", SegmentType.CHECKPOINT, 720, 840, "morning", "12:00 – 2:00 pm", 1),
        Segment("open1", SegmentType.OPEN, 840, 1020, "open — my own time", nextLabel = "forge"),
        Segment("forge", SegmentType.CHECKPOINT, 1020, 1080, "forge", "5:00 – 6:00 pm", 2),
        Segment("reset", SegmentType.CHECKPOINT, 1080, 1110, "reset", "6:00 – 6:30 pm", 3),
        Segment("work1", SegmentType.OPEN, 1110, 1350, "__WORK__", nextLabel = "midpoint"),
        Segment("midpoint", SegmentType.CHECKPOINT, 1350, 1380, "midpoint", "10:30 – 11:00 pm", 4),
        Segment("work2", SegmentType.OPEN, 1380, 1590, "__WORK__", nextLabel = "wind-down"),
        Segment("buffer", SegmentType.OPEN, 1590, 1650, "open — winding down soon", nextLabel = "wind-down"),
        Segment("winddown", SegmentType.CHECKPOINT, 1650, 1680, "wind-down", "3:30 – 4:00 am", 5),
        Segment("sleep", SegmentType.SLEEP, 1680, 2160, "sleep", "4:00 am – 12:00 pm", 6)
    )

    val CARD_CONTENT = mapOf(
        "morning" to CheckpointContent(
            name = "Morning",
            blurb = "wake, fuel, done. two hours, then nothing until the gym.",
            tiers = listOf(
                TierData(TierLevel.RED, "never skip", listOf(
                    "minoxidil — dose 1, dry scalp, 1ml temples + crown",
                    "10 min direct sunlight (my only circadian anchor on this schedule)",
                    "meal 1 — protein-forward"
                )),
                TierData(TierLevel.AMBER, "if convenient", listOf(
                    "b12 sublingual + brahma rasayanam — right on waking, both need 10 min before food",
                    "protein stack a — unflavoured pea + creatine, into coffee or dahi",
                    "omega-3 · vitamin c · spirulina · bhringaraj asava"
                )),
                TierData(TierLevel.SAGE, "optional", listOf("oil pull"))
            )
        ),
        "forge" to CheckpointContent(
            name = "Forge",
            blurb = "combat engine's window. i don't touch session content here — that log runs itself.",
            tiers = listOf(
                TierData(TierLevel.RED, "never skip", listOf(
                    "today's combat engine session (rest days count too — the slot still happens)",
                    "figure-4 + hip flexor + glute bridge, before every session"
                )),
                TierData(TierLevel.AMBER, "if convenient", listOf(
                    "zinc + probiotic, post-session — no tea for an hour after",
                    "protein stack b — chocolate pea, shaker, within 45 min of finishing"
                ))
            )
        ),
        "reset" to CheckpointContent(
            name = "Reset",
            blurb = "shower, folded into what i'm already doing before work.",
            tiers = listOf(
                TierData(TierLevel.AMBER, "if convenient", listOf(
                    "2% salicylic wash → hydra spray",
                    "deo spray — armpits & feet",
                    "accel spray — scalp, from the fridge"
                ))
            ),
            conditionals = listOf(
                ConditionalTier("tuefri", TierData(TierLevel.SAGE, "tue / fri only", listOf(
                    "oil — about an hour before this, roughly during forge, before heading out",
                    "selsun shampoo in this wash",
                    "treatment comb — pre-bath oiling only"
                )))
            )
        ),
        "midpoint" to CheckpointContent(
            name = "Midpoint",
            blurbWork = "commute home, eat, commute back. ten minutes each way.",
            blurbOff = "dinner at home. no commute tonight.",
            tiers = listOf(
                TierData(TierLevel.RED, "never skip", listOf(
                    "meal 2 — main meal, close out today's protein"
                )),
                TierData(TierLevel.AMBER, "if convenient", listOf(
                    "bhringaraj asava",
                    "protein stack c — only if i'm short today, unflavoured into dal or dahi"
                ))
            )
        ),
        "winddown" to CheckpointContent(
            name = "Wind\u2011Down",
            blurb = "last stop. after this the day is closed, whatever i missed stays missed.",
            tiers = listOf(
                TierData(TierLevel.RED, "never skip", listOf(
                    "minoxidil — dose 2, scalp",
                    "magnesium glycinate"
                )),
                TierData(TierLevel.AMBER, "if convenient", listOf(
                    "rasayan vati",
                    "warm milk"
                )),
                TierData(TierLevel.SAGE, "optional", listOf("3–4 walnuts"))
            ),
            conditionals = listOf(
                ConditionalTier("sunday", TierData(TierLevel.AMBER, "sunday only", listOf(
                    "d3 60k iu sachet — the week's dose"
                )))
            )
        )
    )

    /** Convert current time to shifted minutes (noon-based, 720–2160 range). */
    fun getShiftedMinutes(cal: Calendar): Int {
        val raw = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (raw < 720) raw + 1440 else raw
    }

    /** Get the logical day of week (0=Sunday), adjusted for the noon boundary. */
    fun logicalDay(cal: Calendar): Int {
        val raw = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        var day = cal.get(Calendar.DAY_OF_WEEK) - 1 // Calendar.SUNDAY=1, so -1 gives 0=Sunday
        if (raw < 720) {
            day = (day - 1 + 7) % 7
        }
        return day
    }

    /** Check if the current logical day is a workday (Mon–Fri). */
    fun autoIsWorkday(cal: Calendar): Boolean {
        val day = logicalDay(cal)
        return day in 1..5
    }

    /** Test a conditional rule against the current logical day. */
    fun testCondition(test: String, cal: Calendar): Boolean {
        val day = logicalDay(cal)
        return when (test) {
            "tuefri" -> day == 2 || day == 5
            "sunday" -> day == 0
            else -> false
        }
    }

    /** Find which segment the given shifted minute falls into. */
    fun findSegment(shiftedMin: Int): Segment {
        return SEGMENTS.find { shiftedMin >= it.start && shiftedMin < it.end } ?: SEGMENTS.last()
    }

    /** Find the next checkpoint or sleep segment after the given segment. */
    fun nextCheckpointAfter(seg: Segment): Segment {
        val idx = SEGMENTS.indexOf(seg)
        if (idx == -1) return SEGMENTS.first { it.type == SegmentType.CHECKPOINT }
        for (i in 1..SEGMENTS.size) {
            val cand = SEGMENTS[(idx + i) % SEGMENTS.size]
            if (cand.type == SegmentType.CHECKPOINT || cand.type == SegmentType.SLEEP) return cand
        }
        return seg
    }

    /** Format a countdown string from current shifted minute to a target start time. */
    fun countdownTo(targetStart: Int, shiftedMin: Int): String {
        var diff = targetStart - shiftedMin
        if (diff < 0) diff += 1440
        val h = diff / 60
        val m = diff % 60
        return if (h > 0) "in ${h}h ${m}m" else "in ${m}m"
    }

    /** Get the red-tier items summary for a checkpoint (used in notifications). */
    fun getRedTierSummary(checkpointId: String): String {
        val content = CARD_CONTENT[checkpointId] ?: return ""
        return content.tiers
            .filter { it.level == TierLevel.RED }
            .flatMap { it.items }
            .joinToString(", ")
    }
}
