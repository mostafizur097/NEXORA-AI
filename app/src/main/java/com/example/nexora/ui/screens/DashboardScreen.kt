package com.example.nexora.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.core.isFirebaseReady
import com.example.nexora.data.ChatMessageEntity
import com.example.nexora.ui.AiStreamState
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.NexoraOrb
import com.example.nexora.ui.components.OrbMode
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@Composable
fun DashboardScreen(
    vm: NexoraViewModel,
    messages: List<ChatMessageEntity>,
    aiState: AiStreamState,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val voice by vm.voiceState.collectAsStateWithLifecycle()
    val allTasks by vm.tasks.collectAsStateWithLifecycle()
    val pendingTasks = allTasks.count { !it.isCompleted }
    val firebaseReady = remember(context) { isFirebaseReady(context) }

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.voiceManager.startListening(settings.language)
        } else {
            vm.showBanner("Microphone permission is required for voice commands.")
        }
    }

    LaunchedEffect(messages.size, aiState) {
        val total = messages.size + (if (aiState is AiStreamState.Streaming || aiState is AiStreamState.Thinking || aiState is AiStreamState.Error) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total)
        }
    }

    val orbMode = when {
        settings.emergencyStopActive -> OrbMode.EMERGENCY
        voice.isListening -> OrbMode.LISTENING
        voice.isSpeaking -> OrbMode.SPEAKING
        aiState is AiStreamState.Thinking || aiState is AiStreamState.Streaming -> OrbMode.THINKING
        else -> OrbMode.IDLE
    }

    val aiBadgeLabel = when {
        settings.emergencyStopActive -> "PAUSED"
        !firebaseReady -> "SETUP"
        telemetry.isOnline -> "AI READY"
        else -> "OFFLINE"
    }
    val aiBadgeColor = when {
        settings.emergencyStopActive -> sem.danger
        !firebaseReady -> sem.warning
        telemetry.isOnline -> sem.success
        else -> sem.warning
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        // Modern Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Bhabona Ai",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusPill(label = aiBadgeLabel, dotColor = aiBadgeColor)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (settings.emergencyStopActive) {
                        "Emergency stop is active"
                    } else {
                        "${settings.modelChoice.displayName} • Personal Agent"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (settings.emergencyStopActive) sem.danger else sem.cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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

        // Sleek Status Telemetry Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                label = if (telemetry.isOnline) telemetry.networkType else "Offline",
                dotColor = if (telemetry.isOnline) sem.success else sem.warning
            )
            StatusPill(
                label = "${telemetry.batteryPercent}%${if (telemetry.isCharging) " ⚡" else ""}",
                dotColor = if (telemetry.batteryPercent > 20) sem.cyan else sem.danger
            )
            StatusPill(
                label = "$pendingTasks Tasks",
                dotColor = MaterialTheme.colorScheme.primary
            )
            StatusPill(
                label = settings.language.code.uppercase(),
                dotColor = sem.cyan
            )
        }

        // Chat Stream + Redesigned Hero Orb Card
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = when {
                        settings.emergencyStopActive -> sem.danger.copy(alpha = 0.7f)
                        voice.isListening -> sem.cyan.copy(alpha = 0.7f)
                        else -> sem.glassBorder
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NexoraOrb(
                            mode = orbMode,
                            size = 84.dp,
                            rmsLevel = voice.rmsLevel,
                            onClick = {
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
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when (orbMode) {
                                    OrbMode.LISTENING -> "শুনছি... / Listening..."
                                    OrbMode.THINKING -> "ভাবছি... / Processing..."
                                    OrbMode.SPEAKING -> "বলছি... / Speaking..."
                                    OrbMode.EMERGENCY -> "Paused by Emergency Stop"
                                    OrbMode.IDLE -> if (settings.userName.isNotBlank()) {
                                        "হ্যালো, ${settings.userName}"
                                    } else {
                                        "Ready for your command"
                                    }
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (voice.isListening && voice.partialTranscript.isNotBlank()) {
                                    voice.partialTranscript
                                } else {
                                    "বাংলা বা ইংরেজিতে বলুন, অথবা নিচে লিখুন।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Full-width scrollable Quick Tools strip (prevents Termux vertical wrapping)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickMiniChip("Tasks", Icons.Rounded.TaskAlt) { onNavigate("productivity") }
                        QuickMiniChip("Browser", Icons.Rounded.Public) { onNavigate("browser") }
                        QuickMiniChip("Termux", Icons.Rounded.Terminal) { onNavigate("termux") }
                        QuickMiniChip("Calling", Icons.Rounded.Call) { onNavigate("calling") }
                        QuickMiniChip("Research", Icons.Rounded.TravelExplore) { onNavigate("research") }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    onSpeak = { vm.voiceManager.speak(msg.text, settings.language) }
                )
            }

            if (aiState is AiStreamState.Thinking) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(0.78f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = sem.cyan
                            )
                            Text(
                                "Bhabona Ai is thinking...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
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
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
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
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = sem.danger
                                )
                                Text(
                                    text = aiState.message,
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
                                    onClick = { vm.retryLastPrompt() },
                                    border = BorderStroke(1.dp, sem.danger.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("retry_command_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry", maxLines = 1, softWrap = false)
                                }
                                TextButton(
                                    onClick = { onNavigate("settings") },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("AI Config", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bilingual Quick Command Chips
        val quickPrompts = listOf(
            "আজকের কাজগুলো সাজিয়ে দাও",
            "Chrome খোলো",
            "Wi-Fi সেটিংস খোলো",
            "ফ্ল্যাশলাইট চালু করো",
            "Summarize daily plan",
            "GitHub খোলো"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { chip ->
                Surface(
                    onClick = { vm.sendCommand(chip) },
                    shape = CircleShape,
                    color = sem.glassFill,
                    border = BorderStroke(1.dp, sem.glassBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_chip")
                ) {
                    Text(
                        text = chip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Unified Floating Capsule Composer Bar
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = if (sem.isDark) 0.94f else 0.98f),
            border = BorderStroke(1.dp, sem.glassBorder),
            tonalElevation = 2.dp,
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
                            text = "Ask in বাংলা or English...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(sem.cyan),
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("command_input")
                    )
                }

                Surface(
                    onClick = {
                        if (voice.isListening) {
                            vm.voiceManager.stopListening()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) vm.voiceManager.startListening(settings.language)
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    shape = CircleShape,
                    color = if (voice.isListening) sem.danger else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dashboard_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (voice.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (voice.isListening) "Stop listening" else "Voice command",
                            tint = if (voice.isListening) Color.White else sem.cyan
                        )
                    }
                }

                val sendBrush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary
                    )
                )
                Surface(
                    onClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty()) {
                            inputText = ""
                            vm.sendCommand(toSend)
                        }
                    },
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
                            contentDescription = "Send command",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickMiniChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val sem = LocalNexoraColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (sem.isDark) 0.52f else 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = sem.cyan
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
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
            Box(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .clip(bubbleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                Color(0xFF3949AB)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }
        } else {
            Surface(
                shape = bubbleShape,
                color = sem.glassFill.copy(alpha = if (sem.isDark) 0.9f else 1f),
                border = BorderStroke(1.dp, sem.glassBorder),
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Column(modifier = Modifier.padding(start = 15.dp, end = 8.dp, top = 12.dp, bottom = 6.dp)) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(end = 7.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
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
                                tint = sem.cyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = message.modelUsed.ifBlank { message.intentTag },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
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
                                    tint = sem.cyan,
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
