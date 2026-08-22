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
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ArrowBack
import com.kunalv.regenos.lifelog.ui.active.ActiveDayScreen
import com.kunalv.regenos.lifelog.ui.active.ActiveDayViewModel
import com.kunalv.regenos.lifelog.ui.timemachine.TimeMachineScreen
import com.kunalv.regenos.lifelog.ui.timemachine.TimeMachineViewModel
import com.kunalv.regenos.lifelog.alarm.LifelogAlarmScheduler
import android.provider.Settings
import android.content.Intent
import android.net.Uri
import android.app.AlarmManager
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


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(android.content.Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:")
                }
                startActivity(intent)
            }
        }
        
        // Schedule alarms on every launch
        NotificationScheduler.scheduleAllAlarms(this)

        // Request battery exemption prompt if needed (can be triggered by a specific flow, but we can do it here for now or just when starting day)


        val openLifelog = intent.getBooleanExtra("open_lifelog", false)

        setContent {
            RegenOsTheme {
                RegenApp(openLifelog = openLifelog)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegenApp(
    viewModel: RegenViewModel = viewModel(),
    openLifelog: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeDayViewModel: ActiveDayViewModel = viewModel()
    val timeMachineViewModel: TimeMachineViewModel = viewModel()
    var showTimeMachine by remember { mutableStateOf(false) }
    var currentTab by remember { mutableIntStateOf(if (openLifelog) 2 else 0) }
    
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = RegenSurface,
                modifier = Modifier.width(280.dp)
            ) {
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = "REGEN OS",
                    style = LocalRegenTypography.current.titleMedium,
                    color = RegenInk,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
                HorizontalDivider(color = RegenInkFaint.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(16.dp))
                
                NavigationDrawerItem(
                    label = { Text("Settings", style = LocalRegenTypography.current.bodyMedium) },
                    selected = currentTab == 3,
                    onClick = { 
                        currentTab = 3
                        scope.launch { drawerState.close() }
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = RegenAccentTint,
                        selectedTextColor = RegenAccentDeep,
                        unselectedTextColor = RegenInk
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                
                NavigationDrawerItem(
                    label = { Text("About Us", style = LocalRegenTypography.current.bodyMedium) },
                    selected = false,
                    onClick = { /* Placeholder */ },
                    colors = NavigationDrawerItemDefaults.colors(unselectedTextColor = RegenInk),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                
                NavigationDrawerItem(
                    label = { Text("FAQ", style = LocalRegenTypography.current.bodyMedium) },
                    selected = false,
                    onClick = { /* Placeholder */ },
                    colors = NavigationDrawerItemDefaults.colors(unselectedTextColor = RegenInk),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                
                NavigationDrawerItem(
                    label = { Text("Privacy Policy", style = LocalRegenTypography.current.bodyMedium) },
                    selected = false,
                    onClick = { /* Placeholder */ },
                    colors = NavigationDrawerItemDefaults.colors(unselectedTextColor = RegenInk),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "v1.1.0",
                    style = LocalRegenTypography.current.labelSmall,
                    color = RegenInkFaint,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    ) {
        Scaffold(
            containerColor = RegenBg,
            topBar = {
                if (currentTab != 3) {
                    TopAppBar(
                        title = { },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Menu", tint = RegenInk)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                    )
                } else {
                    TopAppBar(
                        title = { },
                        navigationIcon = {
                            IconButton(onClick = { currentTab = 0 }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = RegenInk)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                    )
                }
            },
            bottomBar = {
                if (currentTab != 3) {
                    RegenBottomBar(
                        selectedTab = currentTab,
                        onTabSelected = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                when (currentTab) {
                    0 -> LiveScreen(
                        state = uiState,
                        onToggleWorkday = { viewModel.toggleWorkday() }
                    )
                    1 -> BirdsEyeScreen()
                    2 -> {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { showTimeMachine = !showTimeMachine }) {
                                    Text(if (showTimeMachine) "Go to Active Day" else "Time Machine")
                                }
                            }
                            if (showTimeMachine) {
                                TimeMachineScreen(viewModel = timeMachineViewModel)
                            } else {
                                ActiveDayScreen(viewModel = activeDayViewModel)
                            }
                        }
                    }
                    3 -> SettingsScreen()
                }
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
