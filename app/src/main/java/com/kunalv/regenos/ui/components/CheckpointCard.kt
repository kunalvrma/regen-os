package com.kunalv.regenos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kunalv.regenos.engine.SegmentType
import com.kunalv.regenos.engine.TierData
import com.kunalv.regenos.ui.theme.*

@Composable
fun CheckpointCard(
    segmentType: String,
    checkpointName: String,
    window: String,
    blurb: String,
    order: Int?,
    totalCheckpoints: Int = 6,
    tiers: List<TierData>,
    badgeText: String,
    isActive: Boolean
) {
    val typography = LocalRegenTypography.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(22.dp))
            .background(RegenSurface, RoundedCornerShape(22.dp))
            .border(1.dp, Color(0x0A17181C), RoundedCornerShape(22.dp))
            .padding(horizontal = 26.dp, vertical = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isActive) RegenAccentTint else Color(0xFFF6F5F2))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(RegenAccentDeep)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = badgeText.uppercase(),
                    style = typography.labelLarge,
                    color = if (isActive) RegenAccentDeep else RegenInkFaint
                )
            }
            
            if (order != null) {
                Text(
                    text = "${order.toString().padStart(2, '0')} / ${totalCheckpoints.toString().padStart(2, '0')}",
                    style = typography.labelLarge,
                    color = RegenInkFaint
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(text = checkpointName, style = typography.headlineMedium, color = RegenInk)
        Text(text = window, style = typography.labelMedium, color = RegenAccentDeep)
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(text = blurb, style = typography.bodyLarge, color = RegenInkSoft)
        
        if (segmentType == SegmentType.CHECKPOINT.name && tiers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tiers.forEach { tier ->
                    TierBlock(
                        tierLevel = tier.level.name.lowercase(),
                        label = tier.label,
                        items = tier.items
                    )
                }
            }
        }
    }
}
