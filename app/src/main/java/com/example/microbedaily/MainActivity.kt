package com.example.microbedaily

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.microbedaily.data.GeminiAiService
import com.example.microbedaily.data.ScanHistoryRepository
import com.example.microbedaily.data.ScanReportHolder
import com.example.microbedaily.data.UserSession
import com.example.microbedaily.ui.screens.AnalysisReportScreen
import com.example.microbedaily.ui.screens.CameraScreen
import com.example.microbedaily.ui.screens.DashboardScreen
import com.example.microbedaily.ui.screens.LoginScreen
import com.example.microbedaily.ui.screens.PreviousDataScreen
import com.example.microbedaily.ui.screens.SignupScreen
import com.example.microbedaily.ui.screens.SplashScreen
import com.example.microbedaily.ui.theme.MicrobeDailyTheme

object AppRoutes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val DASHBOARD = "dashboard"
    const val PREVIOUS_DATA = "previous_data"
    const val CAMERA = "camera"
    const val ANALYSIS_REPORT = "analysis_report"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UserSession.init(applicationContext)
        ScanHistoryRepository.init(applicationContext)
        GeminiAiService.init(applicationContext)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            MicrobeDailyTheme {
                var currentRoute by rememberSaveable { mutableStateOf(AppRoutes.SPLASH) }
                var selectedZone by rememberSaveable { mutableStateOf(ScanReportHolder.selectedZone) }

                val navigateBackFromReport: () -> Unit = {
                    currentRoute = if (ScanReportHolder.sourceScreen == "Camera") {
                        AppRoutes.CAMERA
                    } else if (ScanReportHolder.sourceScreen == "PreviousData") {
                        AppRoutes.PREVIOUS_DATA
                    } else {
                        AppRoutes.DASHBOARD
                    }
                }

                // Device back-button / gesture compatibility across all screens
                BackHandler(
                    enabled = currentRoute != AppRoutes.SPLASH &&
                        currentRoute != AppRoutes.LOGIN &&
                        currentRoute != AppRoutes.DASHBOARD
                ) {
                    when (currentRoute) {
                        AppRoutes.SIGNUP -> currentRoute = AppRoutes.LOGIN
                        AppRoutes.CAMERA, AppRoutes.PREVIOUS_DATA -> currentRoute = AppRoutes.DASHBOARD
                        AppRoutes.ANALYSIS_REPORT -> navigateBackFromReport()
                    }
                }

                Crossfade(
                    targetState = currentRoute,
                    animationSpec = tween(220),
                    label = "screen_transition"
                ) { route ->
                    when (route) {
                        AppRoutes.SPLASH -> SplashScreen(
                            onNavigateToLogin = {
                                currentRoute = if (UserSession.isLoggedIn()) {
                                    AppRoutes.DASHBOARD
                                } else {
                                    AppRoutes.LOGIN
                                }
                            }
                        )
                        AppRoutes.LOGIN -> LoginScreen(
                            onLoginSuccess = { currentRoute = AppRoutes.DASHBOARD },
                            onNavigateToSignup = { currentRoute = AppRoutes.SIGNUP }
                        )
                        AppRoutes.SIGNUP -> SignupScreen(
                            onSignupSuccess = { currentRoute = AppRoutes.DASHBOARD },
                            onNavigateToLogin = { currentRoute = AppRoutes.LOGIN }
                        )
                        AppRoutes.DASHBOARD -> DashboardScreen(
                            selectedAreaType = selectedZone,
                            onAreaTypeChange = {
                                selectedZone = it
                                ScanReportHolder.selectedZone = it
                            },
                            onLogout = {
                                UserSession.logout()
                                currentRoute = AppRoutes.LOGIN
                            },
                            onNavigateToCamera = {
                                ScanReportHolder.selectedZone = selectedZone
                                currentRoute = AppRoutes.CAMERA
                            },
                            onNavigateToPreviousData = { currentRoute = AppRoutes.PREVIOUS_DATA },
                            onOpenReport = { report ->
                                ScanReportHolder.currentReport = report
                                ScanReportHolder.sourceScreen = "Dashboard"
                                currentRoute = AppRoutes.ANALYSIS_REPORT
                            }
                        )
                        AppRoutes.PREVIOUS_DATA -> PreviousDataScreen(
                            onBackToHome = { currentRoute = AppRoutes.DASHBOARD },
                            onSelectReport = { report ->
                                ScanReportHolder.currentReport = report
                                ScanReportHolder.sourceScreen = "PreviousData"
                                currentRoute = AppRoutes.ANALYSIS_REPORT
                            }
                        )
                        AppRoutes.CAMERA -> CameraScreen(
                            selectedZone = selectedZone,
                            onZoneChange = {
                                selectedZone = it
                                ScanReportHolder.selectedZone = it
                            },
                            onBackToHome = { currentRoute = AppRoutes.DASHBOARD },
                            onNavigateToReport = { currentRoute = AppRoutes.ANALYSIS_REPORT }
                        )
                        AppRoutes.ANALYSIS_REPORT -> AnalysisReportScreen(
                            onBack = navigateBackFromReport,
                            onNavigateToHome = { currentRoute = AppRoutes.DASHBOARD },
                            onRescan = { currentRoute = AppRoutes.CAMERA }
                        )
                    }
                }
            }
        }
    }
}
