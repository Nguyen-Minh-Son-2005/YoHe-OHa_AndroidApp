package com.nguyenminhson.yoheoha.ui.screens.onboarding.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.data.model.ProfileDto
import com.nguyenminhson.yoheoha.ui.components.MetricRow
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenDark
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenPrimary
import com.nguyenminhson.yoheoha.ui.theme.StepsOrange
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
                text = "Hồ sơ Thể trạng Hoàn chỉnh",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = HealthyGreenDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Chỉ số dựa trên nhân trắc học châu Á 5 mức và phương trình Mifflin-St Jeor:",
                fontSize = 12.sp,
                color = TextSecondary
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
            MetricRow("BMR (Trao đổi chất cơ bản)", "${state.bmr.toInt()} kcal/ngày", Color(0xFFE65100))
            MetricRow("TDEE (Năng lượng tiêu hao)", "${state.tdee.toInt()} kcal/ngày", Color(0xFFD81B60))
            MetricRow("Mục tiêu Calo (${state.bmiCategory})", "${state.targetCalories} kcal/ngày", HealthyGreenDark)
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
