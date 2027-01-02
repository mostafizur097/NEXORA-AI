package com.example.nexora.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.nexora.core.NexoraLanguage
import com.example.nexora.core.isFirebaseReady
import com.example.nexora.data.ChatMessageEntity
import com.example.nexora.data.NoteEntity
import com.example.nexora.data.TaskItemEntity
import com.example.nexora.ui.AiStreamState
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.CompanionClockPrivacyRow
import com.example.nexora.ui.components.CompanionHeroCard
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.OrbMode
import com.example.nexora.ui.components.QuickControlsGridCard
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

private enum class CornerTab(val label: String) {
    CONVERSATION("Conversation"),
    NOTES("Notes"),
    TASKS("Tasks")
}

@Composable
fun DashboardScreen(
    vm: NexoraViewModel,
    messages: List<ChatMessageEntity>,
    aiState: AiStreamState,
    onOpenMenu: () -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val voice by vm.voiceState.collectAsStateWithLifecycle()
    val allTasks by vm.tasks.collectAsStateWithLifecycle()
    val allNotes by vm.notes.collectAsStateWithLifecycle()
    val allMemories by vm.memories.collectAsStateWithLifecycle()
    val firebaseReady = remember(context) { isFirebaseReady(context) }

    var inputText by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(CornerTab.CONVERSATION) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.voiceManager.startListening(settings.language)
        else vm.showBanner("Microphone permission is required for voice commands.")
    }

    val triggerMic = {
        if (voice.isListening) {
            vm.voiceManager.stopListening()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) vm.voiceManager.startListening(settings.language)
            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val orbMode = when {
        settings.emergencyStopActive -> OrbMode.EMERGENCY
        voice.isListening -> OrbMode.LISTENING
        voice.isSpeaking -> OrbMode.SPEAKING
        aiState is AiStreamState.Thinking || aiState is AiStreamState.Streaming -> OrbMode.THINKING
        else -> OrbMode.IDLE
    }

    val savedEntriesCount = allMemories.size + allNotes.size + allTasks.size

    LaunchedEffect(messages.size, aiState) {
        if (activeTab == CornerTab.CONVERSATION && messages.isNotEmpty()) {
            val targetIdx = (messages.size + 3).coerceAtLeast(0)
            runCatching { listState.animateScrollToItem(targetIdx) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        // Companion Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = sem.glassFill,
                border = BorderStroke(1.dp, sem.glassBorder)
            ) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("open_menu_button")
                ) {
                    Icon(
                        Icons.Rounded.Menu,
                        contentDescription = "Open menu",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                val greeting = remember {
                    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                    when (hour) {
                        in 5..11 -> "GOOD MORNING"
                        in 12..16 -> "GOOD AFTERNOON"
                        in 17..21 -> "GOOD EVENING"
                        else -> "GOOD NIGHT"
                    }
                }
                val displayName = settings.userName.ifBlank { "Friend" }
                Text(
                    text = "$greeting, ${displayName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.0.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Your Personal AI. Your Smart World.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Quick Language Cycle Pill
            Surface(
                onClick = {
                    val next = when (settings.language) {
                        NexoraLanguage.AUTO -> NexoraLanguage.BENGALI
                        NexoraLanguage.BENGALI -> NexoraLanguage.ENGLISH
                        NexoraLanguage.ENGLISH -> NexoraLanguage.AUTO
                    }
                    vm.setLanguage(next)
                },
                shape = CircleShape,
                color = sem.glassFill,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, sem.glassBorder),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = when (settings.language) {
                        NexoraLanguage.AUTO -> "BN/EN"
                        NexoraLanguage.BENGALI -> "বাংলা"
                        NexoraLanguage.ENGLISH -> "EN"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = sem.cyan,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = sem.glassFill,
                border = BorderStroke(1.dp, sem.glassBorder)
            ) {
                IconButton(
                    onClick = { vm.clearChatHistory() },
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear chat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = sem.glassFill,
                border = BorderStroke(1.dp, sem.glassBorder)
            ) {
                IconButton(
                    onClick = { onNavigate("settings") },
                    modifier = Modifier.testTag("open_settings_button")
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Subtle live status bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                label = when {
                    settings.emergencyStopActive -> "Paused"
                    !firebaseReady -> "AI Setup"
                    telemetry.isOnline -> "Bhabona online"
                    else -> "Offline"
                },
                dotColor = when {
                    settings.emergencyStopActive -> sem.danger
                    !firebaseReady -> sem.warning
                    telemetry.isOnline -> sem.success
                    else -> sem.warning
                }
            )
            StatusPill(
                label = settings.modelChoice.displayName,
                dotColor = MaterialTheme.colorScheme.primary
            )
            StatusPill(
                label = "${telemetry.batteryPercent}%${if (telemetry.isCharging) " ⚡" else ""}",
                dotColor = if (telemetry.batteryPercent > 20) sem.cyan else sem.danger
            )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 820.dp
            if (isWide) {
                // Exact 2-column Desktop/Tablet Reference Layout
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.weight(0.46f),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        item {
                            CompanionHeroCard(
                                userName = settings.userName,
                                orbMode = orbMode,
                                partialTranscript = voice.partialTranscript,
                                autoSpeakEnabled = settings.autoSpeakReplies,
                                rmsLevel = voice.rmsLevel,
                                onMicClick = triggerMic,
                                onInterrupt = {
                                    vm.voiceManager.stopSpeaking()
                                    vm.voiceManager.stopListening()
                                },
                                onToggleAutoSpeak = {
                                    val next = !settings.autoSpeakReplies
                                    vm.setAutoSpeak(next)
                                    if (!next) vm.voiceManager.stopSpeaking()
                                },
                                onQuickPrompt = { vm.sendCommand(it) }
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(0.54f).fillMaxSize()) {
                        CompanionClockPrivacyRow(
                            savedEntriesCount = savedEntriesCount,
                            onPrivacyClick = { onNavigate("security") }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        QuickControlsGridCard(onNavigate = onNavigate)
                        Spacer(modifier = Modifier.height(10.dp))
                        CornerTabHeader(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            onViewMemory = { onNavigate("memory") }
                        )
                        CornerTabContent(
                            activeTab = activeTab,
                            messages = messages,
                            notes = allNotes,
                            tasks = allTasks,
                            aiState = aiState,
                            listState = listState,
                            onSpeak = { vm.voiceManager.speak(it, settings.language) },
                            onRetry = { vm.retryLastPrompt() },
                            onOpenSettings = { onNavigate("settings") },
                            onOpenProductivity = { onNavigate("productivity") },
                            onToggleTask = { vm.toggleTask(it) },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CompanionComposerBar(
                            inputText = inputText,
                            onInputChange = { inputText = it },
                            isListening = voice.isListening,
                            onMicClick = triggerMic,
                            onSend = {
                                val toSend = inputText.trim()
                                if (toSend.isNotEmpty()) {
                                    inputText = ""
                                    activeTab = CornerTab.CONVERSATION
                                    vm.sendCommand(toSend)
                                }
                            }
                        )
                    }
                }
            } else {
                // Sleek Phone Companion Layout
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            CompanionClockPrivacyRow(
                                savedEntriesCount = savedEntriesCount,
                                onPrivacyClick = { onNavigate("security") }
                            )
                        }
                        item {
                            CompanionHeroCard(
                                userName = settings.userName,
                                orbMode = orbMode,
                                partialTranscript = voice.partialTranscript,
                                autoSpeakEnabled = settings.autoSpeakReplies,
                                rmsLevel = voice.rmsLevel,
                                onMicClick = triggerMic,
                                onInterrupt = {
                                    vm.voiceManager.stopSpeaking()
                                    vm.voiceManager.stopListening()
                                },
                                onToggleAutoSpeak = {
                                    val next = !settings.autoSpeakReplies
                                    vm.setAutoSpeak(next)
                                    if (!next) vm.voiceManager.stopSpeaking()
                                },
                                onQuickPrompt = {
                                    activeTab = CornerTab.CONVERSATION
                                    vm.sendCommand(it)
                                }
                            )
                        }
                        item {
                            QuickControlsGridCard(onNavigate = onNavigate)
                        }
                        item {
                            CornerTabHeader(
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it },
                                onViewMemory = { onNavigate("memory") }
                            )
                        }
                        when (activeTab) {
                            CornerTab.CONVERSATION -> {
                                items(messages, key = { it.id }) { msg ->
                                    ChatBubble(
                                        message = msg,
                                        onSpeak = { vm.voiceManager.speak(msg.text, settings.language) }
                                    )
                                }
                                if (aiState is AiStreamState.Thinking) {
                                    item { ThinkingBubbleCard() }
                                } else if (aiState is AiStreamState.Streaming) {
                                    item {
                                        ChatBubble(
                                            message = ChatMessageEntity(
                                                role = "model",
                                                text = aiState.partialText,
                                                modelUsed = "streaming"
                                            ),
                                            onSpeak = {}
                                        )
                                    }
                                } else if (aiState is AiStreamState.Error) {
                                    item {
                                        AiErrorCard(
                                            message = aiState.message,
                                            onRetry = { vm.retryLastPrompt() },
                                            onOpenSettings = { onNavigate("settings") }
                                        )
                                    }
                                }
                            }
                            CornerTab.NOTES -> {
                                if (allNotes.isEmpty()) {
                                    item {
                                        CornerEmptyCard("No notes yet. Tap to add a note.", "Open Notes") {
                                            onNavigate("productivity")
                                        }
                                    }
                                } else {
                                    items(allNotes.take(6), key = { "note_${it.id}" }) { note ->
                                        QuickNoteRow(note) { onNavigate("productivity") }
                                    }
                                }
                            }
                            CornerTab.TASKS -> {
                                if (allTasks.isEmpty()) {
                                    item {
                                        CornerEmptyCard("No tasks yet. Plan your day.", "Open Tasks") {
                                            onNavigate("productivity")
                                        }
                                    }
                                } else {
                                    items(allTasks.take(8), key = { "task_${it.id}" }) { task ->
                                        QuickTaskRow(task) { vm.toggleTask(task) }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    CompanionComposerBar(
                        inputText = inputText,
                        onInputChange = { inputText = it },
                        isListening = voice.isListening,
                        onMicClick = triggerMic,
                        onSend = {
                            val toSend = inputText.trim()
                            if (toSend.isNotEmpty()) {
                                inputText = ""
                                activeTab = CornerTab.CONVERSATION
                                vm.sendCommand(toSend)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CornerTabHeader(
    activeTab: CornerTab,
    onSelectTab: (CornerTab) -> Unit,
    onViewMemory: () -> Unit
) {
    val sem = LocalNexoraColors.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CornerTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                        )
                    }
                }
            }
            Text(
                text = "Memory →",
                style = MaterialTheme.typography.labelMedium,
                color = sem.cyan,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onViewMemory)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                maxLines = 1,
                softWrap = false
            )
        }
        HorizontalDivider(color = sem.glassBorder, thickness = 1.dp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when (activeTab) {
                CornerTab.CONVERSATION -> "Our little corner — ask in বাংলা or English"
                CornerTab.NOTES -> "Your quick saved thoughts & drafts"
                CornerTab.TASKS -> "Tap a task to mark it done"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CornerTabContent(
    activeTab: CornerTab,
    messages: List<ChatMessageEntity>,
    notes: List<NoteEntity>,
    tasks: List<TaskItemEntity>,
    aiState: AiStreamState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onSpeak: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProductivity: () -> Unit,
    onToggleTask: (TaskItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (activeTab) {
            CornerTab.CONVERSATION -> {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(message = msg, onSpeak = { onSpeak(msg.text) })
                }
                if (aiState is AiStreamState.Thinking) {
                    item { ThinkingBubbleCard() }
                } else if (aiState is AiStreamState.Streaming) {
                    item {
                        ChatBubble(
                            message = ChatMessageEntity(
                                role = "model",
                                text = aiState.partialText,
                                modelUsed = "streaming"
                            ),
                            onSpeak = {}
                        )
                    }
                } else if (aiState is AiStreamState.Error) {
                    item { AiErrorCard(aiState.message, onRetry, onOpenSettings) }
                }
            }
            CornerTab.NOTES -> {
                if (notes.isEmpty()) {
                    item { CornerEmptyCard("No notes yet.", "Open Notes", onOpenProductivity) }
                } else {
                    items(notes.take(8), key = { "w_note_${it.id}" }) { note ->
                        QuickNoteRow(note, onOpenProductivity)
                    }
                }
            }
            CornerTab.TASKS -> {
                if (tasks.isEmpty()) {
                    item { CornerEmptyCard("No tasks yet.", "Open Tasks", onOpenProductivity) }
                } else {
                    items(tasks.take(10), key = { "w_task_${it.id}" }) { task ->
                        QuickTaskRow(task) { onToggleTask(task) }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickNoteRow(note: NoteEntity, onClick: () -> Unit) {
    GlassCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(note.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        if (note.content.isNotBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                note.content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickTaskRow(task: TaskItemEntity, onToggle: () -> Unit) {
    val sem = LocalNexoraColors.current
    GlassCard(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = "Toggle task",
                tint = if (task.isCompleted) sem.success else MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                if (task.dueLabel.isNotBlank()) {
                    Text(task.dueLabel, style = MaterialTheme.typography.labelSmall, color = sem.cyan)
                }
            }
        }
    }
}

@Composable
private fun CornerEmptyCard(message: String, actionLabel: String, onAction: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            TextButton(onClick = onAction) {
                Text(actionLabel, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ThinkingBubbleCard() {
    val sem = LocalNexoraColors.current
    GlassCard(modifier = Modifier.fillMaxWidth(0.76f)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Bhabona is thinking...",
                style = MaterialTheme.typography.bodyMedium,
                color = sem.cyan
            )
        }
    }
}

@Composable
private fun AiErrorCard(
    message: String,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val sem = LocalNexoraColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, sem.danger.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = "Error", tint = sem.danger)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, sem.danger.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("retry_command_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry", maxLines = 1, softWrap = false)
                }
                TextButton(
                    onClick = onOpenSettings,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("AI Config", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun CompanionComposerBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    isListening: Boolean,
    onMicClick: () -> Unit,
    onSend: () -> Unit
) {
    val sem = LocalNexoraColors.current
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (sem.isDark) 0.96f else 0.99f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, sem.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = "Say something to Bhabona...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_input")
                )
            }
            Surface(
                onClick = onMicClick,
                shape = CircleShape,
                color = if (isListening) sem.danger else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dashboard_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isListening) "Stop listening" else "Voice command",
                        tint = if (isListening) Color.White else MaterialTheme.colorScheme.primary
                    )
                }
            }
            val sendBrush = Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary,
                    sem.cyan
                )
            )
            Surface(
                onClick = onSend,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(sendBrush)
                    .testTag("send_command_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    onSpeak: () -> Unit
) {
    val isUser = message.role == "user"
    val sem = LocalNexoraColors.current
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isUser) 20.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 20.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "YOU",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp, bottom = 2.dp)
                )
                Box(
                    modifier = Modifier
                        .widthIn(max = 290.dp)
                        .clip(bubbleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1F3354),
                                    Color(0xFF282252)
                                )
                            )
                        )
                        .border(1.dp, sem.cyan.copy(alpha = 0.28f), bubbleShape)
                        .padding(horizontal = 15.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                }
            }
        } else {
            val bubbleAvatarPreview = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_bhabona_girl_ai)
            } else null
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 18.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f), CircleShape)
                ) {
                    AsyncImage(
                        model = R.drawable.img_bhabona_girl_ai,
                        contentDescription = "Bhabona",
                        placeholder = bubbleAvatarPreview,
                        error = bubbleAvatarPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(1.06f)
                    )
                }
                Column {
                    Text(
                        text = "Bhabona",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                    )
                    Surface(
                        shape = bubbleShape,
                        color = sem.glassFill.copy(alpha = if (sem.isDark) 0.92f else 1f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, sem.glassBorder),
                        modifier = Modifier.widthIn(max = 286.dp)
                    ) {
                        Column(modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 4.dp)) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = message.modelUsed.ifBlank { message.intentTag },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                if (message.modelUsed != "streaming") {
                                    IconButton(
                                        onClick = onSpeak,
                                        modifier = Modifier.testTag("speak_reply_button")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Speak reply",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
