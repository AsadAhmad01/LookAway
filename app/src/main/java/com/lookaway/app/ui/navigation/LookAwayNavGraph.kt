package com.lookaway.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.lookaway.app.ui.screens.DashboardScreen
import com.lookaway.app.ui.screens.OnboardingScreen
import com.lookaway.app.ui.screens.PrivacyPolicyScreen
import com.lookaway.app.ui.screens.SettingsScreen
import com.lookaway.app.ui.screens.WhitelistScreen

/**
 * Navigation graph for LookAway.
 *
 * Routes:
 *  - onboarding  → First-launch welcome and permission flow
 *  - dashboard   → Main screen with privacy toggle and risk meter
 *  - settings    → Detail settings for all shader parameters
 *  - whitelist   → App-level privacy whitelist manager
 *  - privacy     → In-app privacy policy
 */
@Composable
fun LookAwayNavGraph(
    navController: NavHostController,
    startDestination: String = "dashboard"
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable("onboarding") {
            OnboardingScreen(
                onFinished = {
                    navController.navigate("dashboard") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                }
            )
        }

        composable("dashboard") {
            DashboardScreen(
                onNavigateToSettings = { navController.navigate("settings") },
                onNavigateToWhitelist = { navController.navigate("whitelist") },
                onNavigateToPrivacyPolicy = { navController.navigate("privacy") }
            )
        }

        composable("settings") {
            SettingsScreen(
                onNavigateUp = { navController.navigateUp() },
                onNavigateToWhitelist = { navController.navigate("whitelist") }
            )
        }

        composable("whitelist") {
            WhitelistScreen(
                onNavigateUp = { navController.navigateUp() }
            )
        }

        composable("privacy") {
            PrivacyPolicyScreen(
                onNavigateUp = { navController.navigateUp() }
            )
        }
    }
}
