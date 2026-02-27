package com.lookaway.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * In-app privacy policy screen.
 * Explains data handling: no cloud uploads, on-device processing only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(onNavigateUp: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy Policy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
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
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            PolicySection(title = "Camera Usage", icon = Icons.Default.CameraAlt) {
                "LookAway uses the front camera ONLY for face detection to enable shoulder-surf detection and gaze-based clear zone tracking. " +
                "No camera frames, images, or videos are stored on device or transmitted to any server."
            }

            PolicySection(title = "Data Storage", icon = Icons.Default.Storage) {
                "The only data stored on your device are your app preferences (privacy mode, intensity settings, whitelist). " +
                "These are stored locally using Android's DataStore and are never synchronized to any cloud service."
            }

            PolicySection(title = "Network Usage", icon = Icons.Default.Wifi) {
                "LookAway does NOT require any network connection and makes NO network requests. " +
                "All processing — including face detection — happens entirely on-device using ML Kit's local models."
            }

            PolicySection(title = "Permissions Explained", icon = Icons.Default.Security) {
                "• SYSTEM_ALERT_WINDOW — to display the privacy overlay on top of other apps\n" +
                "• CAMERA — front camera for face/gaze detection only\n" +
                "• FOREGROUND_SERVICE — to keep the overlay running reliably\n" +
                "• PACKAGE_USAGE_STATS — to detect foreground app for whitelist mode\n" +
                "• REQUEST_IGNORE_BATTERY_OPTIMIZATIONS — to prevent the service being killed"
            }

            PolicySection(title = "Limitations Disclaimer", icon = Icons.Default.Info) {
                "LookAway provides perceptual privacy enhancement only. It is NOT designed for:\n" +
                "• Military or government-level security\n" +
                "• Protection against optical or camera-based snooping\n" +
                "• Physical light-blocking equivalent to a privacy screen filter\n\n" +
                "It is designed to reduce casual shoulder surfing in everyday environments."
            }

            PolicySection(title = "Contact", icon = Icons.Default.Email) {
                "For privacy-related questions, open an issue at:\ngithub.com/lookaway-app"
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PolicySection(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, body: () -> String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Text(body(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
        }
    }
}
