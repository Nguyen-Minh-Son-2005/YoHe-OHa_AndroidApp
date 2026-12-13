package com.nguyenminhson.yoheoha.ui.screens.onboarding.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenDark
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenLight
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenPrimary
import com.nguyenminhson.yoheoha.ui.theme.TextPrimary
import com.nguyenminhson.yoheoha.ui.theme.TextSecondary
import com.nguyenminhson.yoheoha.ui.util.ValidationUtils
import com.nguyenminhson.yoheoha.ui.viewmodel.OnboardingUiState
import com.nguyenminhson.yoheoha.ui.viewmodel.OnboardingViewModel

@Composable
fun Step1BodyMetrics(
    state: OnboardingUiState,
    viewModel: OnboardingViewModel
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Giới tính sinh học",
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("MALE" to "Nam", "FEMALE" to "Nữ", "OTHER" to "Khác").forEach { (key, label) ->
                    val isSelected = state.gender == key
                    OutlinedButton(
                        onClick = { viewModel.setGender(key) },
                        colors = if (isSelected) {
                            ButtonDefaults.outlinedButtonColors(containerColor = HealthyGreenLight)
                        } else {
                            ButtonDefaults.outlinedButtonColors()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) HealthyGreenDark else TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val displayBirthDate = ValidationUtils.formatDisplayDate(state.birthDateInput)
            val calculatedAge = ValidationUtils.calculateAge(state.birthDateInput)
            val birthDateLabel = if (calculatedAge != null) {
                "Ngày tháng năm sinh ($calculatedAge tuổi)"
            } else {
                "Ngày tháng năm sinh"
            }

            OutlinedTextField(
                value = displayBirthDate,
                onValueChange = {},
                readOnly = true,
                enabled = true,
                label = { Text(birthDateLabel) },
                placeholder = { Text("Chạm để chọn ngày sinh") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Cake,
                        contentDescription = "BirthDate",
                        tint = HealthyGreenPrimary
                    )
                },
                trailingIcon = {
                    IconButton(onClick = {
                        showDatePickerDialog(context, state.birthDateInput) { selectedDate ->
                            viewModel.setBirthDateInput(selectedDate)
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Chọn ngày",
                            tint = HealthyGreenPrimary
                        )
                    }
                },
                isError = state.birthDateError != null,
                supportingText = {
                    if (state.birthDateError != null) {
                        Text(state.birthDateError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showDatePickerDialog(context, state.birthDateInput) { selectedDate ->
                            viewModel.setBirthDateInput(selectedDate)
                        }
                    }
            )

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = state.heightInput,
                onValueChange = { viewModel.setHeightInput(it) },
                label = { Text("Chiều cao (cm)") },
                placeholder = { Text("Ví dụ: 170") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Height,
                        contentDescription = null,
                        tint = HealthyGreenPrimary
                    )
                },
                isError = state.heightError != null,
                supportingText = {
                    if (state.heightError != null) {
                        Text(state.heightError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = state.weightInput,
                onValueChange = { viewModel.setWeightInput(it) },
                label = { Text("Cân nặng (kg)") },
                placeholder = { Text("Ví dụ: 65 hoặc 54.5") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.MonitorWeight,
                        contentDescription = null,
                        tint = HealthyGreenPrimary
                    )
                },
                isError = state.weightError != null,
                supportingText = {
                    if (state.weightError != null) {
                        Text(state.weightError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Mức độ vận động hàng ngày",
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            listOf(
                "SEDENTARY" to "Ít vận động (Dân văn phòng, ngồi nhiều)",
                "LIGHT" to "Vận động nhẹ (Đi dạo nhẹ, 1-3 ngày/tuần)",
                "MODERATE" to "Vận động vừa (Tập luyện đều đặn 3-5 ngày)",
                "VERY_ACTIVE" to "Vận động nhiều (Cường độ cao hàng ngày)"
            ).forEach { (key, label) ->
                val isSelected = state.activityLevel == key
                Surface(
                    onClick = { viewModel.setActivityLevel(key) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) HealthyGreenLight else Color(0xFFF9F9F9),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(12.dp),
                        fontSize = 12.sp,
                        color = if (isSelected) HealthyGreenDark else TextPrimary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            var showOptionalPrefs by remember { mutableStateOf(false) }
            Surface(
                onClick = { showOptionalPrefs = !showOptionalPrefs },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF6F8F6),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tùy chọn sức khỏe & ăn uống (không bắt buộc)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HealthyGreenDark,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showOptionalPrefs) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = HealthyGreenDark
                    )
                }
            }

            AnimatedVisibility(visible = showOptionalPrefs) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Có bệnh lý nền mãn tính", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("Bật nếu cần chế độ an toàn & tham khảo bác sĩ", fontSize = 11.sp, color = TextSecondary)
                        }
                        Switch(
                            checked = state.hasChronicCondition,
                            onCheckedChange = { viewModel.setHasChronicCondition(it) }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ăn chay", fontSize = 13.sp, color = TextPrimary)
                        Switch(
                            checked = state.isVegetarian,
                            onCheckedChange = { viewModel.setIsVegetarian(it) }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Có thể tự nấu ăn", fontSize = 13.sp, color = TextPrimary)
                        Switch(
                            checked = state.canCook,
                            onCheckedChange = { viewModel.setCanCook(it) }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.allergiesInput,
                        onValueChange = { viewModel.setAllergiesInput(it) },
                        label = { Text("Dị ứng / Kiêng thực phẩm (nếu có)") },
                        placeholder = { Text("Ví dụ: hải sản, đậu phộng") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { viewModel.validateAndGoToStep2() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = HealthyGreenPrimary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Tiếp tục (Lịch trình giờ giấc) ➔", fontWeight = FontWeight.Bold)
            }
        }
    }
}
