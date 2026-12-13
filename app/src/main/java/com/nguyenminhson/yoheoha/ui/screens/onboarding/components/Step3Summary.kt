package com.nguyenminhson.yoheoha.ui.screens.onboarding.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.data.model.HealthMode
import com.nguyenminhson.yoheoha.data.model.ProfileDto
import com.nguyenminhson.yoheoha.ui.components.MetricRow
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenDark
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenLight
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenPrimary
import com.nguyenminhson.yoheoha.ui.theme.StepsOrange
import com.nguyenminhson.yoheoha.ui.theme.StepsOrangeLight
import com.nguyenminhson.yoheoha.ui.theme.TextPrimary
import com.nguyenminhson.yoheoha.ui.theme.TextSecondary
import com.nguyenminhson.yoheoha.ui.theme.WaterBlue
import com.nguyenminhson.yoheoha.ui.viewmodel.OnboardingUiState
import com.nguyenminhson.yoheoha.ui.viewmodel.OnboardingViewModel

@Composable
fun Step3Summary(
    state: OnboardingUiState,
    viewModel: OnboardingViewModel,
    onFinish: (ProfileDto) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Mục tiêu & Hồ sơ Thể trạng",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = HealthyGreenDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Chọn chế độ phù hợp để hệ thống sinh lịch bữa ăn và vận động cá nhân hóa:",
                fontSize = 12.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            state.medicalWarning?.let { warning ->
                Surface(
                    color = StepsOrangeLight,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = "⚠️ $warning",
                        color = Color(0xFFBF360C),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            HealthMode.entries.forEach { mode ->
                val isSelected = state.selectedHealthMode == mode
                val isRecommended = state.recommendedHealthMode == mode
                val isLocked = state.hasChronicCondition && mode != HealthMode.HEALTHY_NEUTRAL

                Surface(
                    onClick = { if (!isLocked) viewModel.setHealthMode(mode) },
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isLocked -> Color(0xFFF5F5F5)
                        isSelected -> HealthyGreenLight
                        else -> Color(0xFFFAFAFA)
                    },
                    border = if (isSelected) BorderStroke(1.5.dp, HealthyGreenPrimary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = mode.label,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isLocked) TextSecondary else if (isSelected) HealthyGreenDark else TextPrimary
                            )
                            if (isRecommended && !state.hasChronicCondition) {
                                Surface(
                                    color = HealthyGreenPrimary,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Gợi ý cho bạn",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = mode.description,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.dailyBudgetInput,
                onValueChange = { viewModel.setDailyBudgetInput(it) },
                label = { Text("Ngân sách ăn uống/ngày (VNĐ - tùy chọn)") },
                placeholder = { Text("Ví dụ: 120000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(14.dp))

            val bmiColor = when (state.bmiCategoryKey) {
                "UNDERWEIGHT" -> Color(0xFF0288D1)
                "NORMAL" -> HealthyGreenPrimary
                "OVERWEIGHT" -> Color(0xFFFFA000)
                "OBESE_I" -> Color(0xFFEF6C00)
                else -> Color(0xFFD32F2F)
            }

            MetricRow("Chỉ số BMI (Chuẩn Châu Á)", "${state.bmi} • ${state.bmiCategory}", bmiColor)
            MetricRow("BMR / TDEE", "${state.bmr.toInt()} / ${state.tdee.toInt()} kcal", Color(0xFFD81B60))
            MetricRow("Mục tiêu Calo (${state.selectedHealthMode.label})", "${state.targetCalories} kcal/ngày", HealthyGreenDark)
            val split = state.calorieSplit
            val splitSummary = if (split.snack > 0) {
                "Sáng ${split.breakfast} • Trưa ${split.lunch} • Phụ ${split.snack} • Tối ${split.dinner}"
            } else {
                "Sáng ${split.breakfast} • Trưa ${split.lunch} • Tối ${split.dinner}"
            }
            MetricRow("Phân bổ bữa (kcal)", splitSummary, TextPrimary)
            MetricRow("Lượng nước khuyến nghị", "${state.waterTargetMl} ml/ngày", WaterBlue)
            MetricRow("Mục tiêu bước chân", "${state.stepTarget} bước/ngày", StepsOrange)

            Spacer(modifier = Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { viewModel.goToOnboardingStep(2) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Sửa giờ giấc", fontSize = 13.sp)
                }

                Button(
                    onClick = { viewModel.submitOnboarding(onSuccess = onFinish) },
                    modifier = Modifier.weight(1.6f),
                    enabled = !state.isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = HealthyGreenPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Bắt đầu ngay 🎉", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
