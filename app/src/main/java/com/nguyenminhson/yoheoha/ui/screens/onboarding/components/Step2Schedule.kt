package com.nguyenminhson.yoheoha.ui.screens.onboarding.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenDark
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenLight
import com.nguyenminhson.yoheoha.ui.theme.HealthyGreenPrimary
import com.nguyenminhson.yoheoha.ui.theme.TextPrimary
import com.nguyenminhson.yoheoha.ui.theme.TextSecondary
import com.nguyenminhson.yoheoha.ui.theme.VaultGold
import com.nguyenminhson.yoheoha.ui.viewmodel.OnboardingUiState
import com.nguyenminhson.yoheoha.ui.viewmodel.OnboardingViewModel

@Composable
fun Step2Schedule(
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
                text = "Khung giờ sinh hoạt & Làm việc",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = HealthyGreenDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Chọn mốc giờ bằng đồng hồ trực quan để xây dựng lịch nhắc nhở đúng nhịp sinh học tự nhiên.",
                fontSize = 12.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = state.wakeTimeInput,
                onValueChange = {},
                readOnly = true,
                label = { Text("Giờ thức dậy (Nên trước 07:30)") },
                placeholder = { Text("Chạm để chọn giờ thức dậy") },
                leadingIcon = {
                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = VaultGold)
                },
                trailingIcon = {
                    IconButton(onClick = {
                        showTimePickerDialog(context, state.wakeTimeInput.ifBlank { "06:30" }) { selectedTime ->
                            viewModel.setWakeTimeInput(selectedTime)
                        }
                    }) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, tint = HealthyGreenPrimary)
                    }
                },
                isError = state.wakeTimeError != null,
                supportingText = {
                    if (state.wakeTimeError != null) {
                        Text(state.wakeTimeError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showTimePickerDialog(context, state.wakeTimeInput.ifBlank { "06:30" }) { selectedTime ->
                            viewModel.setWakeTimeInput(selectedTime)
                        }
                    }
            )

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = state.sleepTimeInput,
                onValueChange = {},
                readOnly = true,
                label = { Text("Giờ đi ngủ (Nên trước 01:00)") },
                placeholder = { Text("Chạm để chọn giờ đi ngủ") },
                leadingIcon = {
                    Icon(Icons.Default.Bedtime, contentDescription = null, tint = Color(0xFF5C6BC0))
                },
                trailingIcon = {
                    IconButton(onClick = {
                        showTimePickerDialog(context, state.sleepTimeInput.ifBlank { "23:00" }) { selectedTime ->
                            viewModel.setSleepTimeInput(selectedTime)
                        }
                    }) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, tint = HealthyGreenPrimary)
                    }
                },
                isError = state.sleepTimeError != null,
                supportingText = {
                    if (state.sleepTimeError != null) {
                        Text(state.sleepTimeError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showTimePickerDialog(context, state.sleepTimeInput.ifBlank { "23:00" }) { selectedTime ->
                            viewModel.setSleepTimeInput(selectedTime)
                        }
                    }
            )

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = state.workStartInput,
                onValueChange = {},
                readOnly = true,
                label = { Text("Giờ bắt đầu đi làm / đi học") },
                placeholder = { Text("Chạm để chọn giờ đi học/làm") },
                leadingIcon = {
                    Icon(Icons.Default.DirectionsBus, contentDescription = null, tint = HealthyGreenPrimary)
                },
                trailingIcon = {
                    IconButton(onClick = {
                        showTimePickerDialog(context, state.workStartInput.ifBlank { "08:00" }) { selectedTime ->
                            viewModel.setWorkStartInput(selectedTime)
                        }
                    }) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, tint = HealthyGreenPrimary)
                    }
                },
                isError = state.workTimeError != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showTimePickerDialog(context, state.workStartInput.ifBlank { "08:00" }) { selectedTime ->
                            viewModel.setWorkStartInput(selectedTime)
                        }
                    }
            )

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = state.workEndInput,
                onValueChange = {},
                readOnly = true,
                label = { Text("Giờ tan học / làm về đến nhà") },
                placeholder = { Text("Chạm để chọn giờ về đến nhà") },
                leadingIcon = {
                    Icon(Icons.Default.Home, contentDescription = null, tint = HealthyGreenPrimary)
                },
                trailingIcon = {
                    IconButton(onClick = {
                        showTimePickerDialog(context, state.workEndInput.ifBlank { "17:30" }) { selectedTime ->
                            viewModel.setWorkEndInput(selectedTime)
                        }
                    }) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, tint = HealthyGreenPrimary)
                    }
                },
                isError = state.workTimeError != null,
                supportingText = {
                    if (state.workTimeError != null) {
                        Text(state.workTimeError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        showTimePickerDialog(context, state.workEndInput.ifBlank { "17:30" }) { selectedTime ->
                            viewModel.setWorkEndInput(selectedTime)
                        }
                    }
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Ngày làm việc / học trong tuần",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Mặc định Thứ 2 – Thứ 7; Chủ nhật (hoặc ngày tắt) áp dụng lịch nghỉ ngơi & ngoài trời.",
                fontSize = 11.sp,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    1 to "T2",
                    2 to "T3",
                    3 to "T4",
                    4 to "T5",
                    5 to "T6",
                    6 to "T7",
                    7 to "CN"
                ).forEach { (dayNum, dayText) ->
                    val selected = dayNum in state.workDays
                    Surface(
                        onClick = { viewModel.toggleWorkDay(dayNum) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) HealthyGreenPrimary else Color(0xFFF1F3F2),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            Text(
                                text = dayText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }

            state.scheduleAdvisory?.let { advisory ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = HealthyGreenLight,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = advisory,
                        color = HealthyGreenDark,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { viewModel.goToOnboardingStep(1) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Quay lại")
                }

                Button(
                    onClick = { viewModel.validateAndGoToStep3() },
                    modifier = Modifier.weight(1.5f),
                    colors = ButtonDefaults.buttonColors(containerColor = HealthyGreenPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Xem kết quả ➔", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
