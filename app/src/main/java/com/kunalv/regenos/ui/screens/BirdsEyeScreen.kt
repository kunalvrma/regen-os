package com.kunalv.regenos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kunalv.regenos.engine.RegenEngine
import com.kunalv.regenos.engine.SegmentType
import com.kunalv.regenos.ui.components.TierBlock
import com.kunalv.regenos.ui.theme.*

/**
 * Bird's-eye view: the whole daily loop unrolled.
 * Shows every checkpoint, every tier, every conditional — always, regardless of day.
 */
@Composable
fun BirdsEyeScreen() {
    val typography = LocalRegenTypography.current
    val colors = LocalRegenColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 30.dp)
    ) {
        Text(
            text = "every block, every dose, every recipe — the whole loop, unrolled. this doesn't move with the clock, the live view already does that.",
            style = typography.bodyLarge,
            color = colors.inkSoft,
            lineHeight = typography.bodyLarge.lineHeight
        )

        Spacer(modifier = Modifier.height(24.dp))

        RegenEngine.SEGMENTS.forEach { segment ->
            when (segment.type) {
                SegmentType.OPEN -> {
                    val text = if (segment.label == "__WORK__") {
                        "↳ work block — nothing due"
                    } else {
                        "↳ ${segment.label}"
                    }
                    Text(
                        text = text,
                        style = typography.labelMedium,
                        color = colors.inkFaint,
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 2.dp)
                    )
                }

                SegmentType.SLEEP -> {
                    HorizontalDivider(color = colors.line, thickness = 1.dp)
                    Column(modifier = Modifier.padding(vertical = 16.dp, horizontal = 2.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row {
                                Text(
                                    text = "0${segment.order} ",
                                    style = typography.labelLarge,
                                    color = colors.inkFaint
                                )
                                Text(
                                    text = "Sleep",
                                    style = typography.headlineSmall,
                                    color = colors.ink
                                )
                            }
                            Text(
                                text = segment.window,
                                style = typography.labelMedium,
                                color = colors.accentDeep
                            )
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(
                            text = "nothing's due. the system's off until i wake — that's the point.",
                            style = typography.bodySmall,
                            color = colors.inkSoft
                        )
                    }
                }

                SegmentType.CHECKPOINT -> {
                    val content = RegenEngine.CARD_CONTENT[segment.id] ?: return@forEach
                    val blurb = if (segment.id == "midpoint") {
                        content.blurbWork ?: content.blurb
                    } else content.blurb

                    HorizontalDivider(color = colors.line, thickness = 1.dp)
                    Column(modifier = Modifier.padding(vertical = 16.dp, horizontal = 2.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row {
                                Text(
                                    text = "0${segment.order} ",
                                    style = typography.labelLarge,
                                    color = colors.inkFaint
                                )
                                Text(
                                    text = content.name,
                                    style = typography.headlineSmall,
                                    color = colors.ink
                                )
                            }
                            Text(
                                text = segment.window,
                                style = typography.labelMedium,
                                color = colors.accentDeep
                            )
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(
                            text = blurb,
                            style = typography.bodySmall,
                            color = colors.inkSoft
                        )
                        // Show off-day variant for midpoint
                        if (segment.id == "midpoint" && content.blurbOff != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "off day: ${content.blurbOff}",
                                style = typography.bodySmall,
                                color = colors.inkFaint
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // All tiers
                        content.tiers.forEach { tier ->
                            TierBlock(
                                tierLevel = tier.level.name.lowercase(),
                                label = tier.label,
                                items = tier.items
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // All conditionals (bird's-eye always shows them, labeled with day)
                        content.conditionals?.forEach { conditional ->
                            TierBlock(
                                tierLevel = conditional.tierData.level.name.lowercase(),
                                label = conditional.tierData.label,
                                items = conditional.tierData.items
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }

        // Formulations section
        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(color = colors.line, thickness = 1.dp)
        Spacer(modifier = Modifier.height(16.dp))

        Text(text = "Formulations", style = typography.headlineSmall, color = colors.ink)
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = "batch restock, not daily — not a checkpoint.",
            style = typography.bodySmall,
            color = colors.inkSoft
        )

        Spacer(modifier = Modifier.height(16.dp))

        val formulas = listOf(
            "deo" to "alum 5–10g in 100ml ro water · daily · shelf",
            "hydra" to "glycerin 10% · rose water 20% · water 70% · daily · shelf",
            "accel" to "strong green tea + 3–5 drops peppermint oil · daily · fridge",
            "treatment" to "mustard oil · neem · 10 drops tea tree · tue/fri · shelf"
        )

        formulas.forEach { (name, recipe) ->
            Row(modifier = Modifier.padding(vertical = 6.dp)) {
                Text(
                    text = name,
                    style = typography.labelMedium,
                    color = colors.ink,
                    modifier = Modifier.width(84.dp)
                )
                Text(
                    text = recipe,
                    style = typography.bodySmall,
                    color = colors.inkSoft
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}
