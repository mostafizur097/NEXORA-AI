package com.example.nexora.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.nexora.core.NexoraLanguage
import com.example.nexora.core.UserSettings
import com.example.nexora.core.VoicePersona
import com.example.nexora.data.ChatMessageEntity
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.StatusPill
import com.example.nexora.voice.VoiceUiState
import com.example.ui.theme.LocalNexoraColors

@Composable
fun VoiceAssistantScreen(
    vm: NexoraViewModel,
    voiceState: VoiceUiState,
    settings: UserSettings,
    messages: List<ChatMessageEntity>
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val micPermission = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.voiceManager.startListening(settings.language)
        else vm.showBanner("Microphone permission denied.")
    }

    val lastVoiceHistory = messages.filter { it.intentTag == "VOICE" }.takeLast(5).reversed()

    val infiniteTransition = rememberInfiniteTransition(label = "avatar_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (voiceState.isSpeaking || voiceState.isListening) 1.08f else 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (voiceState.isSpeaking || voiceState.isListening) 700 else 2000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val ringColor = when {
        settings.emergencyStopActive -> sem.danger
        voiceState.isListening -> sem.cyan
        voiceState.isSpeaking -> sem.success
        else -> MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "ভাবনা ভয়েস সহায়িকা",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "মিষ্টি নারী কণ্ঠে বাংলা ও ইংরেজি কথোপকথন",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )

        // Language selector pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NexoraLanguage.entries.forEach { lang ->
                val selected = settings.language == lang
                Surface(
                    onClick = { vm.setLanguage(lang) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else sem.glassFill,
                    contentColor = if (selected) sem.cyan else MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else sem.glassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("voice_lang_${lang.code}")
                ) {
                    Text(
                        text = when (lang) {
                            NexoraLanguage.AUTO -> "Auto"
                            NexoraLanguage.BENGALI -> "বাংলা"
                            NexoraLanguage.ENGLISH -> "English"
                        },
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) sem.cyan else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        }

        // Sweet Female Companion Portrait (Bhabona)
        val previewPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_bhabona_girl_ai)
        } else {
            null
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(216.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(208.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ringColor.copy(alpha = if (voiceState.isSpeaking || voiceState.isListening) 0.45f else 0.24f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(182.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (voiceState.isSpeaking || voiceState.isListening) 4.dp else 2.5.dp,
                        color = ringColor,
                        shape = CircleShape
                    )
                    .clickable {
                        if (voiceState.isListening) vm.voiceManager.stopListening()
                        else if (micPermission) vm.voiceManager.startListening(settings.language)
                        else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                    .testTag("voice_bhabona_avatar")
            ) {
                AsyncImage(
                    model = R.drawable.img_bhabona_girl_ai,
                    contentDescription = "Bhabona sweet female voice assistant",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(1.06f)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "ভাবনা (Bhabona)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    label = when {
                        voiceState.isListening -> "শুনছি..."
                        voiceState.isSpeaking -> "কথা বলছি..."
                        !voiceState.sttAvailable -> "STT UNAVAILABLE"
                        !micPermission -> "MIC NEEDED"
                        else -> settings.voicePersona.bnLabel
                    },
                    dotColor = when {
                        voiceState.isListening -> sem.cyan
                        voiceState.isSpeaking -> sem.success
                        !micPermission -> sem.warning
                        else -> sem.cyan
                    }
                )
            }
            Text(
                text = voiceState.activeVoiceLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = when {
                    voiceState.partialTranscript.isNotBlank() -> "\"${voiceState.partialTranscript}\""
                    voiceState.lastError != null -> voiceState.lastError
                    else -> "বলুন: \"হ্যালো ভাবনা\", \"Chrome খোলো\", \"Wi-Fi সেটিংস খোলো\", অথবা \"আজকের পরিকল্পনা সাজাও\"।"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = if (voiceState.lastError != null) sem.warning else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    if (voiceState.isListening) vm.voiceManager.stopListening()
                    else if (micPermission) vm.voiceManager.startListening(settings.language)
                    else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("voice_toggle_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (voiceState.isListening) sem.danger else MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (voiceState.isListening) "Stop" else "Speak Now", maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = {
                    if (voiceState.isSpeaking) vm.voiceManager.stopSpeaking()
                    else vm.voiceManager.speak(
                        if (settings.language == NexoraLanguage.ENGLISH) {
                            "Hello! I am Bhabona. It is so nice to talk with you. How can I help you today?"
                        } else {
                            "হ্যালো! আমি ভাবনা। আপনার সাথে কথা বলতে আমার খুব ভালো লাগছে। আজ আমি কীভাবে সাহায্য করতে পারি?"
                        },
                        settings.language
                    )
                },
                border = BorderStroke(1.dp, sem.cyan.copy(alpha = 0.7f)),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("voice_test_tts_button")
            ) {
                Icon(
                    if (voiceState.isSpeaking) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = sem.cyan
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (voiceState.isSpeaking) "Mute" else "কণ্ঠ শুনুন",
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Voice Style / Persona Selector (Sweet Girl default)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = sem.cyan)
                Text(
                    "কণ্ঠের ধরন (Voice Persona)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoicePersona.entries.forEach { persona ->
                    val active = settings.voicePersona == persona
                    Surface(
                        onClick = { vm.setVoicePersona(persona) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        contentColor = if (active) sem.cyan else MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, if (active) sem.cyan else sem.glassBorder),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = persona.bnLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) sem.cyan else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = persona.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (voiceState.availableVoices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = sem.cyan, modifier = Modifier.size(18.dp))
                    Text(
                        "ফোনের নারী/অন্যান্য কণ্ঠ বাছাই করুন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    voiceState.availableVoices.forEach { option ->
                        val active = settings.preferredVoiceName == option.name
                        Surface(
                            onClick = {
                                vm.setPreferredVoiceName(option.name)
                                vm.voiceManager.updateSpeechParams(settings.speechRate, settings.speechPitch, option.name)
                                vm.voiceManager.speak(
                                    if (option.localeTag.startsWith("bn")) "হ্যালো, আমি ভাবনা।" else "Hello, I am Bhabona.",
                                    if (option.localeTag.startsWith("bn")) NexoraLanguage.BENGALI else NexoraLanguage.ENGLISH
                                )
                            },
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            contentColor = if (active) sem.cyan else MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, if (active) sem.cyan else sem.glassBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) sem.cyan else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Speech tuning card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Speech Tuning", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-speak AI replies", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Switch(
                    checked = settings.autoSpeakReplies,
                    onCheckedChange = { vm.setAutoSpeak(it) },
                    modifier = Modifier.testTag("auto_speak_switch")
                )
            }
            Text(
                "Speed: ${"%.2f".format(settings.speechRate)}x",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = settings.speechRate,
                onValueChange = { vm.setSpeechRate(it) },
                valueRange = 0.6f..1.8f
            )
            Text(
                "Sweetness / Pitch: ${"%.2f".format(settings.speechPitch)}x",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = settings.speechPitch,
                onValueChange = { vm.setSpeechPitch(it) },
                valueRange = 0.6f..1.6f
            )
        }

        // Voice history
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Recent Voice Commands", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(8.dp))
            if (lastVoiceHistory.isEmpty()) {
                Text(
                    "No voice commands recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                lastVoiceHistory.forEach { item ->
                    Text(
                        text = "• ${item.text}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
