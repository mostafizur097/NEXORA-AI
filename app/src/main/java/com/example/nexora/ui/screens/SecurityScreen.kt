package com.example.nexora.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.calling.CallingManager
import com.example.nexora.core.SystemUtils
import com.example.nexora.core.UserSettings
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@Composable
fun SecurityScreen(
    vm: NexoraViewModel,
    settings: UserSettings
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val keystore by vm.keystoreStatus.collectAsStateWithLifecycle()
    var showWipeConfirm by remember { mutableStateOf(false) }

    val multiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.refreshTelemetry()
    }

    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val hasContacts = CallingManager.hasContactsPermission(context)
    val hasCall = CallingManager.hasCallPermission(context)
    val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true
    val hasWriteSettings = SystemUtils.safeCanWriteSettings(context)
    val accessibilityOn = SystemUtils.isAccessibilityEnabled(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Security & Privacy", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Zero-trust controls, live permission status & automation allowlist",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Emergency Stop Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (settings.emergencyStopActive) sem.danger else sem.glassBorder
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, tint = sem.danger)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Emergency Automation Stop", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (settings.emergencyStopActive) "All automated actions, voice listening & Termux launches are halted."
                        else "Immediately pause all AI tasks, voice listening, and device automation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { vm.triggerEmergencyStop() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("emergency_stop_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (settings.emergencyStopActive) sem.success else sem.danger
                )
            ) {
                Text(if (settings.emergencyStopActive) "Resume Automation" else "EMERGENCY STOP")
            }
        }

        // Android Keystore Vault Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = sem.cyan)
                    Text("Android Keystore Vault", style = MaterialTheme.typography.titleMedium)
                }
                StatusPill(
                    label = if (keystore.isAvailable) "ACTIVE" else "ERROR",
                    dotColor = if (keystore.isAvailable) sem.success else sem.danger
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("${keystore.algorithm} • ${keystore.keyAlias}", style = MaterialTheme.typography.labelMedium, color = sem.cyan)
            Text(keystore.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Gemini runs via Firebase AI Logic + App Check. Zero API keys are hardcoded inside the APK.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Permission Dashboard
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = sem.cyan)
                    Text("Permission Manager", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            PermissionRow("Microphone (Voice)", hasMic)
            PermissionRow("Contacts (Search & Aliases)", hasContacts)
            PermissionRow("Call Phone (Confirmed calls)", hasCall)
            PermissionRow("Notifications (Reminders)", hasNotif)
            PermissionRow("Modify System Settings (Brightness)", hasWriteSettings)
            PermissionRow("Accessibility Service (Optional)", accessibilityOn)

            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val list = mutableListOf(
                            Manifest.permission.RECORD_AUDIO,
                            Manifest.permission.READ_CONTACTS,
                            Manifest.permission.CALL_PHONE
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            list.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        multiPermLauncher.launch(list.toTypedArray())
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grant_runtime_permissions_button")
                ) {
                    Text("Request Permissions")
                }
                OutlinedButton(
                    onClick = { SystemUtils.openAppSettings(context) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("App Settings")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { SystemUtils.openWriteSettingsPermission(context) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Write Settings")
                }
                OutlinedButton(
                    onClick = { SystemUtils.openSettingsAction(context, Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Accessibility")
                }
            }
        }

        // Automation Allowlist
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Automation Allowlist", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            AllowlistToggle("Launch installed apps", settings.allowAppLaunch) { vm.setAllowAppLaunch(it) }
            AllowlistToggle("Open system Settings panels", settings.allowSettingsOpen) { vm.setAllowSettings(it) }
            AllowlistToggle("Browser search & navigation", settings.allowBrowserActions) { vm.setAllowBrowser(it) }
            AllowlistToggle("Termux script handoff", settings.allowTermuxLaunch) { vm.setAllowTermux(it) }
        }

        // Data Controls
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Privacy & Data Controls", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { vm.exportAllData() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text("Export JSON")
                }
                OutlinedButton(
                    onClick = { showWipeConfirm = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = sem.danger)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text("Wipe Data")
                }
            }
        }
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Wipe Local Data?") },
            text = { Text("This deletes all saved conversation history, memories, and automation logs from your device.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.wipeAllData()
                        showWipeConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = sem.danger)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showWipeConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean) {
    val sem = LocalNexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        StatusPill(
            label = if (granted) "GRANTED" else "NEEDED",
            dotColor = if (granted) sem.success else sem.warning
        )
    }
}

@Composable
private fun AllowlistToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
