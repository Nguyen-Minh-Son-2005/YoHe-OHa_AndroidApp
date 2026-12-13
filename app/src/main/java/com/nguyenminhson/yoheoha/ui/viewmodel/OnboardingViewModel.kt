package com.nguyenminhson.yoheoha.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nguyenminhson.yoheoha.data.model.HealthMode
import com.nguyenminhson.yoheoha.data.model.ProfileDto
import com.nguyenminhson.yoheoha.data.model.ProfileRequest
import com.nguyenminhson.yoheoha.data.model.UserPreferencesDto
import com.nguyenminhson.yoheoha.data.repository.ProfileRepository
import com.nguyenminhson.yoheoha.di.AppContainer
import com.nguyenminhson.yoheoha.ui.util.ValidationUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val currentStep: Int = 1, // 1: Body, 2: Schedule, 3: Summary
    val birthDateInput: String = "",
    val ageInput: String = "",
    val gender: String = "MALE",
    val heightInput: String = "",
    val weightInput: String = "",
    val activityLevel: String = "LIGHT",
    val wakeTimeInput: String = "",
    val sleepTimeInput: String = "",
    val workStartInput: String = "",
    val workEndInput: String = "",
    val birthDateError: String? = null,
    val heightError: String? = null,
    val weightError: String? = null,
    val wakeTimeError: String? = null,
    val sleepTimeError: String? = null,
    val workTimeError: String? = null,
    val scheduleAdvisory: String? = null,
    val wakeTime: String = "",
    val sleepTime: String = "",
    val workStartTime: String = "",
    val workEndTime: String = "",
    val age: Int = 22,
    val heightCm: Float = 170f,
    val weightKg: Float = 65f,
    val bmi: Float = 22.5f,
    val bmiCategory: String = "Bình thường (Cân đối)",
    val bmiCategoryKey: String = "NORMAL",
    val bmr: Float = 1600f,
    val tdee: Float = 2200f,
    val targetCalories: Int = 2200,
    val waterTargetMl: Int = 2000,
    val stepTarget: Int = 6000,
    val selectedHealthMode: HealthMode = HealthMode.HEALTHY_NEUTRAL,
    val recommendedHealthMode: HealthMode = HealthMode.HEALTHY_NEUTRAL,
    val hasSelectedHealthModeExplicitly: Boolean = false,
    val workDays: List<Int> = listOf(1, 2, 3, 4, 5, 6),
    val isVegetarian: Boolean = false,
    val canCook: Boolean = true,
    val hasChronicCondition: Boolean = false,
    val allergiesInput: String = "",
    val dailyBudgetInput: String = "",
    val skipLunchNap: Boolean = false,
    val medicalWarning: String? = null,
    val calorieSplit: ValidationUtils.CalorieSplitPreview = ValidationUtils.CalorieSplitPreview(660, 880, 660, 0),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isCompleted: Boolean = false
)

class OnboardingViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _onboardingUiState = MutableStateFlow(OnboardingUiState())
    val onboardingUiState: StateFlow<OnboardingUiState> = _onboardingUiState.asStateFlow()

    private var hasSyncedFromProfile = false

    fun syncFromProfileIfAvailable(profile: ProfileDto?) {
        if (profile == null || hasSyncedFromProfile) return
        hasSyncedFromProfile = true
        syncProfileToUiState(profile)
    }

    fun syncProfileToUiState(profile: ProfileDto) {
        val (categoryName, categoryKey) = ValidationUtils.getAsianBmiClassification(profile.bmi)
        val bmiCategoryDisplay = when (profile.bmiCategory) {
            "UNDERWEIGHT" -> "Thiếu cân (Gầy)"
            "NORMAL" -> "Bình thường (Cân đối)"
            "OVERWEIGHT" -> "Tiền béo phì (Thừa cân)"
            "OBESE_I" -> "Béo phì Độ I"
            "OBESE_II" -> "Béo phì Độ II"
            else -> categoryName
        }
        val bmiCategoryKeyResolved = when (profile.bmiCategory) {
            "UNDERWEIGHT", "NORMAL", "OVERWEIGHT", "OBESE_I", "OBESE_II" -> profile.bmiCategory
            else -> categoryKey
        }
        val prefs = profile.preferences
        val resolvedMode = HealthMode.fromApi(profile.healthMode)
        val recommendedMode = HealthMode.fromApi(
            profile.recommendedHealthMode ?: ValidationUtils.recommendHealthMode(profile.bmi)
        )
        val hasChronic = prefs?.hasChronicCondition ?: false
        val split = profile.calorieSplit?.let {
            ValidationUtils.CalorieSplitPreview(it.breakfast, it.lunch, it.dinner, it.snack)
        } ?: ValidationUtils.calculateCalorieSplit(
            profile.targetCalories ?: profile.tdee.toInt(),
            if (hasChronic) "HEALTHY_NEUTRAL" else resolvedMode.apiValue
        )

        _onboardingUiState.update {
            it.copy(
                currentStep = 1,
                errorMessage = null,
                birthDateInput = profile.birthDate ?: "",
                ageInput = profile.age.toString(),
                age = profile.age,
                gender = profile.gender,
                heightInput = if (profile.heightCm > 0) {
                    if (profile.heightCm % 1f == 0f) profile.heightCm.toInt().toString() else profile.heightCm.toString()
                } else "",
                heightCm = profile.heightCm,
                weightInput = if (profile.weightKg > 0) {
                    if (profile.weightKg % 1f == 0f) profile.weightKg.toInt().toString() else profile.weightKg.toString()
                } else "",
                weightKg = profile.weightKg,
                activityLevel = profile.activityLevel,
                wakeTimeInput = profile.wakeTime,
                sleepTimeInput = profile.sleepTime,
                workStartInput = profile.workStartTime ?: "",
                workEndInput = profile.workEndTime ?: "",
                wakeTime = profile.wakeTime,
                sleepTime = profile.sleepTime,
                workStartTime = profile.workStartTime ?: "",
                workEndTime = profile.workEndTime ?: "",
                bmi = profile.bmi,
                bmiCategory = bmiCategoryDisplay,
                bmiCategoryKey = bmiCategoryKeyResolved,
                bmr = profile.bmr,
                tdee = profile.tdee,
                targetCalories = profile.targetCalories ?: profile.tdee.toInt(),
                waterTargetMl = profile.waterTargetMl,
                stepTarget = profile.stepTarget,
                selectedHealthMode = if (hasChronic) HealthMode.HEALTHY_NEUTRAL else resolvedMode,
                recommendedHealthMode = recommendedMode,
                hasSelectedHealthModeExplicitly = true,
                workDays = prefs?.workDays?.takeIf { days -> days.isNotEmpty() || prefs.workDays.isEmpty() } ?: listOf(1, 2, 3, 4, 5, 6),
                isVegetarian = prefs?.isVegetarian ?: false,
                canCook = prefs?.canCook ?: true,
                hasChronicCondition = hasChronic,
                allergiesInput = prefs?.allergies?.joinToString(", ") ?: "",
                dailyBudgetInput = prefs?.dailyBudgetVnd?.toString() ?: "",
                skipLunchNap = prefs?.skipLunchNap ?: false,
                medicalWarning = profile.medicalWarning ?: if (hasChronic) ValidationUtils.CHRONIC_MEDICAL_WARNING else null,
                calorieSplit = split,
                scheduleAdvisory = ValidationUtils.getScheduleAdvisory(profile.wakeTime, profile.sleepTime)
            )
        }
    }

    fun setBirthDateInput(birthDate: String) {
        val calculatedAge = ValidationUtils.calculateAge(birthDate)
        val err = ValidationUtils.validateBirthDate(birthDate)
        _onboardingUiState.update {
            it.copy(
                birthDateInput = birthDate,
                ageInput = calculatedAge?.toString() ?: "",
                birthDateError = err
            )
        }
        recalculateOnboardingMetrics()
    }

    fun setHeightInput(input: String) {
        val filtered = ValidationUtils.sanitizeDecimalInput(input)
        val err = if (filtered.isNotEmpty()) ValidationUtils.validateHeight(filtered) else null
        _onboardingUiState.update { it.copy(heightInput = filtered, heightError = err) }
        recalculateOnboardingMetrics()
    }

    fun setWeightInput(input: String) {
        val filtered = ValidationUtils.sanitizeDecimalInput(input)
        val err = if (filtered.isNotEmpty()) ValidationUtils.validateWeight(filtered) else null
        _onboardingUiState.update { it.copy(weightInput = filtered, weightError = err) }
        recalculateOnboardingMetrics()
    }

    fun setGender(gender: String) {
        _onboardingUiState.update { it.copy(gender = gender) }
        recalculateOnboardingMetrics()
    }

    fun setActivityLevel(level: String) {
        _onboardingUiState.update { it.copy(activityLevel = level) }
        recalculateOnboardingMetrics()
    }

    fun setWakeTimeInput(time: String) {
        val err = ValidationUtils.validateTime(time, "Giờ thức dậy")
        val advisory = ValidationUtils.getScheduleAdvisory(time, _onboardingUiState.value.sleepTimeInput)
        _onboardingUiState.update {
            it.copy(wakeTimeInput = time, wakeTimeError = err, scheduleAdvisory = advisory)
        }
    }

    fun setSleepTimeInput(time: String) {
        val err = ValidationUtils.validateTime(time, "Giờ đi ngủ")
        val advisory = ValidationUtils.getScheduleAdvisory(_onboardingUiState.value.wakeTimeInput, time)
        _onboardingUiState.update {
            it.copy(sleepTimeInput = time, sleepTimeError = err, scheduleAdvisory = advisory)
        }
    }

    fun setWorkStartInput(time: String) {
        val err = if (time.isNotBlank()) ValidationUtils.validateTime(time, "Giờ bắt đầu đi làm / đi học") else null
        _onboardingUiState.update { it.copy(workStartInput = time, workTimeError = err) }
    }

    fun setWorkEndInput(time: String) {
        val err = if (time.isNotBlank()) ValidationUtils.validateTime(time, "Giờ tan học / làm về đến nhà") else null
        _onboardingUiState.update { it.copy(workEndInput = time, workTimeError = err) }
    }

    fun validateAndGoToStep2(): Boolean {
        val s = _onboardingUiState.value
        val birthErr = ValidationUtils.validateBirthDate(s.birthDateInput)
        val heightErr = ValidationUtils.validateHeight(s.heightInput)
        val weightErr = ValidationUtils.validateWeight(s.weightInput)

        if (birthErr != null || heightErr != null || weightErr != null) {
            _onboardingUiState.update {
                it.copy(
                    birthDateError = birthErr,
                    heightError = heightErr,
                    weightError = weightErr,
                    errorMessage = birthErr ?: heightErr ?: weightErr
                )
            }
            return false
        }

        recalculateOnboardingMetrics()
        _onboardingUiState.update { it.copy(currentStep = 2, errorMessage = null) }
        return true
    }

    fun validateAndGoToStep3(): Boolean {
        val s = _onboardingUiState.value
        val scheduleErr = ValidationUtils.validateSchedule(s.wakeTimeInput, s.sleepTimeInput)
        val workStartErr = if (s.workStartInput.isNotBlank()) ValidationUtils.validateTime(s.workStartInput, "Giờ bắt đầu đi làm / đi học") else null
        val workEndErr = if (s.workEndInput.isNotBlank()) ValidationUtils.validateTime(s.workEndInput, "Giờ tan học / làm về đến nhà") else null

        val firstErr = scheduleErr ?: workStartErr ?: workEndErr
        if (firstErr != null) {
            _onboardingUiState.update {
                it.copy(
                    wakeTimeError = scheduleErr,
                    workTimeError = workStartErr ?: workEndErr,
                    errorMessage = firstErr
                )
            }
            return false
        }

        _onboardingUiState.update {
            it.copy(
                currentStep = 3,
                errorMessage = null,
                wakeTime = s.wakeTimeInput.trim(),
                sleepTime = s.sleepTimeInput.trim(),
                workStartTime = s.workStartInput.trim(),
                workEndTime = s.workEndInput.trim()
            )
        }
        return true
    }

    fun goToOnboardingStep(targetStep: Int) {
        val current = _onboardingUiState.value.currentStep
        if (targetStep < current) {
            _onboardingUiState.update { it.copy(currentStep = targetStep, errorMessage = null) }
        } else if (targetStep == 2 && current == 1) {
            validateAndGoToStep2()
        } else if (targetStep == 3 && current == 2) {
            validateAndGoToStep3()
        }
    }

    fun setHealthMode(mode: HealthMode) {
        if (_onboardingUiState.value.hasChronicCondition) {
            _onboardingUiState.update {
                it.copy(
                    selectedHealthMode = HealthMode.HEALTHY_NEUTRAL,
                    medicalWarning = ValidationUtils.CHRONIC_MEDICAL_WARNING
                )
            }
        } else {
            _onboardingUiState.update {
                it.copy(
                    selectedHealthMode = mode,
                    hasSelectedHealthModeExplicitly = true
                )
            }
        }
        recalculateOnboardingMetrics()
    }

    fun toggleWorkDay(day: Int) {
        if (day !in 1..7) return
        _onboardingUiState.update { state ->
            val current = state.workDays.toMutableList()
            if (day in current) current.remove(day) else current.add(day)
            state.copy(workDays = current.distinct().sorted())
        }
    }

    fun setIsVegetarian(value: Boolean) {
        _onboardingUiState.update { it.copy(isVegetarian = value) }
    }

    fun setCanCook(value: Boolean) {
        _onboardingUiState.update { it.copy(canCook = value) }
    }

    fun setHasChronicCondition(value: Boolean) {
        _onboardingUiState.update {
            it.copy(
                hasChronicCondition = value,
                selectedHealthMode = if (value) HealthMode.HEALTHY_NEUTRAL else it.selectedHealthMode
            )
        }
        recalculateOnboardingMetrics()
    }

    fun setAllergiesInput(value: String) {
        _onboardingUiState.update { it.copy(allergiesInput = value) }
    }

    fun setDailyBudgetInput(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(8)
        _onboardingUiState.update { it.copy(dailyBudgetInput = digitsOnly) }
    }

    fun setSkipLunchNap(value: Boolean) {
        _onboardingUiState.update { it.copy(skipLunchNap = value) }
    }

    private fun recalculateOnboardingMetrics() {
        val s = _onboardingUiState.value
        val age = ValidationUtils.calculateAge(s.birthDateInput) ?: s.ageInput.toIntOrNull() ?: 22
        val heightCm = s.heightInput.toFloatOrNull() ?: 170f
        val weightKg = s.weightInput.toFloatOrNull() ?: 65f

        val basePreview = ValidationUtils.calculateHealthMetricsPreview(
            age = age,
            gender = s.gender,
            heightCm = heightCm,
            weightKg = weightKg,
            activityLevel = s.activityLevel
        )
        val recommended = HealthMode.fromApi(basePreview.recommendedHealthMode)
        val requestedMode = when {
            s.hasChronicCondition -> HealthMode.HEALTHY_NEUTRAL
            s.hasSelectedHealthModeExplicitly -> s.selectedHealthMode
            else -> recommended
        }
        val metrics = ValidationUtils.calculateHealthMetricsPreview(
            age = age,
            gender = s.gender,
            heightCm = heightCm,
            weightKg = weightKg,
            activityLevel = s.activityLevel,
            healthMode = requestedMode.apiValue,
            hasChronicCondition = s.hasChronicCondition
        )

        _onboardingUiState.update {
            it.copy(
                age = age,
                heightCm = heightCm,
                weightKg = weightKg,
                bmi = metrics.bmi,
                bmiCategory = metrics.bmiCategoryName,
                bmiCategoryKey = metrics.bmiCategoryKey,
                bmr = metrics.bmr.toFloat(),
                tdee = metrics.tdee.toFloat(),
                targetCalories = metrics.targetCalories,
                waterTargetMl = metrics.waterTargetMl,
                stepTarget = metrics.stepTarget,
                recommendedHealthMode = recommended,
                selectedHealthMode = HealthMode.fromApi(metrics.effectiveHealthMode),
                medicalWarning = metrics.medicalWarning,
                calorieSplit = metrics.calorieSplit
            )
        }
    }

    fun submitOnboarding(onSuccess: (ProfileDto) -> Unit) {
        val s = _onboardingUiState.value
        val parsedAllergies = s.allergiesInput
            .split(",", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(15)
        val parsedBudget = s.dailyBudgetInput.toIntOrNull()
        val effectiveMode = if (s.hasChronicCondition) HealthMode.HEALTHY_NEUTRAL else s.selectedHealthMode

        viewModelScope.launch {
            _onboardingUiState.update { it.copy(isLoading = true, errorMessage = null) }
            val req = ProfileRequest(
                age = s.age,
                birthDate = s.birthDateInput.ifBlank { null },
                gender = s.gender,
                heightCm = s.heightCm,
                weightKg = s.weightKg,
                activityLevel = s.activityLevel,
                wakeTime = s.wakeTimeInput.trim(),
                sleepTime = s.sleepTimeInput.trim(),
                workStartTime = s.workStartInput.trim().ifBlank { null },
                workEndTime = s.workEndInput.trim().ifBlank { null },
                healthMode = effectiveMode.apiValue,
                preferences = UserPreferencesDto(
                    workDays = s.workDays,
                    dailyBudgetVnd = parsedBudget,
                    allergies = parsedAllergies,
                    isVegetarian = s.isVegetarian,
                    canCook = s.canCook,
                    hasChronicCondition = s.hasChronicCondition,
                    skipLunchNap = s.skipLunchNap
                )
            )

            val result = profileRepository.saveProfile(req)
            result.fold(
                onSuccess = { profile ->
                    _onboardingUiState.update { it.copy(isLoading = false, isCompleted = true) }
                    syncProfileToUiState(profile)
                    onSuccess(profile)
                },
                onFailure = { err ->
                    _onboardingUiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Lỗi lưu hồ sơ")
                    }
                }
            )
        }
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return OnboardingViewModel(
                        profileRepository = container.profileRepository
                    ) as T
                }
            }
    }
}
