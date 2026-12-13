package com.nguyenminhson.yoheoha.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.data.model.HealthMode
import com.nguyenminhson.yoheoha.ui.components.MetricRow
import com.nguyenminhson.yoheoha.ui.theme.*
import com.nguyenminhson.yoheoha.ui.util.ValidationUtils
import com.nguyenminhson.yoheoha.ui.viewmodel.SessionViewModel

@Composable
fun ProfileScreen(
    sessionViewModel: SessionViewModel,
    onNavigateToEditProfile: () -> Unit,
    onProfileUpdated: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val nickname by sessionViewModel.userNickname.collectAsState()
    val email by sessionViewModel.userEmail.collectAsState()
    val currentProfile by sessionViewModel.currentProfile.collectAsState()
    val isProfileLoading by sessionViewModel.isProfileLoading.collectAsState()
    val profileLoadError by sessionViewModel.profileLoadError.collectAsState()
    val isSavingProfile by sessionViewModel.isSavingProfile.collectAsState()
    val profileSaveFeedback by sessionViewModel.profileSaveFeedback.collectAsState()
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

        Spacer(modifier = Modifier.height(16.dp))

        // Goal Mode & Personalization Quick Editor
        var draftMode by remember(profileState) { mutableStateOf(profileState.healthMode) }
        var draftWorkDays by remember(profileState) { mutableStateOf(profileState.workDays) }
        var draftVegetarian by remember(profileState) { mutableStateOf(profileState.isVegetarian) }
        var draftCanCook by remember(profileState) { mutableStateOf(profileState.canCook) }
        var draftChronic by remember(profileState) { mutableStateOf(profileState.hasChronicCondition) }
        var draftAllergies by remember(profileState) { mutableStateOf(profileState.allergies.joinToString(", ")) }
        var draftBudget by remember(profileState) { mutableStateOf(profileState.dailyBudgetVnd?.toString() ?: "") }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Mục tiêu & Tùy chọn cá nhân hóa",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = HealthyGreenDark
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (draftChronic || profileState.medicalWarning != null) {
                    Surface(
                        color = StepsOrangeLight,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "⚠️ ${profileState.medicalWarning ?: ValidationUtils.CHRONIC_MEDICAL_WARNING}",
                            fontSize = 11.sp,
                            color = Color(0xFFBF360C),
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                HealthMode.entries.forEach { mode ->
                    val isSelected = (if (draftChronic) HealthMode.HEALTHY_NEUTRAL else draftMode) == mode
                    val isLocked = draftChronic && mode != HealthMode.HEALTHY_NEUTRAL
                    Surface(
                        onClick = { if (!isLocked) draftMode = mode },
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isLocked -> Color(0xFFF5F5F5)
                            isSelected -> HealthyGreenLight
                            else -> Color(0xFFFAFAFA)
                        },
                        border = if (isSelected) BorderStroke(1.dp, HealthyGreenPrimary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = mode.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isLocked) TextSecondary else if (isSelected) HealthyGreenDark else TextPrimary
                            )
                            Text(text = mode.description, fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Ngày làm việc / học", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(1 to "T2", 2 to "T3", 3 to "T4", 4 to "T5", 5 to "T6", 6 to "T7", 7 to "CN").forEach { (dayNum, label) ->
                        val selected = dayNum in draftWorkDays
                        Surface(
                            onClick = {
                                draftWorkDays = if (dayNum in draftWorkDays) {
                                    draftWorkDays - dayNum
                                } else {
                                    (draftWorkDays + dayNum).sorted()
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) HealthyGreenPrimary else Color(0xFFF1F3F2),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else TextSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Bệnh lý nền mãn tính", fontSize = 13.sp, color = TextPrimary)
                    Switch(
                        checked = draftChronic,
                        onCheckedChange = {
                            draftChronic = it
                            if (it) draftMode = HealthMode.HEALTHY_NEUTRAL
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ăn chay", fontSize = 13.sp, color = TextPrimary)
                    Switch(checked = draftVegetarian, onCheckedChange = { draftVegetarian = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Tự nấu ăn", fontSize = 13.sp, color = TextPrimary)
                    Switch(checked = draftCanCook, onCheckedChange = { draftCanCook = it })
                }

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = draftAllergies,
                    onValueChange = { draftAllergies = it },
                    label = { Text("Dị ứng thực phẩm (cách nhau dấu phẩy)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = draftBudget,
                    onValueChange = { draftBudget = it.filter { ch -> ch.isDigit() }.take(8) },
                    label = { Text("Ngân sách ăn uống/ngày (VNĐ)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                profileSaveFeedback?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(msg, fontSize = 12.sp, color = HealthyGreenDark, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val allergiesList = draftAllergies.split(",", ";")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinct()
                            .take(15)
                        sessionViewModel.updatePreferencesQuick(
                            healthMode = draftMode,
                            workDays = draftWorkDays,
                            isVegetarian = draftVegetarian,
                            canCook = draftCanCook,
                            hasChronicCondition = draftChronic,
                            allergies = allergiesList,
                            dailyBudgetVnd = draftBudget.toIntOrNull(),
                            onSaved = onProfileUpdated
                        )
                    },
                    enabled = !isSavingProfile,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = HealthyGreenPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (isSavingProfile) "Đang đồng bộ..." else "Lưu mục tiêu & Đồng bộ lịch hôm nay",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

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
