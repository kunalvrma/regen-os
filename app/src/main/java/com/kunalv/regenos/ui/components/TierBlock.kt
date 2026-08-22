package com.kunalv.regenos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.kunalv.regenos.ui.theme.*

@Composable
fun TierBlock(
    tierLevel: String,
    label: String,
    items: List<String>
) {
    val typography = LocalRegenTypography.current
    val colors = LocalRegenColors.current

    val (bgColor, textColor) = when (tierLevel) {
        "red" -> colors.redTint to colors.redDeep
        "amber" -> colors.accentTint to colors.accentDeep
        "sage" -> colors.sageTint to colors.sageDeep
        else -> colors.bg to colors.inkFaint
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = typography.labelSmall,
            color = textColor
        )
        Spacer(modifier = Modifier.height(8.dp))
        items.forEach { item ->
            Row(
                modifier = Modifier.padding(bottom = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(colors.ink.copy(alpha = 0.4f))
                )
                Spacer(modifier = Modifier.width(8.dp))

                val annotatedString = buildAnnotatedString {
                    val regex = "\\((.*?)\\)".toRegex()
                    val matches = regex.findAll(item)
                    var lastIndex = 0
                    for (match in matches) {
                        append(item.substring(lastIndex, match.range.first))
                        withStyle(style = SpanStyle(color = colors.inkSoft)) {
                            append(match.value)
                        }
                        lastIndex = match.range.last + 1
                    }
                    if (lastIndex < item.length) {
                        append(item.substring(lastIndex))
                    }
                }

                Text(
                    text = annotatedString,
                    style = typography.bodyMedium,
                    color = colors.ink
                )
            }
        }
    }
}
