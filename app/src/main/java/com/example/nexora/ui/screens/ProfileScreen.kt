package com.example.nexora.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.nexora.core.NexoraLanguage
import com.example.nexora.core.VoicePersona
import com.example.nexora.core.isFirebaseReady
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@Composable
fun ProfileScreen(
    vm: NexoraViewModel,
    onOpenMenu: () -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val stats by vm.usageStats.collectAsStateWithLifecycle()
    val storageStatus by vm.storageStatus.collectAsStateWithLifecycle()
    val memories by vm.memories.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val firebaseReady = remember(context) { isFirebaseReady(context) }

    var showWipeConfirm by remember { mutableStateOf(false) }

    val avatarPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_bhabona_girl_ai) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("profile_open_menu_button")
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = MaterialTheme.colorScheme.onSurface)
                }
                Text(
                    text = "Profile & Workspace",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Profile Hero Card
        item {
            GlassCard(
                borderColor = sem.neonPurple.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .border(2.dp, Brush.linearGradient(listOf(sem.neonPurple, sem.cyan)), CircleShape)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_bhabona_girl_ai,
                            contentDescription = "Bhabona Profile Avatar",
                            placeholder = avatarPreview,
                            error = avatarPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().scale(1.06f)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.userName.ifBlank { "Bhabona Explorer" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bhabona AI V2.0 • com.bhaboba.ai",
                            style = MaterialTheme.typography.labelSmall,
                            color = sem.cyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        StatusPill(
                            label = if (firebaseReady) "GEMINI AI ACTIVE" else "AI SETUP NEEDED",
                            dotColor = if (firebaseReady) sem.success else sem.warning
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "\"Your Personal AI. Your Smart World.\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Usage Statistics Grid
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = sem.cyan, modifier = Modifier.size(18.dp))
                    Text("Usage Statistics (Local)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Prompts", stats.totalPrompts.toString(), sem.neonPurple, Modifier.weight(1f))
                    StatTile("AI Replies", stats.totalAiReplies.toString(), sem.cyan, Modifier.weight(1f))
                    StatTile("Voice", stats.totalVoicePrompts.toString(), sem.success, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Studios", stats.totalStudioRuns.toString(), sem.electricBlue, Modifier.weight(1f))
                    StatTile("Memories", memories.size.toString(), sem.warning, Modifier.weight(1f))
                    StatTile("Tasks/Notes", "${tasks.size}/${notes.size}", sem.cyan, Modifier.weight(1f))
                }
            }
        }

        // Quick Controls (Theme, Memory, Voice Persona, Language)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Navy Theme", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = settings.darkTheme, onCheckedChange = { vm.setDarkTheme(it) }, modifier = Modifier.testTag("profile_dark_switch"))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = sem.cyan, modifier = Modifier.size(18.dp))
                        Text("Use Long-Term Memory", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = settings.memoryEnabled, onCheckedChange = { vm.setMemoryEnabled(it) })
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NexoraLanguage.entries.forEach { lang ->
                        val active = settings.language == lang
                        OutlinedButton(
                            onClick = { vm.setLanguage(lang) },
                            border = BorderStroke(1.dp, if (active) sem.cyan else sem.glassBorder),
                            modifier = Modifier.weight(1f)
                        ) { Text(lang.code.uppercase()) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.setVoicePersona(VoicePersona.SWEET_FEMALE) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Female Voice", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { vm.setVoicePersona(VoicePersona.CALM_MALE) }, modifier = Modifier.weight(1f)) {
                        Text("Male Voice", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // Actions Row: Settings / Security / Export / Wipe
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Workspace & Data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onNavigate("settings") }, modifier = Modifier.weight(1f).testTag("profile_settings_button")) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Settings")
                    }
                    OutlinedButton(onClick = { onNavigate("security") }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Security")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.exportAllData() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { showWipeConfirm = true },
                        border = BorderStroke(1.dp, sem.danger.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = sem.danger),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Wipe Local")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Storage engine: $storageStatus", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Honest Plans Preview (no fake billing)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = sem.warning, modifier = Modifier.size(18.dp))
                    Text("Membership Tiers (Preview)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Free • Pro • Plus • Enterprise tiers are planned. Google Play Billing backend is not connected in this build, so all available tools are unlocked for preview.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Honest V2.0 Implementation Status Matrix (Section 25)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = sem.cyan, modifier = Modifier.size(18.dp))
                    Text("V2.0 Feature Status Matrix", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                StatusRow("Gemini AI Streaming & Multi-Chat", "Implemented", sem.success)
                StatusRow("Voice (BN/EN STT + Female/Male TTS)", "Implemented", sem.success)
                StatusRow("Agent Planner, Tasks, Notes & Memory", "Implemented", sem.success)
                StatusRow("Creative, Document, Dev & Cyber Studios", "Implemented", sem.success)
                StatusRow("Web Research (Real DNS/HTTP + AI)", "Implemented", sem.success)
                StatusRow("Image Attachments (Photo Picker)", "Implemented", sem.success)
                StatusRow("Dark & Light Glassmorphism Theme", "Implemented", sem.success)
                HorizontalDivider(color = sem.glassBorder, modifier = Modifier.padding(vertical = 6.dp))
                StatusRow("Cloud Firestore & Google Sign-In", "Needs Setup", sem.warning)
                StatusRow("Firebase Storage & FCM Push", "Needs Config", sem.warning)
                StatusRow("OpenAI / Groq / FastAPI Gateway", "External API", sem.cyan)
                StatusRow("AI Video Rendering & Play Billing", "Planned", MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Wipe Local Data?") },
            text = { Text("This clears local chats, memories, and logs from this device. Tasks and notes remain unless removed separately.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.wipeAllData()
                        showWipeConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = sem.danger)
                ) { Text("Wipe") }
            },
            dismissButton = { OutlinedButton(onClick = { showWipeConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun StatusRow(feature: String, state: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text(feature, style = MaterialTheme.typography.bodySmall)
        }
        Text(state, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = color)
    }
}
