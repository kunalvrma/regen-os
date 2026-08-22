package com.kunalv.regenos.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kunalv.regenos.ui.theme.*

@Composable
fun NextCheckpointRow(
    name: String,
    window: String,
    countdown: String
) {
    val typography = LocalRegenTypography.current
    val colors = LocalRegenColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
        color = colors.surfaceAlt,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "NEXT CHECKPOINT",
                    style = typography.mono9,
                    color = colors.inkFaint
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$name · $window",
                    style = typography.titleMedium,
                    color = colors.inkSoft
                )
            }
            Text(
                text = countdown,
                style = typography.mono12,
                color = colors.accentDeep
            )
        }
    }
}
