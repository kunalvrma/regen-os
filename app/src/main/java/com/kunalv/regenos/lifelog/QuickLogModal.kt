package com.kunalv.regenos.lifelog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kunalv.regenos.ui.theme.*

@Composable
fun QuickLogModal(
    onDismiss: () -> Unit,
    onSubmit: (text: String, mood: Mood?, energy: Energy?) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf<Mood?>(null) }
    var selectedEnergy by remember { mutableStateOf<Energy?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = RegenSurface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "What did you do?",
                    style = LocalRegenTypography.current.titleLarge,
                    color = RegenInk
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Text input
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    placeholder = {
                        Text(
                            "woke up, made coffee, coded...",
                            color = RegenInkFaint
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (text.isNotBlank()) {
                                isSubmitting = true
                                onSubmit(text, selectedMood, selectedEnergy)
                            }
                        }
                    ),
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RegenAccentDeep,
                        unfocusedBorderColor = RegenInkFaint.copy(alpha = 0.3f),
                        cursorColor = RegenAccentDeep
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Mood selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mood:",
                        style = LocalRegenTypography.current.bodyMedium,
                        color = RegenInkFaint
                    )

                    MoodChip(
                        emoji = "😊",
                        label = "good",
                        selected = selectedMood == Mood.GOOD,
                        onClick = { selectedMood = if (selectedMood == Mood.GOOD) null else Mood.GOOD }
                    )

                    MoodChip(
                        emoji = "😐",
                        label = "neutral",
                        selected = selectedMood == Mood.NEUTRAL,
                        onClick = { selectedMood = if (selectedMood == Mood.NEUTRAL) null else Mood.NEUTRAL }
                    )

                    MoodChip(
                        emoji = "😔",
                        label = "bad",
                        selected = selectedMood == Mood.BAD,
                        onClick = { selectedMood = if (selectedMood == Mood.BAD) null else Mood.BAD }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Energy selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Energy:",
                        style = LocalRegenTypography.current.bodyMedium,
                        color = RegenInkFaint
                    )

                    MoodChip(
                        emoji = "🔋",
                        label = "high",
                        selected = selectedEnergy == Energy.HIGH,
                        onClick = { selectedEnergy = if (selectedEnergy == Energy.HIGH) null else Energy.HIGH }
                    )

                    MoodChip(
                        emoji = "🔋",
                        label = "med",
                        selected = selectedEnergy == Energy.MEDIUM,
                        onClick = { selectedEnergy = if (selectedEnergy == Energy.MEDIUM) null else Energy.MEDIUM }
                    )

                    MoodChip(
                        emoji = "🪫",
                        label = "low",
                        selected = selectedEnergy == Energy.LOW,
                        onClick = { selectedEnergy = if (selectedEnergy == Energy.LOW) null else Energy.LOW }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Skip", color = RegenInkFaint)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            if (text.isNotBlank()) {
                                isSubmitting = true
                                onSubmit(text, selectedMood, selectedEnergy)
                            }
                        },
                        enabled = text.isNotBlank() && !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RegenAccentDeep,
                            disabledContainerColor = RegenInkFaint.copy(alpha = 0.2f)
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = RegenBg
                            )
                        } else {
                            Text("Log")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodChip(
    emoji: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) RegenAccentTint else RegenInkFaint.copy(alpha = 0.1f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = emoji)
        Text(
            text = label,
            style = LocalRegenTypography.current.labelSmall,
            color = if (selected) RegenAccentDeep else RegenInkFaint
        )
    }
}
