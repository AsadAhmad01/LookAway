package com.lookaway.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.ui.navigation.LookAwayNavGraph
import com.lookaway.app.ui.theme.LookAwayTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/**
 * Single-activity host for the LookAway Compose UI.
 *
 * Handles splash screen, edge-to-edge display, and provides the root
 * [NavController] to the [LookAwayNavGraph].
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferences: PrivacyPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Determine start destination synchronously on first launch
        val onboardingDone = runBlocking { preferences.isOnboardingDone.first() }

        setContent {
            LookAwayTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    LookAwayNavGraph(
                        navController = navController,
                        startDestination = if (onboardingDone) "dashboard" else "onboarding"
                    )
                }
            }
        }
    }
}
