package com.example.nexora.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalNexoraColors

private data class DrawerMenuItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

private data class DrawerSection(
    val heading: String,
    val items: List<DrawerMenuItem>
)

@Composable
fun BhabonaDrawerContent(
    currentRoute: String,
    userName: String,
    modelName: String,
    darkTheme: Boolean,
    isOnline: Boolean,
    onToggleTheme: () -> Unit,
    onSelectRoute: (String) -> Unit,
    onClose: () -> Unit
) {
    val sem = LocalNexoraColors.current

    val sections = listOf(
        DrawerSection(
            heading = "CORE WORKSPACE",
            items = listOf(
                DrawerMenuItem("home", "Home Dashboard", "Companion & quick actions", Icons.Rounded.Home, sem.neonPurple),
                DrawerMenuItem("chat", "AI Chat", "Multi-chat, streaming & photos", Icons.Rounded.ChatBubble, sem.cyan),
                DrawerMenuItem("agent", "Personal Agent", "Goal planner, tasks & logs", Icons.Rounded.AutoAwesome, sem.electricBlue),
                DrawerMenuItem("tools", "All Tools Hub", "Browse every V2.0 module", Icons.Rounded.GridView, sem.success)
            )
        ),
        DrawerSection(
            heading = "AI INTELLIGENCE STUDIOS",
            items = listOf(
                DrawerMenuItem("voice", "Voice Assistant", "BN/EN STT & female/male TTS", Icons.Rounded.Mic, sem.neonPurple),
                DrawerMenuItem("creative", "Creative Studio", "Scripts, prompts & captions", Icons.Rounded.Palette, sem.cyan),
                DrawerMenuItem("documents", "Document AI", "Analyze files & images", Icons.Rounded.Description, sem.electricBlue),
                DrawerMenuItem("developer", "Developer Studio", "Generate, debug & optimize code", Icons.Rounded.Code, sem.success),
                DrawerMenuItem("research", "AI Web Research", "Live DNS/HTTP + AI summary", Icons.Rounded.Public, sem.cyan),
                DrawerMenuItem("cyber", "Cybersecurity Lab", "Defensive OWASP & Linux study", Icons.Rounded.Shield, sem.warning)
            )
        ),
        DrawerSection(
            heading = "PRODUCTIVITY & MEMORY",
            items = listOf(
                DrawerMenuItem("productivity", "Notes & Tasks", "Daily notes & smart checklists", Icons.Rounded.EditNote, sem.neonPurple),
                DrawerMenuItem("tasks", "Task Planner", "Break goals into steps", Icons.AutoMirrored.Rounded.PlaylistAddCheck, sem.cyan),
                DrawerMenuItem("memory", "Personal AI Memory", "View, edit & control context", Icons.Rounded.Psychology, sem.electricBlue)
            )
        ),
        DrawerSection(
            heading = "DEVICE & SYSTEM CONTROL",
            items = listOf(
                DrawerMenuItem("control", "Control Center", "Torch, volume, brightness & apps", Icons.Rounded.Dashboard, sem.electricBlue),
                DrawerMenuItem("calling", "Calling Center", "Aliases & approved dialer", Icons.Rounded.Call, sem.success),
                DrawerMenuItem("browser", "Browser Agent", "Web viewer & page summary", Icons.Rounded.Language, sem.cyan),
                DrawerMenuItem("termux", "Termux Bridge", "Rootless command handoff", Icons.Rounded.Terminal, sem.warning),
                DrawerMenuItem("history", "Automation Logs", "Inspect all executed actions", Icons.Rounded.History, sem.neonPurple)
            )
        ),
        DrawerSection(
            heading = "ACCOUNT & SECURITY",
            items = listOf(
                DrawerMenuItem("profile", "Profile & Stats", "Usage metrics & status matrix", Icons.Rounded.Person, sem.cyan),
                DrawerMenuItem("security", "Security & Privacy", "Allowlist, Keystore & safety", Icons.Rounded.Security, sem.danger),
                DrawerMenuItem("settings", "Settings & AI Config", "Models, language & commands", Icons.Rounded.Settings, sem.electricBlue)
            )
        )
    )

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .width(308.dp)
            .fillMaxHeight()
    ) {
        val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_bhabona_girl_ai) else null
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .background(
                    Brush.verticalGradient(
                        colors = if (sem.isDark) {
                            listOf(Color(0xFF15122E), Color(0xFF0B0E1D), Color(0xFF080A16))
                        } else {
                            listOf(Color(0xFFECEFFF), Color(0xFFF7F8FF), Color(0xFFFFFFFF))
                        }
                    )
                )
        ) {
            // Drawer Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .border(2.dp, Brush.linearGradient(listOf(sem.neonPurple, sem.cyan)), CircleShape)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_bhabona_girl_ai,
                                contentDescription = "Bhabona AI",
                                placeholder = preview,
                                error = preview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scale(1.06f)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bhabona AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = userName.ifBlank { "V2.0 Personal Ecosystem" },
                                style = MaterialTheme.typography.labelSmall,
                                color = sem.cyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("drawer_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle theme",
                                tint = sem.cyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("drawer_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close menu",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (isOnline) "ONLINE" else "OFFLINE",
                        dotColor = if (isOnline) sem.success else sem.warning
                    )
                    StatusPill(
                        label = modelName.replace("Gemini ", ""),
                        dotColor = sem.neonPurple
                    )
                }
            }

            HorizontalDivider(color = sem.glassBorder.copy(alpha = 0.7f))

            // Organized Feature Sections
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sections.forEach { section ->
                    item(key = "header_${section.heading}") {
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(section.items, key = { it.route }) { item ->
                        val selected = currentRoute == item.route
                        Surface(
                            onClick = { onSelectRoute(item.route) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
                            } else {
                                Color.Transparent
                            },
                            border = if (selected) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("drawer_item_${item.route}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = item.accent.copy(alpha = if (selected) 0.25f else 0.14f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = item.accent,
                                        modifier = Modifier.padding(7.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }

            HorizontalDivider(color = sem.glassBorder.copy(alpha = 0.6f))
            Text(
                text = "Your Personal AI. Your Smart World.  •  V2.0",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
