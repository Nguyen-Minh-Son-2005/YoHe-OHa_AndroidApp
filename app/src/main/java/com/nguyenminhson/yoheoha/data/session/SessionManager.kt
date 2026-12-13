package com.nguyenminhson.yoheoha.data.session

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.Interceptor

class SessionManager(context: Context) {

    private val authPrefs: SharedPreferences =
        context.getSharedPreferences("yohe_oha_session", Context.MODE_PRIVATE)

    private val settingsPrefs: SharedPreferences =
        context.getSharedPreferences("yohe_oha_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_NICKNAME = "user_nickname"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"

        private val _sessionExpiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val sessionExpiredEvents: SharedFlow<Unit> = _sessionExpiredEvents.asSharedFlow()
    }

    fun saveAuthToken(token: String) {
        authPrefs.edit().putString(KEY_AUTH_TOKEN, token).apply()
    }

    fun getAuthToken(): String? {
        return authPrefs.getString(KEY_AUTH_TOKEN, null)
    }

    fun saveUser(id: String, email: String, nickname: String) {
        authPrefs.edit()
            .putString(KEY_USER_ID, id)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_USER_NICKNAME, nickname)
            .apply()
    }

    fun getUserId(): String? = authPrefs.getString(KEY_USER_ID, null)
    fun getUserNickname(): String? = authPrefs.getString(KEY_USER_NICKNAME, "Bạn")
    fun getUserEmail(): String? = authPrefs.getString(KEY_USER_EMAIL, null)

    fun setOnboardingCompleted(completed: Boolean) {
        authPrefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }

    fun isOnboardingCompleted(): Boolean {
        return authPrefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        settingsPrefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun isNotificationsEnabled(): Boolean {
        return if (settingsPrefs.contains(KEY_NOTIFICATIONS_ENABLED)) {
            settingsPrefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        } else {
            authPrefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        }
    }

    fun isLoggedIn(): Boolean {
        return !getAuthToken().isNullOrBlank()
    }

    /**
     * Clears authentication and user session state while keeping device-level settings intact.
     */
    fun clearSession() {
        authPrefs.edit().clear().apply()
    }

    fun getAuthInterceptor(): Interceptor {
        return Interceptor { chain ->
            val original = chain.request()
            val token = getAuthToken()
            val requestBuilder = original.newBuilder()
            val hasToken = !token.isNullOrBlank()
            if (hasToken) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
            val response = chain.proceed(requestBuilder.build())
            if (response.code == 401 && hasToken && !original.url.encodedPath.contains("/auth/")) {
                clearSession()
                _sessionExpiredEvents.tryEmit(Unit)
            }
            response
        }
    }
}
