package com.lookaway.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.overlay.PermissionManager
import com.lookaway.app.ui.theme.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Three-step onboarding flow:
 *  1. Welcome — introduces LookAway's purpose.
 *  2. Permissions — guides permission grants.
 *  3. Limitations — sets honest expectations.
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    permissionManager: PermissionManager = androidx.hilt.navigation.compose.hiltViewModel<OnboardingViewModel>().permissionManager,
    preferences: PrivacyPreferences = hiltViewModel<OnboardingViewModel>().preferences
) {
    val viewModel: OnboardingViewModel = hiltViewModel()
    OnboardingContent(
        onFinished = {
            viewModel.markDone()
            onFinished()
        },
        permissionManager = viewModel.permissionManager
    )
}

@Composable
private fun OnboardingContent(
    onFinished: () -> Unit,
    permissionManager: PermissionManager
) {
    var page by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    val pages = listOf(
        OnboardingPage(
            icon = Icons.Default.Shield,
            title = "Welcome to LookAway",
            subtitle = "Your software-based screen privacy shield",
            body = "LookAway uses advanced GPU shader techniques to make your screen content difficult to read from the side — no hardware required.",
            gradient = Brush.linearGradient(listOf(Color(0xFF0D47A1), Color(0xFF4FC3F7)))
        ),
        OnboardingPage(
            icon = Icons.Default.Security,
            title = "Grant Permissions",
            subtitle = "Required to display the privacy overlay",
            body = "LookAway needs permission to draw over other apps. No camera data is stored or shared — all processing is on-device.",
            gradient = Brush.linearGradient(listOf(Color(0xFF1A237E), Color(0xFF7C4DFF)))
        ),
        OnboardingPage(
            icon = Icons.Default.Info,
            title = "Important Limitations",
            subtitle = "Please read before using",
            body = "LookAway enhances perceptual privacy against casual shoulder surfers. It does NOT guarantee protection against:\n• Dedicated cameras or optical equipment\n• Military/high-security threats\n• Physically pressing against your screen",
            gradient = Brush.linearGradient(listOf(Color(0xFF1B5E20), Color(0xFF00BFA5)))
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Page content area
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    slideInHorizontally { it } + fadeIn() togetherWith
                            slideOutHorizontally { -it } + fadeOut()
                },
                label = "onboarding_page"
            ) { targetPage ->
                val p = pages[targetPage]
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(p.gradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            p.icon, contentDescription = null,
                            modifier = Modifier.size(60.dp),
                            tint = Color.White
                        )
                    }

                    Spacer(Modifier.height(32.dp))
                    Text(p.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(p.subtitle, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(20.dp))
                    Text(p.body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f))

                    // Permission card on page 2
                    if (targetPage == 1) {
                        Spacer(Modifier.height(24.dp))
                        PermissionGrantCard(permissionManager = permissionManager)
                    }
                }
            }

            // Bottom nav
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Page dots
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages.size) { idx ->
                        val isSelected = idx == page
                        val width by animateDpAsState(if (isSelected) 24.dp else 8.dp, label = "dot_w")
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (page > 0) {
                        OutlinedButton(onClick = { page-- }) { Text("Back") }
                    } else {
                        Spacer(Modifier.width(80.dp))
                    }

                    Button(
                        onClick = {
                            if (page < pages.size - 1) page++
                            else onFinished()
                        },
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(if (page == pages.size - 1) "Get Started" else "Next")
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionGrantCard(permissionManager: PermissionManager) {
    val context = LocalContext.current
    val hasPermission = remember { mutableStateOf(permissionManager.hasOverlayPermission()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                if (hasPermission.value) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (hasPermission.value) com.lookaway.app.ui.theme.RiskLow else com.lookaway.app.ui.theme.RiskHigh
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Overlay Permission", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    if (hasPermission.value) "Granted" else "Required for overlay",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
            if (!hasPermission.value) {
                FilledTonalButton(onClick = {
                    context.startActivity(permissionManager.overlayPermissionIntent())
                    hasPermission.value = permissionManager.hasOverlayPermission()
                }) { Text("Grant") }
            }
        }
    }
}

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val body: String,
    val gradient: Brush
)
