package com.kunalv.regenos.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The full regen/os palette. Read via [LocalRegenColors] so a theme flip
 * repaints every screen — same pattern as [LocalRegenTypography].
 */
data class RegenColors(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val line: Color,
    val border: Color,
    val badgeMuted: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentTint: Color,
    val red: Color,
    val redDeep: Color,
    val redTint: Color,
    val sage: Color,
    val sageDeep: Color,
    val sageTint: Color,
    val ringTrack: Color,
    val ringOpen: Color,
    val ringSleep: Color,
    val ringMarkerCore: Color,
    val isDark: Boolean
)

/** The original warm light palette, ported from the web version. */
val LightRegenColors = RegenColors(
    bg = Color(0xFFF6F5F2),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0x8CFFFFFF),
    ink = Color(0xFF17181C),
    inkSoft = Color(0xFF6B6C74),
    inkFaint = Color(0xFFA2A3AC),
    line = Color(0x1217181C),
    border = Color(0x0A17181C),
    badgeMuted = Color(0xFFF6F5F2),
    accent = Color(0xFFD98E2B),
    accentDeep = Color(0xFF9C6018),
    accentTint = Color(0x21D98E2B),
    red = Color(0xFFE1544A),
    redDeep = Color(0xFFB23A31),
    redTint = Color(0x1AE1544A),
    sage = Color(0xFF3FA66B),
    sageDeep = Color(0xFF2C7A4E),
    sageTint = Color(0x1A3FA66B),
    ringTrack = Color(0x1417181C),
    ringOpen = Color(0x2417181C),
    ringSleep = Color(0x2E17181C),
    ringMarkerCore = Color(0xFFFFFFFF),
    isDark = false
)

/**
 * Dark palette. Not an inversion: the warm cast is kept, and every "Deep"
 * role is *brightened* rather than darkened — those are used as emphasis
 * text, so the light theme's dark variants would disappear on near-black.
 */
val DarkRegenColors = RegenColors(
    bg = Color(0xFF141518),
    surface = Color(0xFF1D1F23),
    surfaceAlt = Color(0x8C23262C),
    ink = Color(0xFFF0EFEB),
    inkSoft = Color(0xFFA8A9B0),
    inkFaint = Color(0xFF6E6F77),
    line = Color(0x1FFFFFFF),
    border = Color(0x14FFFFFF),
    badgeMuted = Color(0xFF23262C),
    accent = Color(0xFFE8A23D),
    accentDeep = Color(0xFFF0B45C),
    accentTint = Color(0x2EE8A23D),
    red = Color(0xFFEC6259),
    redDeep = Color(0xFFF58A82),
    redTint = Color(0x26EC6259),
    sage = Color(0xFF4FBF7E),
    sageDeep = Color(0xFF7FD9A3),
    sageTint = Color(0x264FBF7E),
    ringTrack = Color(0x1FFFFFFF),
    ringOpen = Color(0x33FFFFFF),
    ringSleep = Color(0x3DFFFFFF),
    ringMarkerCore = Color(0xFF1D1F23),
    isDark = true
)

val LocalRegenColors = staticCompositionLocalOf { LightRegenColors }
