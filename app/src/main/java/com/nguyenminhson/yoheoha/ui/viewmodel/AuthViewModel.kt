package com.nguyenminhson.yoheoha.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nguyenminhson.yoheoha.data.model.LoginRequest
import com.nguyenminhson.yoheoha.data.model.ProfileDto
import com.nguyenminhson.yoheoha.data.model.RegisterRequest
import com.nguyenminhson.yoheoha.data.repository.AuthRepository
import com.nguyenminhson.yoheoha.data.repository.ProfileRepository
import com.nguyenminhson.yoheoha.di.AppContainer
import com.nguyenminhson.yoheoha.ui.util.ValidationUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    fun setExternalError(message: String) {
        _authUiState.update { it.copy(errorMessage = message) }
    }

    fun login(
        email: String,
        password: String,
        onAuthenticated: (nickname: String, email: String, profile: ProfileDto?) -> Unit
    ) {
        val emailErr = ValidationUtils.validateEmail(email)
        val passErr = ValidationUtils.validatePassword(password)
        if (emailErr != null || passErr != null) {
            _authUiState.update { it.copy(errorMessage = emailErr ?: passErr) }
            return
        }

        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.login(LoginRequest(email.trim(), password.trim()))
            result.fold(
                onSuccess = { res ->
                    _authUiState.update { it.copy(isLoading = false, isSuccess = true) }
                    val profileResult = profileRepository.getProfile()
                    val profile = if (profileResult.isSuccess) profileResult.getOrNull() else null
                    onAuthenticated(res.user.nickname, res.user.email, profile)
                },
                onFailure = { err ->
                    _authUiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Đăng nhập thất bại")
                    }
                }
            )
        }
    }

    fun register(
        nickname: String,
        email: String,
        password: String,
        confirmPassword: String,
        onAuthenticated: (nickname: String, email: String) -> Unit
    ) {
        val nickErr = ValidationUtils.validateNickname(nickname)
        val emailErr = ValidationUtils.validateEmail(email)
        val passErr = ValidationUtils.validatePassword(password)
        val confirmErr = ValidationUtils.validateConfirmPassword(password, confirmPassword)

        val firstErr = nickErr ?: emailErr ?: passErr ?: confirmErr
        if (firstErr != null) {
            _authUiState.update { it.copy(errorMessage = firstErr) }
            return
        }

        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.register(
                RegisterRequest(email.trim(), password.trim(), nickname.trim())
            )
            result.fold(
                onSuccess = { res ->
                    _authUiState.update { it.copy(isLoading = false, isSuccess = true) }
                    onAuthenticated(res.user.nickname, res.user.email)
                },
                onFailure = { err ->
                    _authUiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Đăng ký thất bại")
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
                    return AuthViewModel(
                        authRepository = container.authRepository,
                        profileRepository = container.profileRepository
                    ) as T
                }
            }
    }
}
