package com.example.nexora.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Mic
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.nexora.core.NexoraLanguage
import com.example.nexora.core.UserSettings
import com.example.nexora.data.ChatMessageEntity
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.NexoraOrb
import com.example.nexora.ui.components.OrbMode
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Voice Assistant",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "বাংলা ও ইংরেজি ভয়েস কন্ট্রোল • On-Device STT & TTS",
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
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else sem.glassBorder),
                    modifier = Modifier
                        .weight(1f)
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
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        }

        // Giant Animated Voice Orb
        NexoraOrb(
            mode = when {
                settings.emergencyStopActive -> OrbMode.EMERGENCY
                voiceState.isListening -> OrbMode.LISTENING
                voiceState.isSpeaking -> OrbMode.SPEAKING
                else -> OrbMode.IDLE
            },
            size = 200.dp,
            rmsLevel = voiceState.rmsLevel,
            onClick = {
                if (voiceState.isListening) vm.voiceManager.stopListening()
                else if (micPermission) vm.voiceManager.startListening(settings.language)
                else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        )

        StatusPill(
            label = when {
                voiceState.isListening -> "LISTENING"
                voiceState.isSpeaking -> "SPEAKING"
                !voiceState.sttAvailable -> "STT UNAVAILABLE"
                !micPermission -> "MIC PERMISSION NEEDED"
                else -> "READY"
            },
            dotColor = when {
                voiceState.isListening -> sem.cyan
                voiceState.isSpeaking -> sem.success
                !micPermission -> sem.warning
                else -> MaterialTheme.colorScheme.primary
            }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = when {
                    voiceState.partialTranscript.isNotBlank() -> "\"${voiceState.partialTranscript}\""
                    voiceState.lastError != null -> voiceState.lastError
                    else -> "Try: \"হ্যালো নেক্সোরা\", \"Chrome খোলো\", \"Wi-Fi সেটিংস খোলো\", or \"Remind me to check GitHub\"."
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
                Spacer(modifier = Modifier.padding(4.dp))
                Text(if (voiceState.isListening) "Stop" else "Speak Now")
            }
            OutlinedButton(
                onClick = {
                    if (voiceState.isSpeaking) vm.voiceManager.stopSpeaking()
                    else vm.voiceManager.speak(
                        if (settings.language == NexoraLanguage.BENGALI)
                            "হ্যালো, আমি নেক্সোরা এআই। আমি আপনার সাহায্যের জন্য প্রস্তুত।"
                        else "Hello, I am NEXORA AI. Ready for your command.",
                        settings.language
                    )
                },
                modifier = Modifier
                    .height(52.dp)
                    .testTag("voice_test_tts_button")
            ) {
                Icon(
                    if (voiceState.isSpeaking) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.padding(4.dp))
                Text(if (voiceState.isSpeaking) "Mute" else "Test TTS")
            }
        }

        // Speech tuning card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Speech Tuning", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-speak AI replies", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = settings.autoSpeakReplies,
                    onCheckedChange = { vm.setAutoSpeak(it) },
                    modifier = Modifier.testTag("auto_speak_switch")
                )
            }
            Text("Speed: ${"%.2f".format(settings.speechRate)}x", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = settings.speechRate,
                onValueChange = { vm.setSpeechRate(it) },
                valueRange = 0.6f..1.8f
            )
            Text("Pitch: ${"%.2f".format(settings.speechPitch)}x", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = settings.speechPitch,
                onValueChange = { vm.setSpeechPitch(it) },
                valueRange = 0.6f..1.6f
            )
        }

        // Voice history
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Recent Voice Commands", style = MaterialTheme.typography.titleMedium)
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
    }
}
