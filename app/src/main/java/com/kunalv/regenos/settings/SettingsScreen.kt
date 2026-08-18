package com.kunalv.regenos.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kunalv.regenos.lifelog.LifelogRepository
import com.kunalv.regenos.ui.theme.*

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("lifelog_prefs", Activity.MODE_PRIVATE)
    val repository = LifelogRepository(context)

    var appsScriptUrl by remember { mutableStateOf(repository.appsScriptUrl ?: "") }
    var geminiApiKey by remember { mutableStateOf(repository.geminiApiKey ?: "") }
    var checkpointToneName by remember { mutableStateOf(getToneName(context, "checkpoint_tone")) }
    var lifelogToneName by remember { mutableStateOf(getToneName(context, "lifelog_tone")) }

    // Tone pickers
    val checkpointToneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            uri?.let {
                prefs.edit().putString("checkpoint_tone", it.toString()).apply()
                checkpointToneName = getToneNameFromUri(context, it)
            }
        }
    }

    val lifelogToneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            uri?.let {
                prefs.edit().putString("lifelog_tone", it.toString()).apply()
                lifelogToneName = getToneNameFromUri(context, it)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RegenBg)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Text(
            text = "SETTINGS",
            style = LocalRegenTypography.current.titleLarge,
            color = RegenInk,
            modifier = Modifier.padding(top = 24.dp, bottom = 24.dp)
        )

        // Notification Tones Section
        SettingsSection(title = "Notification Tones") {
            SettingsItem(
                label = "Checkpoint Reminder",
                value = checkpointToneName,
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Checkpoint Reminder Tone")
                    }
                    checkpointToneLauncher.launch(intent)
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            SettingsItem(
                label = "Lifelog Prompt",
                value = lifelogToneName,
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Lifelog Prompt Tone")
                    }
                    lifelogToneLauncher.launch(intent)
                }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // API Configuration Section
        SettingsSection(title = "API Configuration") {
            OutlinedTextField(
                value = appsScriptUrl,
                onValueChange = {
                    appsScriptUrl = it
                    repository.appsScriptUrl = it
                },
                label = { Text("Apps Script URL") },
                placeholder = { Text("https://script.google.com/...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegenAccentDeep,
                    unfocusedBorderColor = RegenInkFaint.copy(alpha = 0.3f)
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = geminiApiKey,
                onValueChange = {
                    geminiApiKey = it
                    repository.geminiApiKey = it
                },
                label = { Text("Gemini API Key (optional)") },
                placeholder = { Text("AI-powered activity parsing") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegenAccentDeep,
                    unfocusedBorderColor = RegenInkFaint.copy(alpha = 0.3f)
                )
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Info
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = RegenAccentTint
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Text(
                    text = "Gemini API enables smart parsing of your entries.",
                    style = LocalRegenTypography.current.bodySmall,
                    color = RegenAccentDeep
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Example: \"woke up, made coffee, coded\" → 3 separate entries with inferred categories.",
                    style = LocalRegenTypography.current.labelSmall,
                    color = RegenAccentDeep.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = LocalRegenTypography.current.labelLarge,
            color = RegenInkFaint,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        content()
    }
}

@Composable
private fun SettingsItem(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        color = RegenSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = LocalRegenTypography.current.bodyMedium,
                color = RegenInk
            )
            Text(
                text = value,
                style = LocalRegenTypography.current.bodySmall,
                color = RegenInkFaint
            )
        }
    }
}

private fun getToneName(context: android.content.Context, key: String): String {
    val uriString = context.getSharedPreferences("lifelog_prefs", android.content.Context.MODE_PRIVATE)
        .getString(key, null)
    return if (uriString.isNullOrEmpty()) {
        "Default"
    } else {
        try {
            val uri = Uri.parse(uriString)
            getToneNameFromUri(context, uri)
        } catch (e: Exception) {
            "Default"
        }
    }
}

private fun getToneNameFromUri(context: android.content.Context, uri: Uri): String {
    return try {
        val ringtone = RingtoneManager.getRingtone(context, uri)
        ringtone.getTitle(context) ?: "Custom"
    } catch (e: Exception) {
        "Custom"
    }
}
