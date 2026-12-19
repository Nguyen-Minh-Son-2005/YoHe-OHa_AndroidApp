package com.nguyenminhson.yoheoha.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nguyenminhson.yoheoha.data.model.HealthMode
import com.nguyenminhson.yoheoha.data.model.ProfileDto
import com.nguyenminhson.yoheoha.data.model.ProfileRequest
import com.nguyenminhson.yoheoha.data.model.UserPreferencesDto
import com.nguyenminhson.yoheoha.data.repository.AuthRepository
import com.nguyenminhson.yoheoha.data.repository.ProfileRepository
import com.nguyenminhson.yoheoha.di.AppContainer
import com.nguyenminhson.yoheoha.notification.ReminderScheduler
import com.nguyenminhson.yoheoha.ui.util.ValidationUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val birthDateInput: String = "",
    val age: Int = 22,
    val bmi: Float = 22.5f,
    val bmiCategory: String = "Bình thường (Cân đối)",
    val bmr: Float = 1600f,
    val tdee: Float = 2200f,
    val targetCalories: Int = 2200,
    val waterTargetMl: Int = 2000,
    val stepTarget: Int = 6000,
    val wakeTime: String = "",
    val workStartTime: String = "",
    val workEndTime: String = "",
    val sleepTime: String = "",
    val healthMode: HealthMode = HealthMode.HEALTHY_NEUTRAL,
    val workDays: List<Int> = listOf(1, 2, 3, 4, 5, 6),
    val isVegetarian: Boolean = false,
    val canCook: Boolean = true,
    val hasChronicCondition: Boolean = false,
    val allergies: List<String> = emptyList(),
    val dailyBudgetVnd: Int? = null,
    val medicalWarning: String? = null
)

class SessionViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val reminderScheduler: ReminderScheduler? = null
) : ViewModel() {

    private val _userNickname = MutableStateFlow(authRepository.getUserNickname())
    val userNickname: StateFlow<String> = _userNickname.asStateFlow()

    private val _userEmail = MutableStateFlow(authRepository.getUserEmail())
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _currentProfile = MutableStateFlow<ProfileDto?>(null)
    val currentProfile: StateFlow<ProfileDto?> = _currentProfile.asStateFlow()

    private val _profileUiState = MutableStateFlow(ProfileUiState())
    val profileUiState: StateFlow<ProfileUiState> = _profileUiState.asStateFlow()

    private val _isProfileLoading = MutableStateFlow(false)
    val isProfileLoading: StateFlow<Boolean> = _isProfileLoading.asStateFlow()

    private val _profileLoadError = MutableStateFlow<String?>(null)
    val profileLoadError: StateFlow<String?> = _profileLoadError.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _profileSaveFeedback = MutableStateFlow<String?>(null)
    val profileSaveFeedback: StateFlow<String?> = _profileSaveFeedback.asStateFlow()

    private val _sessionExpiredMessage = MutableStateFlow<String?>(null)
    val sessionExpiredMessage: StateFlow<String?> = _sessionExpiredMessage.asStateFlow()

    private val _navigateToAuthEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val navigateToAuthEvents: SharedFlow<Unit> = _navigateToAuthEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionExpiredEvents.collect {
                handleSessionExpired()
            }
        }
        if (isLoggedIn()) {
            loadUserProfile()
        }
    }

    fun isLoggedIn(): Boolean = authRepository.isLoggedIn()
    fun isOnboardingCompleted(): Boolean = profileRepository.isOnboardingCompleted()

    fun ensureProfileLoaded() {
        if (isLoggedIn() && _currentProfile.value == null && !_isProfileLoading.value) {
            loadUserProfile()
        }
    }

    fun loadUserProfile() {
        if (_isProfileLoading.value) return
        viewModelScope.launch {
            _isProfileLoading.value = true
            _profileLoadError.value = null
            val result = profileRepository.getProfile()
            val profile = result.getOrNull()
            if (result.isSuccess && profile != null) {
                onProfileSaved(profile)
            } else if (result.isFailure) {
                _profileLoadError.value =
                    result.exceptionOrNull()?.message ?: "Không tải được hồ sơ cá nhân"
            }
            _isProfileLoading.value = false
        }
    }

    fun onAuthenticated(nickname: String, email: String, profile: ProfileDto?) {
        _sessionExpiredMessage.value = null
        _userNickname.value = nickname
        _userEmail.value = email
        if (profile != null) {
            profileRepository.setOnboardingCompleted(true)
            onProfileSaved(profile)
        } else {
            profileRepository.setOnboardingCompleted(false)
            _currentProfile.value = null
            _profileUiState.value = ProfileUiState()
        }
    }

    fun onProfileSaved(profile: ProfileDto) {
        _profileLoadError.value = null
        _currentProfile.value = profile
        _profileUiState.value = mapProfileToUiState(profile)
    }

    fun consumeSessionExpiredMessage() {
        _sessionExpiredMessage.value = null
    }

    fun consumeProfileSaveFeedback() {
        _profileSaveFeedback.value = null
    }

    fun updatePreferencesQuick(
        healthMode: HealthMode,
        workDays: List<Int>,
        isVegetarian: Boolean,
        canCook: Boolean,
        hasChronicCondition: Boolean,
        allergies: List<String>,
        dailyBudgetVnd: Int?,
        onSaved: () -> Unit = {}
    ) {
        val current = _currentProfile.value ?: return
        if (_isSavingProfile.value) return
        viewModelScope.launch {
            _isSavingProfile.value = true
            _profileSaveFeedback.value = null
            val effectiveMode = if (hasChronicCondition) HealthMode.HEALTHY_NEUTRAL else healthMode
            val req = ProfileRequest(
                age = current.age,
                birthDate = current.birthDate,
                gender = current.gender,
                heightCm = current.heightCm,
                weightKg = current.weightKg,
                activityLevel = current.activityLevel,
                wakeTime = current.wakeTime,
                sleepTime = current.sleepTime,
                workStartTime = current.workStartTime,
                workEndTime = current.workEndTime,
                healthMode = effectiveMode.apiValue,
                preferences = UserPreferencesDto(
                    workDays = workDays.distinct().sorted(),
                    dailyBudgetVnd = dailyBudgetVnd,
                    allergies = allergies,
                    isVegetarian = isVegetarian,
                    canCook = canCook,
                    hasChronicCondition = hasChronicCondition,
                    chronicNote = current.preferences?.chronicNote,
                    skipLunchNap = current.preferences?.skipLunchNap ?: false
                )
            )
            val result = profileRepository.saveProfile(req)
            _isSavingProfile.value = false
            result.fold(
                onSuccess = { saved ->
                    onProfileSaved(saved)
                    _profileSaveFeedback.value = "Đã cập nhật mục tiêu & đồng bộ lịch trình hôm nay!"
                    onSaved()
                },
                onFailure = { err ->
                    _profileSaveFeedback.value = err.message ?: "Không thể lưu cập nhật hồ sơ"
                }
            )
        }
    }

    fun logout(onNavigateToAuth: () -> Unit) {
        viewModelScope.launch {
            reminderScheduler?.cancelAll()
            authRepository.logout()
            clearSessionState(expiredMessage = null)
            onNavigateToAuth()
        }
    }

    private fun handleSessionExpired() {
        reminderScheduler?.cancelAll()
        clearSessionState(expiredMessage = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.")
        _navigateToAuthEvents.tryEmit(Unit)
    }

    private fun clearSessionState(expiredMessage: String?) {
        _userNickname.value = "Bạn"
        _userEmail.value = ""
        _currentProfile.value = null
        _profileUiState.value = ProfileUiState()
        _isProfileLoading.value = false
        _profileLoadError.value = null
        _sessionExpiredMessage.value = expiredMessage
    }

    private fun mapProfileToUiState(profile: ProfileDto): ProfileUiState {
        val (fallbackName, _) = ValidationUtils.getAsianBmiClassification(profile.bmi)
        val bmiCategoryDisplay = when (profile.bmiCategory) {
            "UNDERWEIGHT" -> "Thiếu cân (Gầy)"
            "NORMAL" -> "Bình thường (Cân đối)"
            "OVERWEIGHT" -> "Tiền béo phì (Thừa cân)"
            "OBESE_I" -> "Béo phì Độ I"
            "OBESE_II" -> "Béo phì Độ II"
            else -> fallbackName
        }

        val prefs = profile.preferences
        return ProfileUiState(
            birthDateInput = profile.birthDate ?: "",
            age = profile.age,
            bmi = profile.bmi,
            bmiCategory = bmiCategoryDisplay,
            bmr = profile.bmr,
            tdee = profile.tdee,
            targetCalories = profile.targetCalories ?: profile.tdee.toInt(),
            waterTargetMl = profile.waterTargetMl,
            stepTarget = profile.stepTarget,
            wakeTime = profile.wakeTime,
            workStartTime = profile.workStartTime ?: "",
            workEndTime = profile.workEndTime ?: "",
            sleepTime = profile.sleepTime,
            healthMode = HealthMode.fromApi(profile.healthMode),
            workDays = prefs?.workDays ?: listOf(1, 2, 3, 4, 5, 6),
            isVegetarian = prefs?.isVegetarian ?: false,
            canCook = prefs?.canCook ?: true,
            hasChronicCondition = prefs?.hasChronicCondition ?: false,
            allergies = prefs?.allergies ?: emptyList(),
            dailyBudgetVnd = prefs?.dailyBudgetVnd,
            medicalWarning = profile.medicalWarning
        )
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SessionViewModel(
                        authRepository = container.authRepository,
                        profileRepository = container.profileRepository,
                        reminderScheduler = container.reminderScheduler
                    ) as T
                }
            }
    }
}
