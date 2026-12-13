package com.nguyenminhson.yoheoha.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.ui.components.MetricRow
import com.nguyenminhson.yoheoha.ui.theme.*
import com.nguyenminhson.yoheoha.ui.util.ValidationUtils
import com.nguyenminhson.yoheoha.ui.viewmodel.SessionViewModel

@Composable
fun ProfileScreen(
    sessionViewModel: SessionViewModel,
    onNavigateToEditProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nickname by sessionViewModel.userNickname.collectAsState()
    val email by sessionViewModel.userEmail.collectAsState()
    val currentProfile by sessionViewModel.currentProfile.collectAsState()
    val isProfileLoading by sessionViewModel.isProfileLoading.collectAsState()
    val profileLoadError by sessionViewModel.profileLoadError.collectAsState()
    val profileState by sessionViewModel.profileUiState.collectAsState()

    LaunchedEffect(Unit) {
        sessionViewModel.ensureProfileLoaded()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Avatar & Name Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = HealthyGreenLight,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = HealthyGreenPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = nickname,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                if (email.isNotBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (currentProfile == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isProfileLoading) {
                        CircularProgressIndicator(color = HealthyGreenPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Đang tải hồ sơ cá nhân...",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    } else {
                        Text(
                            text = profileLoadError ?: "Chưa tải được thông tin hồ sơ từ máy chủ.",
                            color = TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { sessionViewModel.loadUserProfile() },
                            colors = ButtonDefaults.buttonColors(containerColor = HealthyGreenPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Thử tải lại hồ sơ")
                        }
                    }
                }
            }
            return@Column
        }

        // Metrics Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Thông tin thể trạng & Sức khỏe",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = HealthyGreenDark
                )
                Spacer(modifier = Modifier.height(12.dp))

                val birthDateFormatted = ValidationUtils.formatDisplayDate(profileState.birthDateInput)
                val birthAndAge = if (birthDateFormatted.isNotEmpty()) {
                    "$birthDateFormatted (${profileState.age} tuổi)"
                } else if (profileState.age > 0) {
                    "${profileState.age} tuổi"
                } else {
                    "Chưa thiết lập"
                }

                MetricRow("Ngày sinh & Tuổi", birthAndAge, TextPrimary)
                MetricRow("BMI (Chuẩn Châu Á)", "${profileState.bmi} • ${profileState.bmiCategory}", HealthyGreenPrimary)
                MetricRow("BMR (Cơ bản)", "${profileState.bmr.toInt()} kcal", Color(0xFFE65100))
                MetricRow("TDEE (Năng lượng tiêu hao)", "${profileState.tdee.toInt()} kcal", Color(0xFFD81B60))
                if (profileState.targetCalories > 0) {
                    MetricRow("Mục tiêu Calorie", "${profileState.targetCalories} kcal", Color(0xFF2E7D32))
                }
                MetricRow("Mục tiêu nước", "${profileState.waterTargetMl} ml", WaterBlue)
                MetricRow("Mục tiêu bước", "${profileState.stepTarget} bước", StepsOrange)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Schedule Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Thời gian biểu sinh học",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = HealthyGreenDark
                )
                Spacer(modifier = Modifier.height(12.dp))

                MetricRow("Giờ thức dậy", profileState.wakeTime, TextPrimary)
                MetricRow("Bắt đầu đi làm / đi học", profileState.workStartTime, TextPrimary)
                MetricRow("Tan học / làm về đến nhà", profileState.workEndTime, TextPrimary)
                MetricRow("Giờ đi ngủ", profileState.sleepTime, TextPrimary)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedButton(
            onClick = {
                onNavigateToEditProfile()
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Cập nhật lại thông số thể trạng")
        }
    }
}
