package com.kunalv.regenos

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kunalv.regenos.notifications.NotificationScheduler
import com.kunalv.regenos.ui.screens.BirdsEyeScreen
import com.kunalv.regenos.ui.screens.LiveScreen
import com.kunalv.regenos.ui.theme.*

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                NotificationScheduler.scheduleAllAlarms(this)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Schedule alarms on every launch
        NotificationScheduler.scheduleAllAlarms(this)

        setContent {
            RegenOsTheme {
                RegenApp()
            }
        }
    }
}

@Composable
fun RegenApp(viewModel: RegenViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = RegenBg,
        bottomBar = {
            RegenBottomBar(
                selectedTab = currentTab,
                onTabSelected = { currentTab = it }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                0 -> LiveScreen(
                    state = uiState,
                    onToggleWorkday = { viewModel.toggleWorkday() }
                )
                1 -> BirdsEyeScreen()
            }
        }
    }
}

@Composable
fun RegenBottomBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val typography = LocalRegenTypography.current

    Surface(
        color = RegenSurface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live tab
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selectedTab == 0) RegenAccentTint else Color.Transparent)
                    .clickable { onTabSelected(0) }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (selectedTab == 0) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(RegenAccentDeep)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = "LIVE",
                    style = typography.labelLarge,
                    color = if (selectedTab == 0) RegenAccentDeep else RegenInkFaint
                )
            }

            // Bird's-eye tab
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selectedTab == 1) RegenAccentTint else Color.Transparent)
                    .clickable { onTabSelected(1) }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (selectedTab == 1) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(RegenAccentDeep)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = "BIRD'S-EYE",
                    style = typography.labelLarge,
                    color = if (selectedTab == 1) RegenAccentDeep else RegenInkFaint
                )
            }
        }
    }
}
