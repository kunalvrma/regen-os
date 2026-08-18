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
import com.kunalv.regenos.lifelog.LifelogScreen
import com.kunalv.regenos.lifelog.LifelogScheduler
import com.kunalv.regenos.lifelog.LifelogViewModel
import com.kunalv.regenos.notifications.NotificationScheduler
import com.kunalv.regenos.settings.SettingsScreen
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

        // Schedule lifelog pings
        LifelogScheduler.scheduleNextPing(this)

        val openLifelog = intent.getBooleanExtra("open_lifelog", false)

        setContent {
            RegenOsTheme {
                RegenApp(openLifelog = openLifelog)
            }
        }
    }
}

@Composable
fun RegenApp(
    viewModel: RegenViewModel = viewModel(),
    openLifelog: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifelogViewModel: LifelogViewModel = viewModel()
    var currentTab by remember { mutableIntStateOf(if (openLifelog) 2 else 0) }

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
                2 -> LifelogScreen(viewModel = lifelogViewModel, openQuickLog = openLifelog)
                3 -> SettingsScreen()
            }
        }
    }
}

@Composable
fun RegenBottomBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        color = RegenSurface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabItem("LIVE", 0, selectedTab, onTabSelected)
            TabItem("LIFELOG", 2, selectedTab, onTabSelected)
            TabItem("MAP", 1, selectedTab, onTabSelected)
            TabItem("SETTINGS", 3, selectedTab, onTabSelected)
        }
    }
}

@Composable
private fun TabItem(
    label: String,
    index: Int,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selectedTab == index) RegenAccentTint else Color.Transparent)
            .clickable { onTabSelected(index) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (selectedTab == index) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(RegenAccentDeep)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = LocalRegenTypography.current.labelSmall,
            color = if (selectedTab == index) RegenAccentDeep else RegenInkFaint
        )
    }
}
