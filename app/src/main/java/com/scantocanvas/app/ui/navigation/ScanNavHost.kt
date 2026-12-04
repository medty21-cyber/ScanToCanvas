package com.scantocanvas.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.scantocanvas.app.ScanToCanvasApp
import com.scantocanvas.app.ui.activityViewModel
import com.scantocanvas.app.ui.home.HomeScreen
import com.scantocanvas.app.ui.onboarding.OnboardingScreen
import com.scantocanvas.app.ui.preview.DocumentViewModel
import com.scantocanvas.app.ui.preview.PreviewScreen
import com.scantocanvas.app.ui.settings.SettingsScreen
import com.scantocanvas.app.ui.submit.AssignmentScreen
import com.scantocanvas.app.ui.submit.ConfirmScreen
import com.scantocanvas.app.ui.submit.CourseScreen
import com.scantocanvas.app.ui.success.SuccessScreen

object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val PREVIEW = "preview"
    const val COURSES = "courses"
    const val ASSIGNMENTS = "assignments"
    const val CONFIRM = "confirm"
    const val SUCCESS = "success"
    const val SETTINGS = "settings"
}

@Composable
fun ScanNavHost() {
    val app = LocalContext.current.applicationContext as ScanToCanvasApp
    val start = androidx.compose.runtime.remember {
        if (app.container.credentialRepository.hasCredentials()) Routes.HOME else Routes.ONBOARDING
    }
    val nav = rememberNavController()
    val documentViewModel: DocumentViewModel = activityViewModel()

    NavHost(navController = nav, startDestination = start) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    nav.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.HOME) {
            HomeScreen(
                onReview = { nav.navigate(Routes.PREVIEW) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.PREVIEW) {
            PreviewScreen(
                onBack = { nav.popBackStack() },
                onSubmit = { nav.navigate(Routes.COURSES) },
            )
        }
        composable(Routes.COURSES) {
            CourseScreen(
                onBack = { nav.popBackStack() },
                onCourseSelected = { nav.navigate(Routes.ASSIGNMENTS) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.ASSIGNMENTS) {
            AssignmentScreen(
                onBack = { nav.popBackStack() },
                onAssignmentSelected = { nav.navigate(Routes.CONFIRM) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.CONFIRM) {
            ConfirmScreen(
                onBack = { nav.popBackStack() },
                onSubmitted = {
                    nav.navigate(Routes.SUCCESS) {
                        popUpTo(Routes.HOME)
                    }
                },
                onSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.SUCCESS) {
            SuccessScreen(
                onScanAnother = {
                    documentViewModel.discard()
                    nav.popBackStack(Routes.HOME, inclusive = false)
                },
                onHome = { nav.popBackStack(Routes.HOME, inclusive = false) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onSaved = { nav.popBackStack() },
                onCleared = {
                    nav.navigate(Routes.ONBOARDING) {
                        popUpTo(nav.graph.startDestinationId) { inclusive = true }
                    }
                },
            )
        }
    }
}
