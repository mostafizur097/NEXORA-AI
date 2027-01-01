package com.example.nexora.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.core.AiModelChoice
import com.example.nexora.core.NexoraLanguage
import com.example.nexora.core.UserSettings
import com.example.nexora.core.isFirebaseReady
import com.example.nexora.data.CustomCommandEntity
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.NexoraSubScreenHeader
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@Composable
fun SettingsScreen(
    vm: NexoraViewModel,
    settings: UserSettings,
    customCommands: List<CustomCommandEntity>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val storageStatus by vm.storageStatus.collectAsStateWithLifecycle()
    val firebaseReady = remember(context) { isFirebaseReady(context) }
    var nameInput by remember(settings.userName) { mutableStateOf(settings.userName) }
    var showAddCmd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        NexoraSubScreenHeader(
            title = "Settings & AI Config",
            subtitle = "Models, theme, custom commands & About",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // AI Model Selection
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AI Brain Configuration", style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        label = if (firebaseReady) "FIREBASE READY" else "CONFIG NEEDED",
                        dotColor = if (firebaseReady) sem.success else sem.warning
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Powered securely by Firebase AI Logic & App Check. No API keys are stored in the APK.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                AiModelChoice.entries.forEach { choice ->
                    val selected = settings.modelChoice == choice
                    Surface(
                        onClick = { vm.setModelChoice(choice) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else sem.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .testTag("model_${choice.name}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(choice.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(choice.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Appearance & Identity
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Appearance & Profile", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Navy Theme", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = settings.darkTheme,
                        onCheckedChange = { vm.setDarkTheme(it) },
                        modifier = Modifier.testTag("dark_theme_switch")
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        vm.setUserName(nameInput)
                        vm.showBanner("Name updated.")
                    }) { Text("Save") }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NexoraLanguage.entries.forEach { lang ->
                        val active = settings.language == lang
                        OutlinedButton(
                            onClick = { vm.setLanguage(lang) },
                            border = BorderStroke(1.dp, if (active) sem.cyan else sem.glassBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(lang.code.uppercase())
                        }
                    }
                }
            }

            // Custom Voice/Text Commands
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Custom Offline Commands", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { showAddCmd = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add custom command", tint = sem.cyan)
                    }
                }
                if (customCommands.isEmpty()) {
                    Text(
                        "Create custom triggers like \"work mode\" → launch Chrome or open a URL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    customCommands.forEach { cmd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("\"${cmd.triggerPhrase}\"", style = MaterialTheme.typography.titleSmall)
                                Text("${cmd.actionType} → ${cmd.targetValue}", style = MaterialTheme.typography.labelMedium, color = sem.cyan)
                            }
                            IconButton(onClick = { vm.deleteCustomCommand(cmd) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = sem.danger)
                            }
                        }
                    }
                }
            }

            // About & Android Limitations
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("About Bhabona Ai", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Package: com.bhaboba.ai", style = MaterialTheme.typography.labelMedium, color = sem.cyan)
                Text("Version: v1.1.0 (110)", style = MaterialTheme.typography.labelMedium, color = sem.cyan)
                Text("Storage: $storageStatus", style = MaterialTheme.typography.labelMedium, color = sem.cyan)
                Text(
                    "Firebase AI: ${if (firebaseReady) "Initialized & Ready" else "Needs google-services.json for com.bhaboba.ai"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (firebaseReady) sem.success else sem.warning
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Your Personal AI. Your Digital Assistant. Your Control Center.\n\nAndroid Platform Note: Standard apps cannot shut down the phone, silently toggle protected system radios (Wi-Fi/Airplane), bypass OTP/CAPTCHA/biometrics, or record calls secretly. Bhabona Ai uses official Android Intents, Settings Panels, Room, Telecom roles, and transparent user approvals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAddCmd) {
        var trigger by remember { mutableStateOf("") }
        var actionType by remember { mutableStateOf("LAUNCH_APP") }
        var target by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCmd = false },
            title = { Text("New Custom Command") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Trigger phrase") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LAUNCH_APP", "OPEN_URL").forEach { t ->
                            OutlinedButton(
                                onClick = { actionType = t },
                                border = BorderStroke(1.dp, if (actionType == t) sem.cyan else sem.glassBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (t == "LAUNCH_APP") "App" else "URL")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = { Text(if (actionType == "LAUNCH_APP") "App Name (e.g. Chrome)" else "URL (https://...)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (trigger.isNotBlank() && target.isNotBlank()) {
                        vm.addCustomCommand(trigger, actionType, target)
                        showAddCmd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { OutlinedButton(onClick = { showAddCmd = false }) { Text("Cancel") } }
        )
    }
}
