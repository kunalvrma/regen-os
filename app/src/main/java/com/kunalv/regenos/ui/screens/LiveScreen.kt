package com.kunalv.regenos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kunalv.regenos.engine.RegenUiState
import com.kunalv.regenos.engine.SegmentType
import com.kunalv.regenos.ui.components.CheckpointCard
import com.kunalv.regenos.ui.components.NextCheckpointRow
import com.kunalv.regenos.ui.components.RingView
import com.kunalv.regenos.ui.theme.*

@Composable
fun LiveScreen(
    state: RegenUiState = RegenUiState(),
    onToggleWorkday: () -> Unit = {},
    onToggleDarkMode: () -> Unit = {}
) {
    val typography = LocalRegenTypography.current
    val colors = LocalRegenColors.current
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Status pill
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(text = "LIVE", style = typography.labelSmall, color = colors.inkFaint)
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Wordmark
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.ink)) { append("regen") }
                withStyle(SpanStyle(color = colors.accent)) { append("/os") }
            },
            style = typography.displayLarge
        )
        Spacer(modifier = Modifier.height(9.dp))
        Text(
            text = "if i miss one checkpoint, the rest still runs.",
            style = typography.bodyLarge,
            color = colors.inkSoft
        )

        Spacer(modifier = Modifier.height(30.dp))

        // Ring with clock overlay. Long-press the loop to flip day/night.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleDarkMode()
                    }
                )
            }
        ) {
            RingView(shiftedMinutes = state.shiftedMinutes)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = buildAnnotatedString {
                        append(state.clockTime)
                        withStyle(SpanStyle(fontSize = 11.sp, color = colors.inkFaint)) {
                            append(state.clockAmPm)
                        }
                    },
                    style = typography.mono25,
                    color = colors.ink
                )
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = state.logicalDayName.uppercase(),
                    style = typography.mono9,
                    color = colors.inkFaint
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Work day toggle
        val isOverride = state.isWorkdayOverride != null
        val toggleBg = if (isOverride) colors.accentTint else colors.surface
        val toggleTextColor = if (isOverride) colors.accentDeep else colors.inkSoft

        val toggleText = if (state.isWorkdayOverride == null) {
            "working today: auto (${if (state.isWorkday) "yes" else "no"})"
        } else {
            "working today: ${if (state.isWorkdayOverride) "yes" else "no"} (override)"
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(toggleBg)
                .clickable { onToggleWorkday() }
                .padding(horizontal = 18.dp, vertical = 9.dp)
        ) {
            Text(
                text = toggleText.lowercase(),
                style = typography.labelSmall,
                color = toggleTextColor
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Current checkpoint card
        val displayName = when (state.currentSegment.type) {
            SegmentType.CHECKPOINT -> state.checkpointContent?.name ?: state.currentSegment.label
            SegmentType.SLEEP -> "Sleep"
            SegmentType.OPEN -> state.openLabel
        }

        CheckpointCard(
            segmentType = state.currentSegment.type.name,
            checkpointName = displayName,
            window = state.currentSegment.window,
            blurb = state.blurb,
            order = state.currentSegment.order,
            totalCheckpoints = 6,
            tiers = state.activeTiers,
            badgeText = state.badgeText,
            isActive = state.currentSegment.type == SegmentType.CHECKPOINT
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Next checkpoint row
        NextCheckpointRow(
            name = state.nextCheckpointName,
            window = state.nextCheckpoint.window,
            countdown = state.countdown
        )
    }
}
