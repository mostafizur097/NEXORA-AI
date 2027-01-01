package com.example.nexora.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalNexoraColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CompanionClockPrivacyRow(
    savedEntriesCount: Int,
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexoraColors.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val date = remember(nowMs) { Date(nowMs) }
    val timeText = remember(date) { SimpleDateFormat("h:mm", Locale.getDefault()).format(date) }
    val amPmText = remember(date) { SimpleDateFormat("a", Locale.getDefault()).format(date) }
    val dayText = remember(date) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassCard(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = amPmText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = dayText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        GlassCard(
            modifier = Modifier
                .weight(1f)
                .testTag("private_space_card"),
            borderColor = sem.cyan.copy(alpha = 0.28f),
            onClick = onPrivacyClick
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.Shield,
                    contentDescription = "Private Space",
                    tint = sem.cyan,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Your private space",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Stays on this phone",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$savedEntriesCount saved entries",
                style = MaterialTheme.typography.labelSmall,
                color = sem.cyan,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun CompanionHeroCard(
    userName: String,
    orbMode: OrbMode,
    partialTranscript: String,
    autoSpeakEnabled: Boolean,
    rmsLevel: Float,
    onMicClick: () -> Unit,
    onInterrupt: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexoraColors.current
    val isActive = orbMode == OrbMode.LISTENING || orbMode == OrbMode.SPEAKING

    val pulse = rememberInfiniteTransition(label = "companion_pulse")
    val auraScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 1.12f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 750 else 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_scale"
    )
    val wavePhase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 650 else 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_phase"
    )

    val statusLabel = when (orbMode) {
        OrbMode.LISTENING -> "Listening"
        OrbMode.SPEAKING -> "Speaking"
        OrbMode.THINKING -> "Thinking"
        OrbMode.EMERGENCY -> "Paused"
        OrbMode.IDLE -> "Mic ready"
    }
    val statusColor = when (orbMode) {
        OrbMode.LISTENING -> sem.success
        OrbMode.SPEAKING -> MaterialTheme.colorScheme.primary
        OrbMode.THINKING -> sem.cyan
        OrbMode.EMERGENCY -> sem.danger
        OrbMode.IDLE -> sem.success
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_bhabona_girl_ai)
    } else null

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = when {
            orbMode == OrbMode.EMERGENCY -> sem.danger.copy(alpha = 0.65f)
            isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else -> sem.glassBorder
        }
    ) {
        // Eyebrow + Status Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "MADE FOR YOUR EVERYDAY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            StatusPill(label = statusLabel, dotColor = statusColor)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Centered Hero Girl AI Portrait with Dreamy Violet-Aqua Halo
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(176.dp)
            ) {
                // Soft ambient radial halo
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .scale(auraScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isActive) 0.52f else 0.30f),
                                    sem.cyan.copy(alpha = if (isActive) 0.25f else 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(142.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isActive) 3.dp else 2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    sem.cyan
                                )
                            ),
                            shape = CircleShape
                        )
                        .clickable(onClick = onMicClick)
                        .testTag("bhabona_avatar_button")
                ) {
                    AsyncImage(
                        model = R.drawable.img_bhabona_girl_ai,
                        contentDescription = "Bhabona sweet female AI companion",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(1.06f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Headline: "Hey, I'm Bhabona." with orchid violet accent
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)) {
                        append("Hey, I'm ")
                    }
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
                        append("Bhabona.")
                    }
                },
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = when {
                    orbMode == OrbMode.LISTENING && partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                    orbMode == OrbMode.LISTENING -> "শুনছি... তোমার কথা বলো।"
                    orbMode == OrbMode.SPEAKING -> "ভাবনা মিষ্টি কণ্ঠে বলছে..."
                    orbMode == OrbMode.THINKING -> "তোমার জন্য ভাবছি..."
                    userName.isNotBlank() -> "$userName — Your words. Your pace."
                    else -> "Your words. Your pace."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Waveform bars + Glowing Violet Circular Mic Button + Waveform bars
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                WaveformCluster(
                    active = isActive,
                    phase = wavePhase,
                    rmsLevel = rmsLevel,
                    color = MaterialTheme.colorScheme.primary
                )

                val micBrush = Brush.radialGradient(
                    colors = if (orbMode == OrbMode.LISTENING) {
                        listOf(sem.danger, Color(0xFFBE123C))
                    } else {
                        listOf(Color(0xFFC084FC), Color(0xFF7C3AED))
                    }
                )
                Surface(
                    onClick = onMicClick,
                    shape = CircleShape,
                    color = Color.Transparent,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(micBrush)
                        .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .testTag("hero_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (orbMode == OrbMode.LISTENING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (orbMode == OrbMode.LISTENING) "Stop listening" else "Talk to Bhabona",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                WaveformCluster(
                    active = isActive,
                    phase = 1f - wavePhase,
                    rmsLevel = rmsLevel,
                    color = sem.cyan
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Auto-Voice + Interrupt row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleAutoSpeak,
                    shape = CircleShape,
                    color = if (autoSpeakEnabled) sem.success.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (autoSpeakEnabled) sem.success.copy(alpha = 0.50f) else sem.glassBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_auto_voice_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (autoSpeakEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Auto voice toggle",
                            tint = if (autoSpeakEnabled) sem.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (autoSpeakEnabled) "মেয়ে কণ্ঠ ON" else "মেয়ে কণ্ঠ OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (autoSpeakEnabled) sem.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (isActive) {
                    OutlinedButton(
                        onClick = onInterrupt,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, sem.glassBorder),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            "Interrupt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3 Friendly Starter Pills (mirrors reference card footer)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStarterPill("Let's talk", Modifier.weight(1f)) {
                    onQuickPrompt("হ্যালো ভাবনা, কেমন আছো? চলো একটু গল্প করি।")
                }
                HeroStarterPill("Daily plan", Modifier.weight(1f)) {
                    onQuickPrompt("আজকের কাজগুলো সাজিয়ে দাও")
                }
                HeroStarterPill("Write note", Modifier.weight(1f)) {
                    onQuickPrompt("একটি সংক্ষিপ্ত নোট লিখতে সাহায্য করো")
                }
            }
        }
    }
}

