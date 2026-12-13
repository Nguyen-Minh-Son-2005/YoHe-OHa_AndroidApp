package com.nguyenminhson.yoheoha.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguyenminhson.yoheoha.data.model.ProfileDto
import com.nguyenminhson.yoheoha.ui.screens.onboarding.components.Step1BodyMetrics
import com.nguyenminhson.yoheoha.ui.screens.onboarding.components.Step2Schedule
import com.nguyenminhson.yoheoha.ui.screens.onboarding.components.Step3Summary
import com.nguyenminhson.yoheoha.ui.theme.*
import com.nguyenminhson.yoheoha.ui.viewmodel.OnboardingViewModel

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onFinishOnboarding: (ProfileDto) -> Unit
) {
    val state by viewModel.onboardingUiState.collectAsState()
    val scrollState = rememberScrollState()

    BackHandler(enabled = state.currentStep > 1) {
        viewModel.goToOnboardingStep(state.currentStep - 1)
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Thiết lập Hồ sơ Sức khỏe",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = HealthyGreenDark
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StepPill(
                        title = "1. Thể trạng",
                        isActive = state.currentStep >= 1,
                        isCurrent = state.currentStep == 1,
                        onClick = { viewModel.goToOnboardingStep(1) },
                        modifier = Modifier.weight(1f)
                    )
                    StepPill(
                        title = "2. Giờ giấc",
                        isActive = state.currentStep >= 2,
                        isCurrent = state.currentStep == 2,
                        onClick = { viewModel.goToOnboardingStep(2) },
                        modifier = Modifier.weight(1f)
                    )
                    StepPill(
                        title = "3. Chỉ số",
                        isActive = state.currentStep >= 3,
                        isCurrent = state.currentStep == 3,
                        onClick = { viewModel.goToOnboardingStep(3) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(ScreenBackground)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = CircleShape,
                color = HealthyGreenLight,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (state.currentStep) {
                            1 -> Icons.Default.FitnessCenter
                            2 -> Icons.Default.AccessTime
                            else -> Icons.Default.Favorite
                        },
                        contentDescription = "Health Icon",
                        tint = HealthyGreenPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = when (state.currentStep) {
                    1 -> "Lắng nghe cơ thể bạn"
                    2 -> "Đồng hồ sinh học tự nhiên"
                    else -> "Hồ sơ thể trạng hoàn chỉnh"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = HealthyGreenDark
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = when (state.currentStep) {
                    1 -> "Cung cấp ngày sinh và số đo để tính toán lượng calo và nước chính xác"
                    2 -> "Xây dựng khung giờ nhắc nhở x2 điểm và nhịp sinh học lành mạnh"
                    else -> "Phân tích y khoa cá nhân hóa chuẩn nhân trắc học châu Á"
                },
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (state.currentStep) {
                1 -> Step1BodyMetrics(state = state, viewModel = viewModel)
                2 -> Step2Schedule(state = state, viewModel = viewModel)
                3 -> Step3Summary(state = state, viewModel = viewModel, onFinish = onFinishOnboarding)
            }

            state.errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = Color.Red,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun StepPill(
    title: String,
    isActive: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(17.dp),
        color = when {
            isCurrent -> HealthyGreenPrimary
            isActive -> HealthyGreenLight
            else -> Color(0xFFEEEEEE)
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                color = when {
                    isCurrent -> Color.White
                    isActive -> HealthyGreenDark
                    else -> TextSecondary
                },
                fontSize = 11.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
            )
        }
    }
}
