package com.example.nexora.ui.screens

import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NetworkCell
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.core.SystemUtils
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@Composable
fun ControlHubScreen(
    vm: NexoraViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val torchOn by vm.flashlightOn.collectAsStateWithLifecycle()
    val apps by vm.installedApps.collectAsStateWithLifecycle()
    var appSearch by remember { mutableStateOf("") }
    val accessibilityActive = SystemUtils.isAccessibilityEnabled(context)

    LaunchedEffect(Unit) {
        vm.refreshTelemetry()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Control Center",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "${telemetry.deviceModel} • ${telemetry.androidVersion}",
            style = MaterialTheme.typography.labelMedium,
            color = sem.cyan
        )

        // Super Agent Module Launch Grid
        Text(
            "Super Agent Modules",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        val modules = listOf(
            Triple("calling", "Calling", Icons.Rounded.Call),
            Triple("browser", "Browser", Icons.Rounded.Public),
            Triple("productivity", "Assistant", Icons.Rounded.TaskAlt),
            Triple("termux", "Termux", Icons.Rounded.Terminal),
            Triple("research", "Research", Icons.Rounded.Search),
            Triple("tasks", "Automation", Icons.Rounded.Checklist),
            Triple("history", "Logs", Icons.Rounded.History),
            Triple("settings", "Settings", Icons.Rounded.Settings)
        )
        modules.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { (route, label, icon) ->
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_tile_$route"),
                        onClick = { onNavigate(route) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = sem.cyan, modifier = Modifier.size(24.dp))
                            Text(
                                label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Direct Hardware Controls
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Device Controls", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Button(
                    onClick = { vm.toggleFlashlight() },
                    modifier = Modifier.testTag("flashlight_toggle_button")
                ) {
                    Icon(
                        if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text(if (torchOn) "Torch ON" else "Torch OFF", maxLines = 1, softWrap = false)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = sem.cyan)
                Text(
                    "Media Volume: ${telemetry.mediaVolume}/${telemetry.maxMediaVolume}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Slider(
                value = telemetry.mediaVolume.toFloat(),
                onValueChange = { vm.setMediaVolume(it.toInt()) },
                valueRange = 0f..telemetry.maxMediaVolume.toFloat()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    AudioManager.RINGER_MODE_NORMAL to "Ring",
                    AudioManager.RINGER_MODE_VIBRATE to "Vibrate",
                    AudioManager.RINGER_MODE_SILENT to "Silent"
                ).forEach { (mode, label) ->
                    val active = telemetry.ringerMode == mode
                    OutlinedButton(
                        onClick = { vm.setRingerMode(mode) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (active) sem.cyan else sem.glassBorder
                        )
                    ) {
                        Text(
                            label,
                            maxLines = 1,
                            softWrap = false,
                            color = if (active) sem.cyan else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = sem.cyan)
                    Text(
                        "Brightness (${(telemetry.brightness * 100) / 255}%)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!telemetry.canWriteSettings) {
                    OutlinedButton(onClick = { SystemUtils.openWriteSettingsPermission(context) }) {
                        Text("Allow", color = sem.cyan)
                    }
                }
            }
            Slider(
                value = telemetry.brightness.toFloat().coerceIn(10f, 255f),
                onValueChange = { vm.setBrightness(it.toInt()) },
                valueRange = 10f..255f,
                enabled = telemetry.canWriteSettings
            )
            if (!telemetry.canWriteSettings) {
                Text(
                    "Android requires 'Modify System Settings' permission for direct brightness control.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // System Settings Shortcuts
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("System Settings Panels", style = MaterialTheme.typography.titleMedium)
            Text(
                "Modern Android protects radio toggles; Bhabona Ai opens the official system panels cleanly.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            val shortcuts = listOf(
                Triple("Wi-Fi", Icons.Rounded.Wifi, Settings.ACTION_WIFI_SETTINGS),
                Triple("Bluetooth", Icons.Rounded.Bluetooth, Settings.ACTION_BLUETOOTH_SETTINGS),
                Triple("Mobile", Icons.Rounded.NetworkCell, Settings.ACTION_DATA_ROAMING_SETTINGS),
                Triple("Airplane", Icons.Rounded.Flight, Settings.ACTION_AIRPLANE_MODE_SETTINGS),
                Triple("Location", Icons.Rounded.LocationOn, Settings.ACTION_LOCATION_SOURCE_SETTINGS),
                Triple("Battery", Icons.Rounded.BatterySaver, Settings.ACTION_BATTERY_SAVER_SETTINGS),
                Triple("DND / Notif", Icons.Rounded.Notifications, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                Triple("Display", Icons.Rounded.Brightness6, Settings.ACTION_DISPLAY_SETTINGS)
            )
            shortcuts.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { (label, icon, action) ->
                        Surface(
                            onClick = { SystemUtils.openSettingsAction(context, action) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, sem.glassBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = sem.cyan)
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // Accessibility Service status
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = sem.cyan)
                    Text("Screen Assistant", style = MaterialTheme.typography.titleMedium)
                }
                StatusPill(
                    label = if (accessibilityActive) "ENABLED" else "OFF",
                    dotColor = if (accessibilityActive) sem.success else sem.warning
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Optional Accessibility Service reports active app context when explicitly enabled. It never captures passwords, OTPs, or banking screens.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { SystemUtils.openSettingsAction(context, Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Accessibility Settings")
            }
        }

        // Installed Apps Launcher
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Installed Apps (${apps.size})", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = appSearch,
                onValueChange = { appSearch = it },
                placeholder = { Text("Search installed apps...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            val filtered = apps.filter {
                appSearch.isBlank() || it.label.contains(appSearch, ignoreCase = true)
            }.take(18)
            filtered.forEach { app ->
                Surface(
                    onClick = {
                        val ok = SystemUtils.launchAppByPackage(context, app.packageName)
                        if (!ok) vm.showBanner("Could not launch ${app.label}.")
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, sem.glassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Text("Open", style = MaterialTheme.typography.labelLarge, color = sem.cyan)
                    }
                }
            }
        }
    }
}