@Composable
private fun WaveformCluster(
    active: Boolean,
    phase: Float,
    rmsLevel: Float,
    color: Color
) {
    val heights = listOf(0.35f, 0.72f, 1.0f, 0.62f, 0.4f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        heights.forEachIndexed { idx, base ->
            val dynamic = if (active) {
                val wave = ((phase + idx * 0.2f) % 1f)
                (base * 0.55f + wave * 0.45f + rmsLevel * 0.3f).coerceIn(0.22f, 1.0f)
            } else {
                base * 0.35f
            }
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((dynamic * 26).dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = if (active) 0.85f else 0.35f))
            )
        }
    }
}

@Composable
private fun HeroStarterPill(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val sem = LocalNexoraColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, sem.glassBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("quick_chip")
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun QuickControlsGridCard(
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexoraColors.current
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Quick controls",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(sem.cyan)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        val tiles = listOf(
            Triple("research", "Search", Icons.Rounded.Public),
            Triple("creative", "Create", Icons.Rounded.AutoAwesome),
            Triple("developer", "Code", Icons.Rounded.Terminal),
            Triple("voice", "Voice", Icons.Rounded.Mic),
            Triple("documents", "Docs", Icons.Rounded.EditNote),
            Triple("tools", "More", Icons.Rounded.TaskAlt)
        )
        tiles.chunked(3).forEachIndexed { rowIdx, row ->
            if (rowIdx > 0) Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (route, label, icon) ->
                    QuickControlTile(
                        label = label,
                        icon = icon,
                        onClick = { onNavigate(route) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickControlTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = LocalNexoraColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, sem.glassBorder),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = sem.cyan,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
