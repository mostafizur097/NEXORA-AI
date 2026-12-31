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
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.nexora.core.SystemUtils
import com.example.nexora.data.NoteEntity
import com.example.nexora.data.TaskItemEntity
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.NexoraSubScreenHeader
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@Composable
fun ProductivityScreen(
    vm: NexoraViewModel,
    tasks: List<TaskItemEntity>,
    notes: List<NoteEntity>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        NexoraSubScreenHeader(
            title = "Personal Assistant",
            subtitle = "Tasks, notes, email & SMS drafts",
            onBack = onBack
        )

        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Tasks (${tasks.count { !it.isCompleted }})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Notes (${notes.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Drafts") })
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                0 -> {
                    var title by remember { mutableStateOf("") }
                    var priority by remember { mutableStateOf("MEDIUM") }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = { Text("Add a task or reminder...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_title_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("HIGH", "MEDIUM", "LOW").forEach { p ->
                                OutlinedButton(
                                    onClick = { priority = p },
                                    border = BorderStroke(1.dp, if (priority == p) sem.cyan else sem.glassBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(p, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Button(
                                onClick = {
                                    if (title.isNotBlank()) {
                                        vm.addTask(title, priority = priority)
                                        title = ""
                                    }
                                },
                                modifier = Modifier.testTag("add_task_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add task")
                            }
                        }
                    }

                    tasks.forEach { task ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { vm.toggleTask(task) }) {
                                    Icon(
                                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Toggle task",
                                        tint = if (task.isCompleted) sem.success else sem.cyan
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                                    )
                                    if (task.description.isNotBlank()) {
                                        Text(
                                            text = task.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusPill(
                                    label = task.priority,
                                    dotColor = when (task.priority) {
                                        "HIGH" -> sem.danger
                                        "LOW" -> sem.success
                                        else -> sem.warning
                                    }
                                )
                                IconButton(onClick = { vm.deleteTask(task) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = sem.danger)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    var noteTitle by remember { mutableStateOf("") }
                    var noteBody by remember { mutableStateOf("") }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = noteTitle,
                            onValueChange = { noteTitle = it },
                            label = { Text("Note Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = noteBody,
                            onValueChange = { noteBody = it },
                            label = { Text("Content") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (noteBody.isNotBlank()) {
                                    vm.addNote(noteTitle.ifBlank { noteBody.take(32) }, noteBody)
                                    noteTitle = ""
                                    noteBody = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Save Note")
                        }
                    }

                    notes.forEach { note ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { vm.deleteNote(note) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = sem.danger)
                                }
                            }
                            Text(note.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                2 -> {
                    var recipient by remember { mutableStateOf("") }
                    var subject by remember { mutableStateOf("") }
                    var body by remember { mutableStateOf("") }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Safe Email & SMS Composer", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Drafts open your default Email/SMS app so you review before sending.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { recipient = it },
                            label = { Text("Email or Phone Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject (Email)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Message body") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val ok = SystemUtils.draftEmail(context, recipient, subject, body)
                                    if (!ok) vm.showBanner("No email client installed.")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null)
                                Spacer(modifier = Modifier.padding(3.dp))
                                Text("Email Draft")
                            }
                            OutlinedButton(
                                onClick = {
                                    val ok = SystemUtils.draftSms(context, recipient, body)
                                    if (!ok) vm.showBanner("No SMS app available.")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Sms, contentDescription = null)
                                Spacer(modifier = Modifier.padding(3.dp))
                                Text("SMS Draft")
                            }
                        }
                    }
                }
            }
        }
    }
}
