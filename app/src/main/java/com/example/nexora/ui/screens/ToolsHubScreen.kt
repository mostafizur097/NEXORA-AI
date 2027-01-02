package com.example.nexora.ui.screens

import com.example.nexora.ui.components.BhabonaIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

private data class ToolEntry(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val badge: String = "LIVE"
)

@Composable
fun ToolsHubScreen(
    onOpenMenu: () -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val sem = LocalNexoraColors.current

    val aiStudios = listOf(
        ToolEntry("voice", "Voice Assistant", "Sweet female & male personas, BN/EN STT + TTS", BhabonaIcons.Mic, sem.neonPurple),
        ToolEntry("creative", "Creative Studio", "Scripts, storyboards, captions & image prompts", BhabonaIcons.Palette, sem.cyan),
        ToolEntry("documents", "Document AI", "Analyze TXT/CSV/JSON files & images via Gemini", BhabonaIcons.Description, sem.electricBlue),
        ToolEntry("developer", "Developer Studio", "Code generation, debug, explain & optimize", BhabonaIcons.Code, sem.success),
        ToolEntry("research", "AI Web Research", "Real DNS/HTTP check + Gemini summary", BhabonaIcons.Public, sem.cyan),
        ToolEntry("cyber", "Cybersecurity Lab", "Defensive OWASP, Linux, Nmap & log analysis", BhabonaIcons.Shield, sem.warning)
    )

    val workspaceTools = listOf(
        ToolEntry("productivity", "Notes & Tasks", "Personal notes, checklists & daily planner", BhabonaIcons.EditNote, sem.neonPurple),
        ToolEntry("memory", "AI Memory", "Search, edit, delete & control context", BhabonaIcons.Psychology, sem.cyan),
        ToolEntry("control", "Control Center", "Torch, volume, brightness, ringer & apps", BhabonaIcons.Dashboard, sem.electricBlue),
        ToolEntry("calling", "Calling Center", "Contact aliases & approved dialer handoff", Icons.Rounded.Call, sem.success),
        ToolEntry("browser", "Browser Agent", "In-app web browsing & page AI summary", BhabonaIcons.Language, sem.cyan),
        ToolEntry("termux", "Termux Bridge", "Rootless command handoff with safety gate", BhabonaIcons.Terminal, sem.warning),
        ToolEntry("security", "Security & Privacy", "Allowlist, Keystore status & data controls", BhabonaIcons.Security, sem.danger),
        ToolEntry("history", "Automation Logs", "Inspect all AI & device execution records", BhabonaIcons.History, sem.electricBlue)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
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
                    modifier = Modifier.testTag("tools_open_menu_button")
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = MaterialTheme.colorScheme.onSurface)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "AI Tools & Studios",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Explore every Bhabona AI V2.0 capability",
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.cyan
                    )
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(BhabonaIcons.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Intelligence Studios", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }

        items(aiStudios.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { tool ->
                    ToolCard(tool = tool, onClick = { onNavigate(tool.route) }, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Device & Productivity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }

        items(workspaceTools.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { tool ->
                    ToolCard(tool = tool, onClick = { onNavigate(tool.route) }, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ToolCard(
    tool: ToolEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        onClick = onClick,
        borderColor = tool.accent.copy(alpha = 0.30f),
        modifier = modifier.testTag("tool_card_${tool.route}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tool.accent.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.title,
                    tint = tool.accent,
                    modifier = Modifier.padding(8.dp)
                )
            }
            StatusPill(label = tool.badge, dotColor = tool.accent)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            tool.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            tool.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
