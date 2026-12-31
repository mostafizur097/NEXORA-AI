package com.example.nexora.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.data.AutomationLogEntity
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.EmptyStatePanel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.NexoraSubScreenHeader
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TaskPlannerScreen(
    vm: NexoraViewModel,
    onBack: () -> Unit
) {
    val sem = LocalNexoraColors.current
    var goal by remember { mutableStateOf("") }
    val plan by vm.taskPlan.collectAsStateWithLifecycle()
    val loading by vm.planningLoading.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        NexoraSubScreenHeader(
            title = "Task Automation Engine",
            subtitle = "Multi-step Gemini JSON planning & approval",
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = { Text("Describe your goal (BN or EN)") },
                    placeholder = { Text("e.g., Plan my Android GitHub release workflow") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("planner_goal_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { vm.generateTaskPlan(goal) },
                    enabled = !loading && goal.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("planner_generate_button")
                ) {
                    if (loading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    else Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text(if (loading) "Planning..." else "Generate Multi-Step Plan")
                }
            }

            val currentPlan = plan
            if (currentPlan != null) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(currentPlan.summary, style = MaterialTheme.typography.titleMedium, color = sem.cyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    currentPlan.steps.forEach { step ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${step.stepNumber}. ${step.action}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                if (step.requiresApproval) {
                                    StatusPill(label = "APPROVAL", dotColor = sem.warning)
                                }
                            }
                            Text(step.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { vm.applyPlanToTasks() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAddCheck, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text("Save All Steps to Tasks")
                    }
                }
            }
        }
    }
}

@Composable
fun AutomationHistoryScreen(
    vm: NexoraViewModel,
    logs: List<AutomationLogEntity>,
    onBack: () -> Unit
) {
    val sem = LocalNexoraColors.current
    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm:ss", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize()) {
        NexoraSubScreenHeader(
            title = "Automation History",
            subtitle = "${logs.size} audited local actions",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { vm.clearLogs() }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear logs", tint = sem.danger)
                }
            }
        )

        if (logs.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.History,
                title = "No automation logs yet",
                message = "Every executed command, AI chat, approval, or blocked action appears here transparently."
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs, key = { it.id }) { log ->
                    val statusColor = when (log.status) {
                        "SUCCESS" -> sem.success
                        "FAILED" -> sem.danger
                        "CONFIRM_REQUIRED" -> sem.warning
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(label = log.status, dotColor = statusColor)
                            Text(fmt.format(Date(log.timestamp)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(log.command, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${log.intent} • ${log.detail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
