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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lookaway.app.ai.RiskScore
import com.lookaway.app.core.domain.PrivacyMode
import com.lookaway.app.core.domain.RiskLevel
import com.lookaway.app.ui.components.RiskMeterGauge
import com.lookaway.app.ui.theme.*
import com.lookaway.app.ui.viewmodel.DashboardUiState
import com.lookaway.app.ui.viewmodel.DashboardViewModel

/**
 * Main dashboard screen.
 *
 * Displays:
 *  - Privacy toggle (large hero switch)
 *  - Mode selector (horizontal chip row)
 *  - Intensity slider
 *  - AI/Gaze toggles
 *  - Real-time Risk Meter gauge
 *  - Shoulder surf alert dialog
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToWhitelist: () -> Unit,
    onNavigateToPrivacyPolicy: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Shoulder surf alert dialog
    if (uiState.shoulderSurfAlert) {
        ShoulderSurfAlertDialog(onDismiss = { viewModel.dismissShoulderSurfAlert() })
    }

    // Permission dialog
    if (uiState.showPermissionDialog) {
        PermissionDialog(
            onAllow = {
                viewModel.dismissPermissionDialog()
                // Handled by the caller via startActivity
            },
            onDismiss = { viewModel.dismissPermissionDialog() },
            intent = viewModel.overlayPermissionIntent()
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "LookAway",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // ── Hero Privacy Toggle ────────────────────────────────────────
            PrivacyHeroCard(
                isEnabled = uiState.settings.isEnabled,
                onToggle = { viewModel.toggleOverlay(it) }
            )

            // ── Risk Meter ────────────────────────────────────────────────
            RiskMeterCard(riskScore = uiState.riskScore)

            // ── Mode Selector ─────────────────────────────────────────────
            ModeSelectorCard(
                currentMode = uiState.settings.mode,
                onModeSelected = { viewModel.selectMode(it) }
            )

            // ── Intensity Slider ──────────────────────────────────────────
            IntensityCard(
                intensity = uiState.settings.intensity,
                onIntensityChange = { viewModel.updateIntensity(it) }
            )

            // ── AI & Gaze Controls ────────────────────────────────────────
            AiControlsCard(
                aiEnabled = uiState.settings.aiDetectionEnabled,
                gazeEnabled = uiState.settings.gazeTrackingEnabled,
                onAiToggle = { viewModel.toggleAiDetection(it) },
                onGazeToggle = { viewModel.toggleGazeTracking(it) }
            )

            // ── Quick links ───────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onNavigateToWhitelist,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Whitelist")
                }
                OutlinedButton(
                    onClick = onNavigateToPrivacyPolicy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Privacy")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Sub-components ─────────────────────────────────────────────────────────────

@Composable
private fun PrivacyHeroCard(isEnabled: Boolean, onToggle: (Boolean) -> Unit) {
    val gradient = if (isEnabled) {
        Brush.linearGradient(listOf(Color(0xFF0D47A1), Color(0xFF4FC3F7)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF1C2340), Color(0xFF2A3060)))
    }

    val pulseAnim = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseAnim.animateFloat(
        initialValue = if (isEnabled) 0.6f else 0f,
        targetValue = if (isEnabled) 1f else 0f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (isEnabled) 16.dp else 4.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(24.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = if (isEnabled) "Protected" else "Unprotected",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isEnabled) "Overlay is active" else "Tap to enable privacy",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = LookAwayBlue.copy(alpha = 0.6f),
                            uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.2f)
                        )
                    )
                }

                if (isEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(LookAwayTeal.copy(alpha = pulseAlpha))
                        )
                        Text(
                            "Live Protection Active",
                            style = MaterialTheme.typography.labelMedium,
                            color = LookAwayTeal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskMeterCard(riskScore: RiskScore) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "Privacy Risk Level",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(16.dp))
            RiskMeterGauge(
                score = riskScore.score,
                riskLevel = riskScore.riskLevel,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ModeSelectorCard(currentMode: PrivacyMode, onModeSelected: (PrivacyMode) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "Privacy Mode",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrivacyMode.entries.forEach { mode ->
                    ModeChip(
                        mode = mode,
                        isSelected = mode == currentMode,
                        onClick = { onModeSelected(mode) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeChip(mode: PrivacyMode, isSelected: Boolean, onClick: () -> Unit) {
    val (icon, label, desc) = modeInfo(mode)
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surface
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                       else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor, fontWeight = FontWeight.SemiBold)
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = contentColor.copy(alpha = 0.7f))
            }
            if (isSelected) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private data class ModeInfoData(val icon: ImageVector, val label: String, val desc: String)
private fun modeInfo(mode: PrivacyMode): ModeInfoData = when (mode) {
    PrivacyMode.CONTRAST_COLLAPSE -> ModeInfoData(Icons.Default.Contrast, "Contrast Collapse", "Gamma-adjusted perception filter")
    PrivacyMode.LUMINANCE_MASK    -> ModeInfoData(Icons.Default.GridOn, "Luminance Mask", "Blue-noise & micro-pattern injection")
    PrivacyMode.PERIPHERAL_BLUR  -> ModeInfoData(Icons.Default.BlurOn, "Peripheral Blur", "Gaussian blur outside gaze zone")
    PrivacyMode.TEMPORAL_SCRAMBLE -> ModeInfoData(Icons.Default.FlashOn, "Temporal Scramble", "Frame-alternating visual noise")
}

@Composable
private fun IntensityCard(intensity: Float, onIntensityChange: (Float) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Effect Intensity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${(intensity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            Slider(
                value = intensity,
                onValueChange = onIntensityChange,
                valueRange = 0.1f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Subtle", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                Text("Maximum", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun AiControlsCard(
    aiEnabled: Boolean,
    gazeEnabled: Boolean,
    onAiToggle: (Boolean) -> Unit,
    onGazeToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("AI Features", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            ToggleRow(
                icon = Icons.Default.Visibility,
                label = "Shoulder Surf Detection",
                subtitle = "Alert when multiple faces detected",
                checked = aiEnabled,
                onCheckedChange = onAiToggle
            )
            Divider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ToggleRow(
                icon = Icons.Default.RemoveRedEye,
                label = "Gaze Zone Tracking",
                subtitle = "Clear screen only where you look",
                checked = gazeEnabled,
                onCheckedChange = onGazeToggle
            )
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ShoulderSurfAlertDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = RiskCritical) },
        title = { Text("Shoulder Surf Detected!") },
        text = { Text("Multiple faces detected near your screen. Privacy mode has been escalated to maximum.") },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    )
}

@Composable
private fun PermissionDialog(onAllow: () -> Unit, onDismiss: () -> Unit, intent: android.content.Intent) {
    val context = androidx.compose.ui.platform.LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Security, contentDescription = null) },
        title = { Text("Overlay Permission Required") },
        text = { Text("LookAway needs permission to draw over other apps to display the privacy overlay.") },
        confirmButton = {
            Button(onClick = {
                context.startActivity(intent)
                onAllow()
            }) { Text("Grant Permission") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
