package com.nguyenminhson.yoheoha.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.ui.screens.dashboard.components.*
import com.nguyenminhson.yoheoha.ui.theme.ScreenBackground
import com.nguyenminhson.yoheoha.ui.theme.TextPrimary
import com.nguyenminhson.yoheoha.ui.theme.TextSecondary
import com.nguyenminhson.yoheoha.ui.viewmodel.DashboardAlertSeverity
import com.nguyenminhson.yoheoha.ui.viewmodel.DashboardAlertState
import com.nguyenminhson.yoheoha.ui.viewmodel.DashboardViewModel
import com.nguyenminhson.yoheoha.ui.viewmodel.SessionViewModel

@Composable
fun DailyDashboardScreen(
    viewModel: DashboardViewModel,
    sessionViewModel: SessionViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.dashboardUiState.collectAsState()
    val nickname by sessionViewModel.userNickname.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    // Trigger snackbar on new message
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            // Khối 1: Header (Contextual Greeting & Progress %)
            item {
                HeaderSection(
                    userNickname = nickname,
                    greeting = state.greeting,
                    messageContent = state.messageContent,
                    progressRate = state.progressRate,
                    totalPoints = state.totalPointsEarned,
                    maxPoints = state.totalMaxPoints,
                    isRefreshing = state.isRefreshing,
                    onRefresh = {
                        sessionViewModel.ensureProfileLoaded()
                        viewModel.loadDashboard(isPullToRefresh = true)
                    }
                )
            }

            // Khối 2: Mini Event Banner (with countdown)
            item {
                MiniEventBanner(
                    event = state.activeMiniEvent,
                    remainingSeconds = state.miniEventRemainingSeconds,
                    onComplete = { eventId -> viewModel.completeMiniEvent(eventId) }
                )
            }

            // Cảnh báo lịch trình / An toàn sức khỏe (nếu có)
            if (state.scheduleWarnings.isNotEmpty() || state.isWeekendSchedule) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.isWeekendSchedule) {
                            Surface(
                                color = Color(0xFFE8F5E9),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "🌿 Hôm nay áp dụng lịch cuối tuần / ngày nghỉ: không chặn giờ làm và ưu tiên vận động phục hồi.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF1B5E20),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        state.scheduleWarnings.forEach { warning ->
                            Surface(
                                color = Color(0xFFFFF3E0),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "⚠️ $warning",
                                    fontSize = 12.sp,
                                    color = Color(0xFFBF360C),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Khối 3: Thẻ đôi Nhiệm vụ phụ theo lượng (Nước & Đi bộ)
            item {
                QuantitativeCards(
                    waterTask = state.waterTask,
                    stepsTask = state.stepsTask,
                    safetyLimits = state.safetyLimits,
                    onAddWater = { amount -> viewModel.drinkWater(amount) },
                    onAddSteps = { amount -> viewModel.addSteps(amount) }
                )
            }

            // Khối 4: Danh sách Task chính
            item {
                MainTasksList(
                    tasks = state.mainTasks,
                    onCheckTask = { taskId -> viewModel.checkTask(taskId) }
                )
            }
        }

        // Floating Vault Widget (Quỹ Lì xì / Rương kho báu)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        ) {
            FloatingVaultWidget(
                vaultPoints = state.vaultPoints,
                isVaultUnlocked = state.isVaultUnlocked,
                justUnlockedVault = state.justUnlockedVault,
                onDismissUnlockDialog = { viewModel.dismissVaultUnlockedDialog() }
            )
        }

        // Snackbar Host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        )

        state.alertDialog?.let { alert ->
            DashboardAlertDialog(
                alert = alert,
                onDismiss = { viewModel.dismissAlertDialog() }
            )
        }
    }
}

@Composable
private fun DashboardAlertDialog(
    alert: DashboardAlertState,
    onDismiss: () -> Unit
) {
    val isWarning = alert.severity == DashboardAlertSeverity.WARNING
    val accentColor = if (isWarning) Color(0xFFE65100) else Color(0xFFC62828)
    val surfaceColor = if (isWarning) Color(0xFFFFF3E0) else Color(0xFFFFEBEE)
    val iconVector = if (isWarning) Icons.Default.WarningAmber else Icons.Default.ErrorOutline

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(38.dp)
            )
        },
        title = {
            Text(
                text = alert.title,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = accentColor,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = surfaceColor,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = alert.message,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                alert.detailNote?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        text = note,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Đã hiểu",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
