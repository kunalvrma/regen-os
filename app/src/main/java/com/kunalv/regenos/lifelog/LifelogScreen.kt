package com.kunalv.regenos.lifelog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kunalv.regenos.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LifelogScreen(
    viewModel: LifelogViewModel,
    openQuickLog: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showQuickLog by remember { mutableStateOf(openQuickLog) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RegenBg)
            .padding(horizontal = 20.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LIFELOG",
                style = LocalRegenTypography.current.titleLarge,
                color = RegenInk
            )

            if (uiState.isSyncing) {
                Text(
                    text = "syncing...",
                    style = LocalRegenTypography.current.labelSmall,
                    color = RegenInkFaint
                )
            } else if (uiState.syncStatus.isNotEmpty()) {
                Text(
                    text = uiState.syncStatus,
                    style = LocalRegenTypography.current.labelSmall,
                    color = RegenInkFaint
                )
            }
        }

        // Quick log button
        Button(
            onClick = { showQuickLog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RegenAccentDeep
            )
        ) {
            Text(
                text = "+ Log what you just did",
                style = LocalRegenTypography.current.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Recent entries
        Text(
            text = "Recent",
            style = LocalRegenTypography.current.labelLarge,
            color = RegenInkFaint
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = RegenAccentDeep)
            }
        } else if (uiState.recentEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No entries yet. Tap above to log.",
                    style = LocalRegenTypography.current.bodyMedium,
                    color = RegenInkFaint
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.recentEntries) { entry ->
                    EntryCard(entry = entry)
                }
            }
        }
    }

    // Quick log modal
    if (showQuickLog) {
        QuickLogModal(
            onDismiss = { showQuickLog = false },
            onSubmit = { text, mood, energy ->
                viewModel.submitEntry(text, mood, energy) {
                    showQuickLog = false
                }
            }
        )
    }
}

@Composable
private fun EntryCard(entry: LifelogEntry) {
    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    val time = timeFormat.format(Date(entry.timestamp))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = RegenSurface
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.activity,
                    style = LocalRegenTypography.current.bodyMedium,
                    color = RegenInk
                )

                Text(
                    text = time.lowercase(),
                    style = LocalRegenTypography.current.labelSmall,
                    color = RegenInkFaint
                )
            }

            // Category and mood tags
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                entry.inferredCategory?.let { cat ->
                    SuggestionChip(
                        onClick = {},
                        label = {
                            Text(
                                text = cat,
                                style = LocalRegenTypography.current.labelSmall
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = RegenAccentTint,
                            labelColor = RegenAccentDeep
                        )
                    )
                }

                entry.mood?.let { mood ->
                    val emoji = when (mood) {
                        Mood.GOOD -> "😊"
                        Mood.NEUTRAL -> "😐"
                        Mood.BAD -> "😔"
                    }
                    Text(
                        text = emoji,
                        style = LocalRegenTypography.current.bodySmall
                    )
                }

                entry.energy?.let { energy ->
                    val emoji = when (energy) {
                        Energy.HIGH -> "🔋"
                        Energy.MEDIUM -> "🔋"
                        Energy.LOW -> "🪫"
                    }
                    Text(
                        text = emoji,
                        style = LocalRegenTypography.current.bodySmall
                    )
                }
            }
        }
    }
}
