package com.example.nexora.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.core.SystemUtils
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.NexoraSubScreenHeader
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@Composable
fun WebResearchScreen(
    vm: NexoraViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    var target by remember { mutableStateOf("github.com") }
    val snap by vm.researchSnapshot.collectAsStateWithLifecycle()
    val loading by vm.researchLoading.collectAsStateWithLifecycle()
    val report by vm.researchReport.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        NexoraSubScreenHeader(
            title = "Web Research & OSINT",
            subtitle = "Ethical public DNS, HTTP headers & AI report",
            onBack = onBack,
            trailing = {
                val currentSnap = snap
                if (currentSnap != null && currentSnap.error == null) {
                    IconButton(onClick = {
                        val export = buildString {
                            appendLine("Bhabona Ai Public Research Report")
                            appendLine("Domain: ${currentSnap.domain}")
                            appendLine("IPs: ${currentSnap.resolvedIps.joinToString(", ")}")
                            appendLine("HTTP: ${currentSnap.httpStatus}")
                            appendLine("Title: ${currentSnap.pageTitle}")
                            appendLine("Headers: ${currentSnap.securityScoreNote}")
                            appendLine()
                            appendLine(report)
                        }
                        SystemUtils.shareText(context, "Research: ${currentSnap.domain}", export)
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share report", tint = sem.cyan)
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("Public Domain or URL") },
                    placeholder = { Text("e.g., example.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("research_domain_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { vm.runWebResearch(target) },
                    enabled = !loading && target.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("research_scan_button")
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text(if (loading) "Inspecting..." else "Inspect & Generate AI Report")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Non-invasive public metadata only (DNS A/AAAA, HTTP headers, title, meta description).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val currentSnap = snap
            if (currentSnap != null) {
                val err = currentSnap.error
                if (err != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = sem.danger) {
                        Text("Inspection Failed", style = MaterialTheme.typography.titleSmall, color = sem.danger)
                        Text(err, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(currentSnap.domain, style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                label = "HTTP ${currentSnap.httpStatus}",
                                dotColor = if (currentSnap.httpStatus in 200..399) sem.success else sem.warning
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Resolved IPs: ${currentSnap.resolvedIps.ifEmpty { listOf("Unavailable") }.joinToString(", ")}", style = MaterialTheme.typography.labelMedium, color = sem.cyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Title: ${currentSnap.pageTitle}", style = MaterialTheme.typography.bodyMedium)
                        Text("Description: ${currentSnap.metaDescription}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(currentSnap.securityScoreNote, style = MaterialTheme.typography.bodySmall, color = sem.success)
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Observed HTTP Headers", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        if (currentSnap.headers.isEmpty()) {
                            Text("No standard metadata headers returned.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            currentSnap.headers.forEach { (k, v) ->
                                Text(
                                    text = "$k: $v",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (report.isNotBlank()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = sem.cyan)
                        Text("Gemini AI Research Report", style = MaterialTheme.typography.titleMedium, color = sem.cyan)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(report, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
