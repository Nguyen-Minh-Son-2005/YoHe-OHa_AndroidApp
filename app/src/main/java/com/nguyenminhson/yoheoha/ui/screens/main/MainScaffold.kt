package com.nguyenminhson.yoheoha.ui.screens.main

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.notification.TaskNotificationHelper
import com.nguyenminhson.yoheoha.ui.screens.dashboard.DailyDashboardScreen
import com.nguyenminhson.yoheoha.ui.screens.profile.ProfileScreen
import com.nguyenminhson.yoheoha.ui.screens.schedule.ScheduleScreen
import com.nguyenminhson.yoheoha.ui.screens.settings.SettingsScreen
import com.nguyenminhson.yoheoha.ui.theme.*
import com.nguyenminhson.yoheoha.ui.viewmodel.DashboardViewModel
import com.nguyenminhson.yoheoha.ui.viewmodel.SessionViewModel
import com.nguyenminhson.yoheoha.ui.viewmodel.SettingsViewModel

sealed class NavigationTab(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : NavigationTab("dashboard", "Nhiệm vụ", Icons.Default.CheckCircle)
    object Schedule : NavigationTab("schedule", "Lịch tuần", Icons.Default.DateRange)
    object Profile : NavigationTab("profile", "Cá nhân", Icons.Default.Person)
    object Settings : NavigationTab("settings", "Cài đặt", Icons.Default.Settings)
}

@Composable
fun MainScaffold(
    sessionViewModel: SessionViewModel,
    dashboardViewModel: DashboardViewModel,
    settingsViewModel: SettingsViewModel,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToAuth: () -> Unit
) {
    var currentTab by remember { mutableStateOf<NavigationTab>(NavigationTab.Dashboard) }
    var isBottomBarVisible by remember { mutableStateOf(true) }
    val currentProfile by sessionViewModel.currentProfile.collectAsState()
    val notificationsEnabled by settingsViewModel.notificationsEnabled.collectAsState()
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            settingsViewModel.rescheduleTodayFromCache()
        }
    }

    LaunchedEffect(Unit) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            notificationsEnabled &&
            !settingsViewModel.hasAskedNotificationPermission() &&
            !TaskNotificationHelper.hasNotificationPermission(context)
        ) {
            settingsViewModel.markNotificationPermissionAsked()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(currentProfile) {
        dashboardViewModel.syncHealthSafetyLimits(currentProfile)
        if (currentProfile != null) {
            dashboardViewModel.loadDashboard()
        }
    }

    val tabs = listOf(
        NavigationTab.Dashboard,
        NavigationTab.Schedule,
        NavigationTab.Profile,
        NavigationTab.Settings
    )

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = isBottomBarVisible,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp,
                    modifier = Modifier.clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                ) {
                    tabs.forEach { tab ->
                        val isSelected = currentTab.route == tab.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    tint = if (isSelected) HealthyGreenPrimary else TextSecondary
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    color = if (isSelected) HealthyGreenPrimary else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 11.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = HealthyGreenLight
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                NavigationTab.Dashboard -> DailyDashboardScreen(
                    viewModel = dashboardViewModel,
                    sessionViewModel = sessionViewModel
                )
                NavigationTab.Schedule -> ScheduleScreen(
                    dashboardViewModel = dashboardViewModel
                )
                NavigationTab.Profile -> ProfileScreen(
                    sessionViewModel = sessionViewModel,
                    onNavigateToEditProfile = onNavigateToOnboarding,
                    onProfileUpdated = {
                        dashboardViewModel.loadDashboard()
                        dashboardViewModel.loadWeeklyPlan()
                    }
                )
                NavigationTab.Settings -> SettingsScreen(
                    settingsViewModel = settingsViewModel,
                    sessionViewModel = sessionViewModel,
                    onLogout = onNavigateToAuth
                )
            }

            SmallFloatingActionButton(
                onClick = { isBottomBarVisible = !isBottomBarVisible },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 12.dp),
                containerColor = Color.White.copy(alpha = 0.9f),
                contentColor = TextSecondary
            ) {
                Icon(
                    imageVector = if (isBottomBarVisible) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                    contentDescription = "Thu gọn/Mở rộng điều hướng",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
