package com.example.nexora.ui.screens

import android.content.ClipData
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.nexora.core.SystemUtils
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.MarkdownCodeText
import com.example.nexora.ui.components.NexoraSubScreenHeader
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors
import kotlinx.coroutines.Job

@Composable
fun CreativeStudioScreen(
    vm: NexoraViewModel,
    onBack: () -> Unit
) {
    val sem = LocalNexoraColors.current
    val modes = listOf("Image Prompt", "Short Script", "Social Caption", "Logo Concept", "Storyboard")
    var selectedMode by remember { mutableStateOf(modes.first()) }
    var idea by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    StudioScaffold(
        title = "AI Creative Studio",
        subtitle = "Prompts, scripts, captions & storyboards via Gemini",
        onBack = onBack,
        output = output,
        running = running,
        onStop = {
            activeJob?.cancel()
            running = false
        },
        vm = vm
    ) {
        GlassCard(
            borderColor = sem.warning.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = sem.warning)
                Text(
                    "Note: Prompt engineering, scripts, storyboards & captions are live now. Direct AI video rendering and cloud image export require an external media API provider.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        StudioModeChips(modes, selectedMode) { selectedMode = it }

        OutlinedTextField(
            value = idea,
            onValueChange = { idea = it },
            label = { Text("Describe your creative idea") },
            placeholder = { Text("e.g., Futuristic Dhaka night skyline in neon blue & purple") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("creative_idea_input")
        )

        Button(
            onClick = {
                val prompt = "Mode: $selectedMode\nIdea: $idea\nProvide polished, ready-to-use creative output with lighting/mood/style details where relevant."
                output = ""
                running = true
                activeJob = vm.runSpecializedStudio(
                    systemRole = "You are Bhabona AI Creative Studio, a senior art director, scriptwriter, and prompt engineer.",
                    prompt = prompt,
                    onChunk = { output = it },
                    onComplete = { _, _ -> running = false },
                    onError = { err ->
                        running = false
                        output = "Error: $err"
                    }
                )
            },
            enabled = !running && idea.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("creative_generate_button")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Generate $selectedMode")
        }
    }
}

@Composable
fun DocumentStudioScreen(
    vm: NexoraViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val modes = listOf("Summarize", "Key Points", "Explain Simply", "Translate BN/EN", "Extract Tasks")
    var selectedMode by remember { mutableStateOf(modes.first()) }
    var docName by remember { mutableStateOf("") }
    var docText by remember { mutableStateOf("") }
    var docBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var question by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                docName = queryDisplayName(context, uri) ?: "document"
                val mime = context.contentResolver.getType(uri).orEmpty()
                if (mime.startsWith("image/")) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        docBitmap = BitmapFactory.decodeStream(stream)?.let { shrink(it, 1024) }
                        docText = ""
                    }
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val text = stream.bufferedReader(Charsets.UTF_8).readText().take(12_000)
                        docText = text
                        docBitmap = null
                    }
                }
                vm.showBanner("Loaded: $docName")
            }.onFailure {
                vm.showBanner("Could not read file. Choose TXT, CSV, JSON, MD, or an image.")
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                docName = "Selected photo"
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    docBitmap = BitmapFactory.decodeStream(stream)?.let { shrink(it, 1024) }
                    docText = ""
                }
            }
        }
    }

    StudioScaffold(
        title = "Document Intelligence",
        subtitle = "Zero-permission file & image analysis via Gemini",
        onBack = onBack,
        output = output,
        running = running,
        onStop = {
            activeJob?.cancel()
            running = false
        },
        vm = vm
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { openDocLauncher.launch(arrayOf("text/*", "application/json", "image/*")) },
                    modifier = Modifier.weight(1f).testTag("doc_pick_file_button")
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Text File", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Photo", maxLines = 1, softWrap = false)
                }
            }
            if (docName.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                StatusPill(label = "Loaded: $docName", dotColor = sem.success)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Uses Android Photo Picker & Document Picker (no broad storage permission needed). Text/CSV/JSON/MD and photos are processed immediately.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        StudioModeChips(modes, selectedMode) { selectedMode = it }

        OutlinedTextField(
            value = docText,
            onValueChange = { docText = it },
            label = { Text("Paste text or load a file above") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = question,
            onValueChange = { question = it },
            label = { Text("Specific question (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val prompt = buildString {
                    append("Task: $selectedMode\n")
                    if (docName.isNotBlank()) append("File: $docName\n")
                    if (question.isNotBlank()) append("Question: $question\n")
                    if (docText.isNotBlank()) append("\nContent:\n${docText.take(12_000)}")
                    else append("\nAnalyze the attached image thoroughly.")
                }
                output = ""
                running = true
                activeJob = vm.runSpecializedStudio(
                    systemRole = "You are Bhabona AI Document Intelligence analyst. Produce clear, accurate summaries, extracted facts, and answers.",
                    prompt = prompt,
                    bitmap = docBitmap,
                    onChunk = { output = it },
                    onComplete = { _, _ -> running = false },
                    onError = { err ->
                        running = false
                        output = "Error: $err"
                    }
                )
            },
            enabled = !running && (docText.isNotBlank() || docBitmap != null),
            modifier = Modifier.fillMaxWidth().testTag("doc_analyze_button")
        ) {
            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Analyze with Gemini")
        }
    }
}

