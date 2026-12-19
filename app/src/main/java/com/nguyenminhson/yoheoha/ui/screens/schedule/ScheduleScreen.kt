package com.nguyenminhson.yoheoha.ui.screens.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.data.model.HealthMode
import com.nguyenminhson.yoheoha.ui.theme.*
import com.nguyenminhson.yoheoha.ui.viewmodel.DashboardViewModel

@Composable
fun ScheduleScreen(
    dashboardViewModel: DashboardViewModel,
    modifier: Modifier = Modifier
) {
    val state by dashboardViewModel.dashboardUiState.collectAsState()
    var selectedDayIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (state.weeklyPlan == null && !state.isWeeklyPlanLoading) {
            dashboardViewModel.loadWeeklyPlan()
        }
        if (state.weeklyStats == null && !state.isWeeklyStatsLoading) {
            dashboardViewModel.loadWeeklyStats()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lịch trình 7 ngày & Kỷ luật",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = HealthyGreenDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Lịch trình sinh học cá nhân hóa cho cả tuần (T2 – CN)",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = {
                        dashboardViewModel.loadWeeklyPlan()
                        dashboardViewModel.loadWeeklyStats()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Làm mới lịch tuần",
                        tint = HealthyGreenPrimary
                    )
                }
            }
        }

        // Personalized 7-day planner section
        item {
            val plan = state.weeklyPlan
            when {
                state.isWeeklyPlanLoading && plan == null -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = HealthyGreenPrimary)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Đang tạo lịch sinh hoạt 7 ngày...", fontSize = 13.sp, color = TextSecondary)
                        }
                    }
                }
                state.weeklyPlanError != null && plan == null -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = state.weeklyPlanError ?: "Không tải được lịch trình tuần",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { dashboardViewModel.loadWeeklyPlan() },
                                colors = ButtonDefaults.buttonColors(containerColor = HealthyGreenPrimary)
                            ) {
                                Text("Thử lại")
                            }
                        }
                    }
                }
                plan != null && plan.days.isNotEmpty() -> {
                    val safeIndex = selectedDayIndex.coerceIn(0, plan.days.lastIndex)
                    val selectedDay = plan.days[safeIndex]
                    val mode = HealthMode.fromApi(plan.effectiveHealthMode)

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = HealthyGreenLight,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Chế độ áp dụng: ${mode.label}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HealthyGreenDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        // 7-day selector row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            plan.days.forEachIndexed { idx, day ->
                                val shortLabel = if (day.dayOfWeek == 7) "CN" else "T${day.dayOfWeek + 1}"
                                val isSelected = idx == safeIndex
                                Surface(
                                    onClick = { selectedDayIndex = idx },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isSelected -> HealthyGreenPrimary
                                        day.isWeekendSchedule -> Color(0xFFE8F5E9)
                                        else -> Color.White
                                    },
                                    border = if (!isSelected) BorderStroke(1.dp, BorderSubtle) else null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = shortLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else TextPrimary
                                        )
                                        Text(
                                            text = day.date.takeLast(2),
                                            fontSize = 10.sp,
                                            color = if (isSelected) Color.White.copy(alpha = 0.85f) else TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // Selected day header & warnings
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${selectedDay.dayLabel} (${selectedDay.date})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = HealthyGreenDark
                                    )
                                    Surface(
                                        color = if (selectedDay.isWeekendSchedule) HealthyGreenLight else Color(0xFFF3F4F6),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (selectedDay.isWeekendSchedule) "Lịch cuối tuần / Nghỉ ngơi" else "Ngày làm việc",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selectedDay.isWeekendSchedule) HealthyGreenDark else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (selectedDay.warnings.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    selectedDay.warnings.forEach { w ->
                                        Surface(
                                            color = StepsOrangeLight,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "⚠️ $w",
                                                fontSize = 11.sp,
                                                color = Color(0xFFBF360C),
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                selectedDay.tasks.forEach { task ->
                                    HorizontalDivider(color = Color(0xFFF1F1F1))
                                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = task.taskName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = TextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${task.startTime} – ${task.endTime}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = HealthyGreenPrimary
                                            )
                                        }
                                        val kcal = task.metadata?.caloriesHint
                                        val isOptional = task.metadata?.isRequired == false
                                        if (kcal != null || isOptional) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (kcal != null && kcal > 0) {
                                                    Text(
                                                        text = "~$kcal kcal",
                                                        fontSize = 11.sp,
                                                        color = Color(0xFFE65100),
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                                if (isOptional) {
                                                    Text(
                                                        text = "• Tùy chọn",
                                                        fontSize = 11.sp,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                        task.displayTip?.let { tip ->
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = tip,
                                                fontSize = 11.sp,
                                                color = TextSecondary,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            val stats = state.weeklyStats
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = HealthyGreenPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Tổng kết kỷ luật tuần này",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = HealthyGreenDark
                            )
                        }
                        if (stats != null && stats.weekStartDate.isNotBlank()) {
                            Text(
                                text = "${stats.weekStartDate.takeLast(2)}/${stats.weekStartDate.substring(5, 7)} – ${stats.weekEndDate.takeLast(2)}/${stats.weekEndDate.substring(5, 7)}",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when {
                        state.isWeeklyStatsLoading && stats == null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = HealthyGreenPrimary,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }
                        state.weeklyStatsError != null && stats == null -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.weeklyStatsError ?: "Không tải được thống kê tuần",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = { dashboardViewModel.loadWeeklyStats() }) {
                                    Text("Thử lại", fontSize = 12.sp)
                                }
                            }
                        }
                        stats != null -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                stats.days.forEach { day ->
                                    val circleBg = when (day.status) {
                                        "COMPLETED" -> HealthyGreenLight
                                        "PARTIAL" -> StepsOrangeLight
                                        "TODAY_IN_PROGRESS" -> WaterBlueLight
                                        "MISSED" -> Color(0xFFFFEBEE)
                                        else -> Color.White
                                    }
                                    val borderStroke = when (day.status) {
                                        "TODAY_IN_PROGRESS" -> BorderStroke(1.5.dp, WaterBlue)
                                        "FUTURE", "INACTIVE" -> BorderStroke(1.dp, BorderSubtle)
                                        else -> null
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            day.dayLabel,
                                            fontSize = 11.sp,
                                            fontWeight = if (day.status == "TODAY_IN_PROGRESS") FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (day.status == "TODAY_IN_PROGRESS") WaterBlue else TextSecondary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Surface(
                                            modifier = Modifier.size(32.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            color = circleBg,
                                            border = borderStroke
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                when (day.status) {
                                                    "COMPLETED" -> Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = "Hoàn thành",
                                                        tint = HealthyGreenPrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    "PARTIAL" -> Text(
                                                        "${day.completionRate.toInt()}%",
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = StepsOrange
                                                    )
                                                    "TODAY_IN_PROGRESS" -> Icon(
                                                        Icons.Default.Schedule,
                                                        contentDescription = "Hôm nay",
                                                        tint = WaterBlue,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    "MISSED" -> Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Bỏ lỡ",
                                                        tint = Color(0xFFD32F2F),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    else -> Text("•", color = TextSecondary, fontSize = 14.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = Color(0xFFF1F1F1))
                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                "• Chuỗi kỷ luật (Streak): ${stats.currentStreak} ngày liên tiếp 🔥",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "• Hoàn thành trung bình tuần: ${stats.averageCompletionRate}% (${stats.activeDaysCount} ngày hoạt động)",
                                fontSize = 13.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "• Check-in đúng giờ (x2): ${stats.onTimeCheckInRate}% (${stats.totalMainChecksInWeek} lượt check)",
                                fontSize = 13.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "• Nước TB: ${stats.averageWaterMl} ml/ngày • Bước chân TB: ${stats.averageSteps} bước/ngày",
                                fontSize = 13.sp,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
