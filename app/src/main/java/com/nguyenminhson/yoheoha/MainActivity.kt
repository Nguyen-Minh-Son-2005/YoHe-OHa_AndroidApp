package com.nguyenminhson.yoheoha

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nguyenminhson.yoheoha.di.AppContainer
import com.nguyenminhson.yoheoha.ui.navigation.Screen
import com.nguyenminhson.yoheoha.ui.screens.auth.AuthScreen
import com.nguyenminhson.yoheoha.ui.screens.main.MainScaffold
import com.nguyenminhson.yoheoha.ui.screens.onboarding.OnboardingScreen
import com.nguyenminhson.yoheoha.ui.screens.splash.AnimatedSplashScreen
import com.nguyenminhson.yoheoha.ui.theme.ScreenBackground
import com.nguyenminhson.yoheoha.ui.theme.YoheohaTheme
import com.nguyenminhson.yoheoha.ui.viewmodel.AuthViewModel
import com.nguyenminhson.yoheoha.ui.viewmodel.DashboardViewModel
import com.nguyenminhson.yoheoha.ui.viewmodel.OnboardingViewModel
import com.nguyenminhson.yoheoha.ui.viewmodel.SessionViewModel
import com.nguyenminhson.yoheoha.ui.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as YoheOhaApplication).container

    private val sessionViewModel: SessionViewModel by viewModels {
        SessionViewModel.provideFactory(appContainer)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YoheohaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ScreenBackground
                ) {
                    YoheOhaApp(
                        container = appContainer,
                        sessionViewModel = sessionViewModel
                    )
                }
            }
        }
    }
}

@Composable
fun YoheOhaApp(
    container: AppContainer,
    sessionViewModel: SessionViewModel
) {
    val navController = rememberNavController()
    val currentProfile by sessionViewModel.currentProfile.collectAsState()
    val isProfileLoading by sessionViewModel.isProfileLoading.collectAsState()
    val sessionExpiredMessage by sessionViewModel.sessionExpiredMessage.collectAsState()

    LaunchedEffect(Unit) {
        sessionViewModel.navigateToAuthEvents.collect {
            navController.navigate(Screen.Auth.route) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        enterTransition = { fadeIn(animationSpec = tween(320)) },
        exitTransition = { fadeOut(animationSpec = tween(320)) }
    ) {
        composable(Screen.Splash.route) {
            AnimatedSplashScreen(
                isLoadingData = isProfileLoading,
                onSplashFinished = {
                    val targetRoute = when {
                        !sessionViewModel.isLoggedIn() -> Screen.Auth.route
                        !sessionViewModel.isOnboardingCompleted() -> Screen.Onboarding.route
                        else -> Screen.Main.route
                    }
                    navController.navigate(targetRoute) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Auth.route) {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.provideFactory(container)
            )
            LaunchedEffect(sessionExpiredMessage) {
                sessionExpiredMessage?.let { msg ->
                    authViewModel.setExternalError(msg)
                    sessionViewModel.consumeSessionExpiredMessage()
                }
            }
            AuthScreen(
                viewModel = authViewModel,
                onNavigateToMain = { nickname, email, profile ->
                    sessionViewModel.onAuthenticated(nickname, email, profile)
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                    }
                },
                onNavigateToOnboarding = { nickname, email ->
                    sessionViewModel.onAuthenticated(nickname, email, null)
                    navController.navigate(Screen.Onboarding.route) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Onboarding.route) {
            val onboardingViewModel: OnboardingViewModel = viewModel(
                factory = OnboardingViewModel.provideFactory(container)
            )
            LaunchedEffect(Unit) {
                if (sessionViewModel.isOnboardingCompleted()) {
                    sessionViewModel.ensureProfileLoaded()
                }
            }
            LaunchedEffect(currentProfile) {
                onboardingViewModel.syncFromProfileIfAvailable(currentProfile)
            }
            OnboardingScreen(
                viewModel = onboardingViewModel,
                onFinishOnboarding = { savedProfile ->
                    sessionViewModel.onProfileSaved(savedProfile)
                    val poppedBackToMain = navController.popBackStack(
                        Screen.Main.route,
                        inclusive = false
                    )
                    if (!poppedBackToMain) {
                        navController.navigate(Screen.Main.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.Main.route) {
            val dashboardViewModel: DashboardViewModel = viewModel(
                factory = DashboardViewModel.provideFactory(container)
            )
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.provideFactory(container)
            )
            MainScaffold(
                sessionViewModel = sessionViewModel,
                dashboardViewModel = dashboardViewModel,
                settingsViewModel = settingsViewModel,
                onNavigateToOnboarding = {
                    navController.navigate(Screen.Onboarding.route)
                },
                onNavigateToAuth = {
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                }
            )
        }
    }
}
