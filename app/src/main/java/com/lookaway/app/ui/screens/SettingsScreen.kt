package com.lookaway.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lookaway.app.core.domain.BlendMode
import com.lookaway.app.core.domain.PrivacySettings
import com.lookaway.app.ui.viewmodel.SettingsViewModel

/**
 * Settings screen providing fine-grained control over all shader parameters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateUp: () -> Unit,
    onNavigateToWhitelist: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // Contrast Collapse settings
            SectionCard(title = "Contrast Collapse", icon = Icons.Default.Contrast) {
                LabeledSlider(
                    label = "Gamma",
                    value = settings.gamma,
                    valueRange = 0.2f..3.0f,
                    onValueChange = viewModel::updateGamma,
                    displayValue = "%.2f".format(settings.gamma)
                )
            }

            // Peripheral Blur settings
            SectionCard(title = "Peripheral Blur", icon = Icons.Default.BlurOn) {
                LabeledSlider(
                    label = "Blur Radius",
                    value = settings.blurRadius,
                    valueRange = 2f..25f,
                    onValueChange = viewModel::updateBlurRadius,
                    displayValue = "${settings.blurRadius.toInt()} px"
                )
                LabeledSlider(
                    label = "Falloff Gradient",
                    value = settings.blurFalloff,
                    valueRange = 0f..1f,
                    onValueChange = viewModel::updateBlurFalloff,
                    displayValue = "%.0f%%".format(settings.blurFalloff * 100)
                )
            }

            // Luminance Mask settings
            SectionCard(title = "Luminance Mask", icon = Icons.Default.GridOn) {
                LabeledSlider(
                    label = "Pattern Density",
                    value = settings.maskDensity,
                    valueRange = 0f..1f,
                    onValueChange = viewModel::updateMaskDensity,
                    displayValue = "%.0f%%".format(settings.maskDensity * 100)
                )
                Spacer(Modifier.height(8.dp))
                Text("Blend Mode", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BlendMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.maskBlendMode == mode,
                            onClick = { viewModel.updateBlendMode(mode) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }

            // Temporal Scramble settings
            SectionCard(title = "Temporal Scramble", icon = Icons.Default.FlashOn) {
                LabeledSlider(
                    label = "Target Hz",
                    value = settings.temporalScrambleHz.toFloat(),
                    valueRange = 30f..120f,
                    onValueChange = { viewModel.updateTemporalHz(it.toInt()) },
                    displayValue = "${settings.temporalScrambleHz} Hz"
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text("Eye Safety: High-frequency flicker may cause discomfort for photosensitive users.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // AI settings
            SectionCard(title = "AI Detection", icon = Icons.Default.FaceRetouchingNatural) {
                LabeledSlider(
                    label = "Reaction Delay",
                    value = settings.reactionDelayMs.toFloat(),
                    valueRange = 0f..500f,
                    onValueChange = { viewModel.updateReactionDelay(it.toLong()) },
                    displayValue = "${settings.reactionDelayMs} ms"
                )
            }

            // App & Service
            SectionCard(title = "App & Service", icon = Icons.Default.Settings) {
                ToggleSettingRow(
                    label = "Auto-adapt to brightness",
                    subtitle = "Scales intensity based on ambient light",
                    checked = settings.autoAdaptBrightness,
                    onCheckedChange = viewModel::updateAutoAdaptBrightness
                )
                Divider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ToggleSettingRow(
                    label = "Start on Boot",
                    subtitle = "Resume overlay after device restart",
                    checked = settings.startOnBoot,
                    onCheckedChange = viewModel::updateStartOnBoot
                )
                Divider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("App Whitelist", style = MaterialTheme.typography.labelLarge)
                        Text("${settings.whitelistedApps.size} apps selected", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    FilledTonalButton(onClick = onNavigateToWhitelist) {
                        Text("Manage")
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayValue: String
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(displayValue, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
    )
}

@Composable
private fun ToggleSettingRow(label: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