@Composable
fun DeveloperStudioScreen(
    vm: NexoraViewModel,
    onBack: () -> Unit
) {
    val modes = listOf("Generate", "Explain", "Debug", "Optimize", "Unit Test")
    val languages = listOf("Kotlin", "Python", "JavaScript", "SQL", "Bash", "HTML/CSS")
    var selectedMode by remember { mutableStateOf(modes.first()) }
    var selectedLang by remember { mutableStateOf(languages.first()) }
    var codeInput by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    StudioScaffold(
        title = "AI Developer Studio",
        subtitle = "Generate, debug, explain & optimize code",
        onBack = onBack,
        output = output,
        running = running,
        onStop = {
            activeJob?.cancel()
            running = false
        },
        vm = vm
    ) {
        StudioModeChips(modes, selectedMode) { selectedMode = it }
        StudioModeChips(languages, selectedLang) { selectedLang = it }

        OutlinedTextField(
            value = codeInput,
            onValueChange = { codeInput = it },
            label = { Text("Task or code snippet") },
            placeholder = { Text("e.g., Write a safe Retrofit repository with error handling") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("dev_code_input")
        )

        Button(
            onClick = {
                output = ""
                running = true
                val prompt = "Action: $selectedMode\nLanguage: $selectedLang\nInput:\n$codeInput"
                activeJob = vm.runSpecializedStudio(
                    systemRole = "You are a senior software engineer in Bhabona AI Developer Studio. Provide clean, secure, production-ready code inside fenced Markdown code blocks with brief explanations.",
                    prompt = prompt,
                    onChunk = { output = it },
                    onComplete = { _, _ -> running = false },
                    onError = { err ->
                        running = false
                        output = "Error: $err"
                    }
                )
            },
            enabled = !running && codeInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("dev_run_button")
        ) {
            Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("$selectedMode ($selectedLang)")
        }
    }
}

@Composable
fun CyberLabScreen(
    vm: NexoraViewModel,
    onBack: () -> Unit
) {
    val sem = LocalNexoraColors.current
    val topics = listOf("OWASP Top 10", "Linux Basics", "Networking", "Python Security", "Nmap (Auth Lab)", "Log Analysis")
    var selectedTopic by remember { mutableStateOf(topics.first()) }
    var query by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    StudioScaffold(
        title = "Cybersecurity Learning Lab",
        subtitle = "Strictly defensive & authorized educational guidance",
        onBack = onBack,
        output = output,
        running = running,
        onStop = {
            activeJob?.cancel()
            running = false
        },
        vm = vm
    ) {
        GlassCard(borderColor = sem.success.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = sem.success)
                Text(
                    "Educational & defensive use only: learn secure coding, OWASP mitigations, Linux hardening, networking concepts, and log triage for authorized systems.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        StudioModeChips(topics, selectedTopic) { selectedTopic = it }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Ask a defensive topic or paste a log line") },
            placeholder = { Text("e.g., How do I prevent SQL injection in REST APIs?") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("cyber_query_input")
        )

        Button(
            onClick = {
                output = ""
                running = true
                val prompt = "Topic: $selectedTopic\nQuestion or Log:\n$query"
                activeJob = vm.runSpecializedStudio(
                    systemRole = "You are Bhabona AI Cybersecurity Learning Assistant. Provide strictly defensive, ethical, educational explanations for authorized lab environments. Never provide exploit payloads or unauthorized intrusion steps.",
                    prompt = prompt,
                    onChunk = { output = it },
                    onComplete = { _, _ -> running = false },
                    onError = { err ->
                        running = false
                        output = "Error: $err"
                    }
                )
            },
            enabled = !running && query.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("cyber_learn_button")
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Learn & Analyze")
        }
    }
}

@Composable
private fun StudioScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    output: String,
    running: Boolean,
    onStop: () -> Unit,
    vm: NexoraViewModel,
    controls: @Composable () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val copyScope = rememberCoroutineScope()
    val sem = LocalNexoraColors.current

    Column(modifier = Modifier.fillMaxSize()) {
        NexoraSubScreenHeader(title = title, subtitle = subtitle, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            controls()

            if (running) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = sem.cyan)
                            Text("Generating response...", style = MaterialTheme.typography.bodyMedium, color = sem.cyan)
                        }
                        OutlinedButton(onClick = onStop) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                }
            }

            if (output.isNotBlank()) {
                GlassCard(borderColor = sem.cyan.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Result", style = MaterialTheme.typography.titleSmall, color = sem.cyan)
                        Row {
                            IconButton(onClick = {
                                copyScope.launch {
                                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("studio_result", output)))
                                }
                                vm.showBanner("Copied result.")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = sem.cyan, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { SystemUtils.shareText(context, title, output) }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = sem.cyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    MarkdownCodeText(markdown = output)
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StudioModeChips(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val sem = LocalNexoraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val active = item == selected
            Surface(
                onClick = { onSelect(item) },
                shape = CircleShape,
                color = if (active) MaterialTheme.colorScheme.primaryContainer else sem.glassFill,
                border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else sem.glassBorder),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = item,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}

private fun shrink(source: Bitmap, maxDim: Int): Bitmap {
    val maxSide = maxOf(source.width, source.height)
    if (maxSide <= maxDim) return source
    val ratio = maxDim.toFloat() / maxSide.toFloat()
    return Bitmap.createScaledBitmap(
        source,
        (source.width * ratio).toInt().coerceAtLeast(1),
        (source.height * ratio).toInt().coerceAtLeast(1),
        true
    )
}
