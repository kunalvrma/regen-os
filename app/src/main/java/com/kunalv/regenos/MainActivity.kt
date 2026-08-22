package com.kunalv.regenos

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.kunalv.regenos.ui.screens.SplashScreen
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
            // Hoisted above the theme so the dark-mode flip repaints everything.
            val vm: RegenViewModel = viewModel()
            val isDark by vm.isDarkMode.collectAsStateWithLifecycle()

            RegenOsTheme(darkTheme = isDark) {
                // Saveable so a rotation doesn't replay the splash.
                var splashDone by rememberSaveable { mutableStateOf(false) }

                Crossfade(
                    targetState = splashDone,
                    animationSpec = tween(420),
                    label = "splashHandoff"
                ) { done ->
                    if (done) {
                        RegenApp(viewModel = vm)
                    } else {
                        SplashScreen(onFinished = { splashDone = true })
                    }
                }
            }
        }
    }
}

@Composable
fun RegenApp(viewModel: RegenViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalRegenColors.current
    var currentTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = colors.bg,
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
                    onToggleWorkday = { viewModel.toggleWorkday() },
                    onToggleDarkMode = { viewModel.toggleDarkMode() }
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
    val colors = LocalRegenColors.current

    Surface(
        color = colors.surface,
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
                    .background(if (selectedTab == 0) colors.accentTint else Color.Transparent)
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
                            .background(colors.accentDeep)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = "LIVE",
                    style = typography.labelLarge,
                    color = if (selectedTab == 0) colors.accentDeep else colors.inkFaint
                )
            }

            // Bird's-eye tab
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selectedTab == 1) colors.accentTint else Color.Transparent)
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
                            .background(colors.accentDeep)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = "BIRD'S-EYE",
                    style = typography.labelLarge,
                    color = if (selectedTab == 1) colors.accentDeep else colors.inkFaint
                )
            }
        }
    }
}
