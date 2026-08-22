package com.kunalv.regenos.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.kunalv.regenos.lifelog.data.sync.SecureConfigStore
import kotlinx.coroutines.flow.first
import com.kunalv.regenos.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("lifelog_prefs", Activity.MODE_PRIVATE)
    
    val secureStore = remember { SecureConfigStore(context) }
    var appsScriptUrl by remember { mutableStateOf("") }
    var geminiKey by remember { mutableStateOf("") }
    
    LaunchedEffect(Unit) {
        appsScriptUrl = secureStore.appsScriptUrlFlow.first()
        geminiKey = secureStore.geminiApiKeyFlow.first()
    }

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var checkpointToneName by remember { mutableStateOf(getToneName(context, "checkpoint_tone")) }
    var lifelogToneName by remember { mutableStateOf(getToneName(context, "lifelog_tone")) }

    val checkpointToneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            if (uri != null) {
                prefs.edit().putString("checkpoint_tone", uri.toString()).apply()
                checkpointToneName = getToneNameFromUri(context, uri)
            }
        }
    }

    val lifelogToneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            if (uri != null) {
                prefs.edit().putString("lifelog_tone", uri.toString()).apply()
                lifelogToneName = getToneNameFromUri(context, uri)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = RegenBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Settings",
                style = LocalRegenTypography.current.titleLarge,
                color = RegenInk
            )
            Spacer(modifier = Modifier.height(32.dp))

            // API Configuration Section
            SettingsSection(title = "API Configuration") {
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text("Gemini API Key") },
                    placeholder = { Text("AIzaSy...") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = appsScriptUrl,
                    onValueChange = { appsScriptUrl = it },
                    label = { Text("Apps Script URL") },
                    placeholder = { Text("https://script.google.com/...") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = {
                        coroutineScope.launch {
                            secureStore.setAppsScriptUrl(appsScriptUrl)
                            secureStore.setGeminiApiKey(geminiKey)
                            snackbarHostState.showSnackbar("Configuration Saved")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("SAVE CONFIGURATION")
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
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

private fun getToneName(context: Context, key: String): String {
    val uriString = context.getSharedPreferences("lifelog_prefs", Context.MODE_PRIVATE)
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

private fun getToneNameFromUri(context: Context, uri: Uri): String {
    return try {
        val ringtone = RingtoneManager.getRingtone(context, uri)
        ringtone.getTitle(context) ?: "Custom"
    } catch (e: Exception) {
        "Custom"
    }
}
