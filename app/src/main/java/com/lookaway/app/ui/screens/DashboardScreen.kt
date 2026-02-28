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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lookaway.app.ui.theme.*
import com.lookaway.app.ui.viewmodel.DashboardUiState
import com.lookaway.app.ui.viewmodel.DashboardViewModel

/**
 * Main dashboard screen.
 *
 * Single toggle that enables or disables the software privacy screen protector.
 * When enabled, a micro-stripe overlay makes the screen dark from side angles
 * while remaining readable from directly in front — identical to how a physical
 * privacy screen protector works.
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

    if (uiState.shoulderSurfAlert) {
        ShoulderSurfAlertDialog(onDismiss = { viewModel.dismissShoulderSurfAlert() })
    }
    if (uiState.showPermissionDialog) {
        PermissionDialog(
            onAllow   = { viewModel.dismissPermissionDialog() },
            onDismiss = { viewModel.dismissPermissionDialog() },
            intent    = viewModel.overlayPermissionIntent()
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "LookAway",
                            style      = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Privacy Screen Protector",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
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
            verticalArrangement   = Arrangement.spacedBy(16.dp),
            horizontalAlignment   = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            // ── Main toggle card ──────────────────────────────────────────
            PrivacyToggleCard(
                isEnabled         = uiState.settings.isEnabled,
                intensity         = uiState.settings.intensity,
                onToggle          = { viewModel.toggleOverlay(it) },
                onIntensityChange = { viewModel.updateIntensity(it) }
            )

            // ── How it works explainer ────────────────────────────────────
            HowItWorksCard()

            // ── Quick links ───────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick  = onNavigateToWhitelist,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("App Whitelist")
                }
                OutlinedButton(
                    onClick  = onNavigateToPrivacyPolicy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Privacy Policy")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Privacy Toggle Card ───────────────────────────────────────────────────────

@Composable
private fun PrivacyToggleCard(
    isEnabled: Boolean,
    intensity: Float,
    onToggle: (Boolean) -> Unit,
    onIntensityChange: (Float) -> Unit
) {
    val gradient = if (isEnabled) {
        Brush.linearGradient(listOf(Color(0xFF0A1628), Color(0xFF0D47A1), Color(0xFF1565C0)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF1A1A2E), Color(0xFF16213E), Color(0xFF0F3460)))
    }

    val pulseAnim = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseAnim.animateFloat(
        initialValue  = if (isEnabled) 0.4f else 0f,
        targetValue   = if (isEnabled) 1f else 0f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label         = "pulse_alpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (isEnabled) 24.dp else 4.dp, RoundedCornerShape(32.dp)),
        shape  = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(28.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {

                // ── Status + Switch row ───────────────────────────────────
                Row(
                    modifier             = Modifier.fillMaxWidth(),
                    verticalAlignment    = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text       = if (isEnabled) "Privacy ON" else "Privacy OFF",
                            style      = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color      = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text  = if (isEnabled)
                                "Screen is dark from the sides"
                            else
                                "Toggle to protect your screen",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Switch(
                        checked         = isEnabled,
                        onCheckedChange = onToggle,
                        modifier        = Modifier.scale(1.4f),
                        colors          = SwitchDefaults.colors(
                            checkedThumbColor    = Color.White,
                            checkedTrackColor    = Color(0xFF2979FF).copy(alpha = 0.7f),
                            uncheckedThumbColor  = Color.White.copy(alpha = 0.6f),
                            uncheckedTrackColor  = Color.White.copy(alpha = 0.15f)
                        )
                    )
                }

                // ── Live indicator ─────────────────────────────────────────
                AnimatedVisibility(
                    visible = isEnabled,
                    enter   = fadeIn() + expandVertically(),
                    exit    = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E5FF).copy(alpha = pulseAlpha))
                        )
                        Text(
                            "Privacy filter active  •  Side view blocked",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF00E5FF)
                        )
                    }
                }

                // ── Intensity (stripe opacity) slider ──────────────────────
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.FilterAlt,
                                contentDescription = null,
                                tint   = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Filter Strength",
                                style      = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color      = Color.White
                            )
                        }
                        Text(
                            text  = when {
                                intensity >= 0.80f -> "Strong (darker front)"
                                intensity >= 0.65f -> "Balanced ✓"
                                else              -> "Light (more readable)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                    Slider(
                        value         = intensity,
                        onValueChange = onIntensityChange,
                        valueRange    = 0.5f..1.0f,   // Minimum 50% — below this has no side-blocking effect
                        enabled       = isEnabled,
                        colors        = SliderDefaults.colors(
                            thumbColor            = Color.White,
                            activeTrackColor      = Color.White.copy(alpha = 0.9f),
                            inactiveTrackColor    = Color.White.copy(alpha = 0.2f),
                            disabledThumbColor    = Color.White.copy(alpha = 0.3f),
                            disabledActiveTrackColor = Color.White.copy(alpha = 0.2f)
                        )
                    )
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Front readable",  style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
                        Text("Sides blocked",   style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

// ── How It Works Explainer ────────────────────────────────────────────────────

@Composable
private fun HowItWorksCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(20.dp),
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "How It Works",
                style      = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color      = MaterialTheme.colorScheme.onSurface
            )
            ExplainerRow(
                icon        = Icons.Default.ViewColumn,
                iconTint    = Color(0xFF42A5F5),
                title       = "Micro-stripe filter",
                description = "Draws 1px-wide alternating black & transparent stripes across your screen — the same principle as a physical privacy film."
            )
            ExplainerRow(
                icon        = Icons.Default.Visibility,
                iconTint    = Color(0xFF66BB6A),
                title       = "Front: readable",
                description = "Straight-on, your eyes blend the stripes and you can still read the screen normally (slightly dimmed)."
            )
            ExplainerRow(
                icon        = Icons.Default.VisibilityOff,
                iconTint    = Color(0xFFEF5350),
                title       = "Sides: dark",
                description = "At 30–60° viewing angles, the black stripes block the transparent gaps — the screen appears dark to shoulder-surfers."
            )
        }
    }
}

@Composable
private fun ExplainerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    description: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment     = Alignment.Top
    ) {
        Box(
            modifier          = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.15f)),
            contentAlignment  = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style      = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color      = MaterialTheme.colorScheme.onSurface
            )
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                lineHeight = 18.sp
            )
        }
    }
}

// ── Dialogs ──────────────────────────────────────────────────────────────────

@Composable
private fun ShoulderSurfAlertDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon    = { Icon(Icons.Default.Warning, contentDescription = null, tint = RiskCritical) },
        title   = { Text("Shoulder Surf Detected!") },
        text    = { Text("Multiple faces detected near your screen. Privacy filter has been applied.") },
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
        icon    = { Icon(Icons.Default.Security, contentDescription = null) },
        title   = { Text("Overlay Permission Required") },
        text    = { Text("LookAway needs permission to draw over other apps to display the privacy filter.") },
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
