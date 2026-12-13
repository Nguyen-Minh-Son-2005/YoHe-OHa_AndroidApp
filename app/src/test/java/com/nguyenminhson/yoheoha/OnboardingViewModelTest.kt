package com.nguyenminhson.yoheoha.ui.viewmodel

import com.nguyenminhson.yoheoha.data.model.ProfileDto
import com.nguyenminhson.yoheoha.data.model.ProfileRequest
import com.nguyenminhson.yoheoha.data.repository.ProfileRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingViewModelTest {

    private class FakeProfileRepository : ProfileRepository {
        private var completedFlag = false
        override suspend fun getProfile(): Result<ProfileDto?> = Result.success(null)
        override suspend fun saveProfile(request: ProfileRequest): Result<ProfileDto> =
            Result.failure(UnsupportedOperationException("Not used in sync validation tests"))
        override fun isOnboardingCompleted(): Boolean = completedFlag
        override fun setOnboardingCompleted(completed: Boolean) {
            completedFlag = completed
        }
    }

    @Test
    fun heightWeightInputs_acceptSingleDecimalAndUpdatePreviewMetrics() {
        val vm = OnboardingViewModel(FakeProfileRepository())
        vm.setBirthDateInput("2000-01-15")
        vm.setGender("FEMALE")
        vm.setHeightInput("160.5")
        vm.setWeightInput("54,5") // comma normalized to dot

        val state = vm.onboardingUiState.value
        assertEquals("160.5", state.heightInput)
        assertEquals("54.5", state.weightInput)
        assertNull(state.heightError)
        assertNull(state.weightError)
        assertEquals(21.2f, state.bmi, 0.1f)
        assertEquals("NORMAL", state.bmiCategoryKey)
    }

    @Test
    fun stepNavigation_blocksInvalidBodyMetricsAndAllowsSoftScheduleAdvisory() {
        val vm = OnboardingViewModel(FakeProfileRepository())
        assertFalse(vm.validateAndGoToStep2())
        assertNotNull(vm.onboardingUiState.value.errorMessage)

        vm.setBirthDateInput("2000-05-10")
        vm.setHeightInput("170")
        vm.setWeightInput("65")
        assertTrue(vm.validateAndGoToStep2())
        assertEquals(2, vm.onboardingUiState.value.currentStep)

        vm.setWakeTimeInput("08:30")
        vm.setSleepTimeInput("23:30")
        assertNotNull(vm.onboardingUiState.value.scheduleAdvisory)
        assertTrue(vm.validateAndGoToStep3())
        assertEquals(3, vm.onboardingUiState.value.currentStep)
    }

    @Test
    fun defaultsToMonThroughSatWorkDaysAndLocksHealthModeOnChronicCondition() {
        val vm = OnboardingViewModel(FakeProfileRepository())
        assertEquals(listOf(1, 2, 3, 4, 5, 6), vm.onboardingUiState.value.workDays)

        vm.toggleWorkDay(7) // Enable Sunday
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), vm.onboardingUiState.value.workDays)
        vm.toggleWorkDay(7)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), vm.onboardingUiState.value.workDays)

        vm.setHeightInput("175")
        vm.setWeightInput("70")
        vm.setHealthMode(com.nguyenminhson.yoheoha.data.model.HealthMode.GYM)
        assertEquals(com.nguyenminhson.yoheoha.data.model.HealthMode.GYM, vm.onboardingUiState.value.selectedHealthMode)

        vm.setHasChronicCondition(true)
        assertEquals(
            com.nguyenminhson.yoheoha.data.model.HealthMode.HEALTHY_NEUTRAL,
            vm.onboardingUiState.value.selectedHealthMode
        )
        assertNotNull(vm.onboardingUiState.value.medicalWarning)
    }
}
