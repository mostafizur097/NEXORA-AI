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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.data.AutomationLogEntity
import com.example.nexora.data.TaskItemEntity
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

/**
 * BHABONA AI V2.0 — Personal AI Agent Hub
 * Combines Multi-Step AI Goal Planner, Smart Task Checklist, Approval Controls, and Execution Logs.
 */
@Composable
fun AgentScreen(
    vm: NexoraViewModel,
    tasks: List<TaskItemEntity>,
    logs: List<AutomationLogEntity>,
    onOpenMenu: () -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val sem = LocalNexoraColors.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val taskPlan by vm.taskPlan.collectAsStateWithLifecycle()
    val planning by vm.planningLoading.collectAsStateWithLifecycle()

    var goalInput by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(0) } // 0 = Planner, 1 = Tasks, 2 = Logs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("agent_open_menu_button")
            ) {
                Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = MaterialTheme.colorScheme.onSurface)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Personal AI Agent",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Goal planning • Safe approvals • Execution logs",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.cyan
                )
            }
            StatusPill(
                label = if (settings.emergencyStopActive) "PAUSED" else "READY",
                dotColor = if (settings.emergencyStopActive) sem.danger else sem.success
            )
        }

        // Emergency Stop & Security Shortcut Banner
        GlassCard(
            borderColor = if (settings.emergencyStopActive) sem.danger else sem.glassBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.StopCircle,
                        contentDescription = null,
                        tint = if (settings.emergencyStopActive) sem.danger else sem.warning
                    )
                    Column {
                        Text(
                            if (settings.emergencyStopActive) "Agent Paused (Emergency Stop)" else "Safety Approval Guard Active",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "Calls, sensitive commands & deletes always ask permission.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = { vm.triggerEmergencyStop() },
                    border = BorderStroke(1.dp, if (settings.emergencyStopActive) sem.success else sem.danger),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (settings.emergencyStopActive) sem.success else sem.danger
                    ),
                    modifier = Modifier.testTag("agent_emergency_toggle")
                ) {
                    Text(if (settings.emergencyStopActive) "Resume" else "Stop")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Planner" to Icons.Rounded.AutoAwesome, "Tasks (${tasks.count { !it.isCompleted }})" to Icons.Rounded.TaskAlt, "Logs (${logs.size})" to Icons.Rounded.History)
                .forEachIndexed { idx, (label, icon) ->
                    val selected = activeTab == idx
                    Surface(
                        onClick = { activeTab = idx },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else sem.glassFill,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else sem.glassBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) sem.cyan else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                        }
                    }
                }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                0 -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Autonomous Goal Planner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Describe any goal — Bhabona breaks it into safe, step-by-step actions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = goalInput,
                                onValueChange = { goalInput = it },
                                label = { Text("Goal (বাংলা or English)") },
                                placeholder = { Text("e.g., Plan a 3-day app launch checklist") },
                                modifier = Modifier.fillMaxWidth().testTag("agent_goal_input"),
                                minLines = 2
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { vm.generateTaskPlan(goalInput) },
                                    enabled = !planning && goalInput.isNotBlank(),
                                    modifier = Modifier.weight(1f).testTag("agent_generate_plan_button")
                                ) {
                                    if (planning) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    } else {
                                        Text("Generate Plan")
                                    }
                                }
                                OutlinedButton(onClick = { onNavigate("security") }) {
                                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Allowlist")
                                }
                            }
                        }
                    }

                    taskPlan?.let { plan ->
                        item {
                            GlassCard(borderColor = sem.cyan.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                                Text(plan.summary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                plan.steps.forEach { step ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text("${step.stepNumber}.", style = MaterialTheme.typography.titleSmall, color = sem.cyan)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(step.action, style = MaterialTheme.typography.titleSmall)
                                            Text(step.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (step.requiresApproval) {
                                                Text("Requires user approval", style = MaterialTheme.typography.labelSmall, color = sem.warning)
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { vm.applyPlanToTasks() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Steps to Tasks")
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Your Smart Tasks", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { onNavigate("productivity") }) { Text("Manage All") }
                        }
                    }
                    if (tasks.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No tasks yet. Generate a plan or add a task in Notes & Tasks.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(tasks, key = { it.id }) { task ->
                            GlassCard(onClick = { vm.toggleTask(task) }, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Toggle task",
                                        tint = if (task.isCompleted) sem.success else sem.neonPurple
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            task.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (task.description.isNotBlank()) {
                                            Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    StatusPill(label = task.priority, dotColor = if (task.priority == "HIGH") sem.danger else sem.cyan)
                                }
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Execution History", style = MaterialTheme.typography.titleMedium)
                            if (logs.isNotEmpty()) {
                                OutlinedButton(onClick = { vm.clearLogs() }) { Text("Clear") }
                            }
                        }
                    }
                    if (logs.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No automation events logged yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(logs.take(50), key = { it.id }) { log ->
                            val dot = when (log.status) {
                                "SUCCESS" -> sem.success
                                "CANCELLED" -> sem.warning
                                "CONFIRM_REQUIRED" -> sem.cyan
                                else -> sem.danger
                            }
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(log.intent, style = MaterialTheme.typography.labelMedium, color = sem.cyan)
                                    StatusPill(label = log.status, dotColor = dot)
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(log.command, style = MaterialTheme.typography.titleSmall)
                                Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}
