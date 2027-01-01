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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.nexora.termux.CommandRisk
import com.example.nexora.termux.TermuxBridge
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.NexoraSubScreenHeader
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@Composable
fun TermuxScreen(
    vm: NexoraViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val installed = TermuxBridge.isTermuxInstalled(context)
    var commandInput by remember { mutableStateOf("python3 --version && git status -sb") }
    val validation = remember(commandInput) { TermuxBridge.validateCommand(commandInput) }

    val riskColor = when (validation.risk) {
        CommandRisk.SAFE -> sem.success
        CommandRisk.REVIEW -> sem.warning
        CommandRisk.HIGH_RISK -> sem.danger
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NexoraSubScreenHeader(
            title = "Termux Console",
            subtitle = "Rootless Python, Git & FastAPI handoff",
            onBack = onBack,
            trailing = {
                StatusPill(
                    label = if (installed) "INSTALLED" else "MISSING",
                    dotColor = if (installed) sem.success else sem.warning
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Command Validator", style = MaterialTheme.typography.titleMedium)
                    StatusPill(label = validation.risk.name, dotColor = riskColor)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    textStyle = MaterialTheme.typography.labelMedium,
                    label = { Text("Shell / Python / Git command") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("termux_command_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    validation.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = riskColor
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            vm.requestTermuxRun(commandInput, validation.risk == CommandRisk.HIGH_RISK)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("termux_run_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text(if (installed) "Copy & Open Termux" else "Copy & Share")
                    }
                    OutlinedButton(
                        onClick = {
                            TermuxBridge.copyToClipboard(context, commandInput)
                            vm.showBanner("Command copied to clipboard.")
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy")
                    }
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, tint = sem.cyan)
                    Text("Quick Templates (Rootless)", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                TermuxBridge.templates.forEach { tpl ->
                    Surface(
                        onClick = { commandInput = tpl.command },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, sem.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tpl.title, style = MaterialTheme.typography.titleSmall)
                                StatusPill(label = tpl.category.uppercase(), dotColor = sem.cyan)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(tpl.command, style = MaterialTheme.typography.labelMedium, color = sem.cyan)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Security Note", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Android isolates apps without root access. Bhabona Ai validates commands first and hands them off securely to Termux so you stay in full control.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
