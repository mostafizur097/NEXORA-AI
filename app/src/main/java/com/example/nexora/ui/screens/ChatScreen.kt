package com.example.nexora.ui.screens

import android.content.ClipData
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.nexora.core.AiModelChoice
import com.example.nexora.core.SystemUtils
import com.example.nexora.data.ChatMessageEntity
import com.example.nexora.data.ChatThread
import com.example.nexora.ui.AiStreamState
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.GlassCard
import com.example.nexora.ui.components.MarkdownCodeText
import com.example.nexora.ui.components.StatusPill
import com.example.ui.theme.LocalNexoraColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    vm: NexoraViewModel,
    aiState: AiStreamState,
    onOpenMenu: () -> Unit = {}
) {
    val context = LocalContext.current
    val sem = LocalNexoraColors.current
    val clipboard = LocalClipboard.current
    val copyScope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val threads by vm.chatThreads.collectAsStateWithLifecycle()
    val activeId by vm.activeThreadId.collectAsStateWithLifecycle()
    val activeThread = remember(threads, activeId) {
        threads.firstOrNull { it.id == activeId } ?: threads.firstOrNull()
    }
    val threadMessages = activeThread?.messages.orEmpty()

    var inputText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachmentLabel by remember { mutableStateOf<String?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ChatThread?>(null) }
    var showArchived by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val decoded = BitmapFactory.decodeStream(stream)
                    if (decoded != null) {
                        attachedBitmap = scaleDownBitmap(decoded, 1024)
                        attachmentLabel = "Image attached"
                    }
                }
            }.onFailure {
                vm.showBanner("Could not load selected image.")
            }
        }
    }

    LaunchedEffect(threadMessages.size, aiState) {
        if (threadMessages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(threadMessages.size) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("chat_open_menu_button")
            ) {
                Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(
                onClick = { showHistorySheet = true },
                modifier = Modifier.testTag("chat_history_button")
            ) {
                Icon(Icons.Rounded.History, contentDescription = "Conversations", tint = MaterialTheme.colorScheme.onSurface)
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = activeThread?.title ?: "Bhabona Chat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (activeThread?.isTemporary == true) {
                        Icon(
                            Icons.Rounded.VisibilityOff,
                            contentDescription = "Temporary chat",
                            tint = sem.warning,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = if (activeThread?.isTemporary == true) {
                        "Temporary • Memory off"
                    } else {
                        "${settings.modelChoice.displayName} • Streaming"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = sem.cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { vm.createNewChat(temporary = false) },
                modifier = Modifier.testTag("chat_new_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Chat", tint = MaterialTheme.colorScheme.primary)
            }
            if (activeThread != null && activeThread.messages.isNotEmpty()) {
                IconButton(onClick = { vm.exportChatThread(activeThread.id) }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Export chat", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Model Switcher + Temporary Chat Quick Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiModelChoice.entries.forEach { choice ->
                val selected = settings.modelChoice == choice
                Surface(
                    onClick = { vm.setModelChoice(choice) },
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else sem.glassFill,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else sem.glassBorder
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = if (choice == AiModelChoice.HYDROGEN) "Hydrogen" else "Flash-Lite",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Surface(
                onClick = { vm.createNewChat(temporary = true) },
                shape = CircleShape,
                color = sem.glassFill,
                border = BorderStroke(1.dp, sem.warning.copy(alpha = 0.5f)),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = sem.warning, modifier = Modifier.size(13.dp))
                    Text("Temp Chat", style = MaterialTheme.typography.labelSmall, color = sem.warning, maxLines = 1, softWrap = false)
                }
            }
        }

        HorizontalDivider(color = sem.glassBorder.copy(alpha = 0.5f), modifier = Modifier.padding(top = 6.dp))

        // Message Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (threadMessages.isEmpty() && aiState is AiStreamState.Idle) {
                item {
                    ChatEmptyHero(
                        onPickPrompt = { vm.sendThreadMessage(it) }
                    )
                }
            }

            items(threadMessages, key = { "${activeId}_${it.id}" }) { msg ->
                V2ChatBubble(
                    message = msg,
                    onSpeak = { vm.voiceManager.speak(msg.text, settings.language) },
                    onCopy = {
                        copyScope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("reply", msg.text)))
                        }
                        vm.showBanner("Copied to clipboard.")
                    },
                    onShare = { SystemUtils.shareText(context, "Bhabona AI Reply", msg.text) }
                )
            }

            when (aiState) {
                is AiStreamState.Thinking -> item {
                    GlassCard(modifier = Modifier.fillMaxWidth(0.75f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = sem.cyan)
                            Text("Thinking...", style = MaterialTheme.typography.bodyMedium, color = sem.cyan)
                        }
                    }
                }
                is AiStreamState.Streaming -> item {
                    V2ChatBubble(
                        message = ChatMessageEntity(role = "model", text = aiState.partialText, modelUsed = "streaming"),
                        onSpeak = {},
                        onCopy = {
                            copyScope.launch {
                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("reply", aiState.partialText)))
                            }
                        },
                        onShare = {}
                    )
                }
                is AiStreamState.Error -> item {
                    GlassCard(
                        borderColor = sem.danger.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = sem.danger)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(onClick = { vm.retryLastPrompt() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
                AiStreamState.Idle -> Unit
            }
        }

        // Attachment Preview Chip
        if (attachedBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    bitmap = attachedBitmap!!.asImageBitmap(),
                    contentDescription = "Selected attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, sem.cyan, RoundedCornerShape(10.dp))
                )
                Text(
                    attachmentLabel ?: "Image ready",
                    style = MaterialTheme.typography.labelMedium,
                    color = sem.cyan,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    attachedBitmap = null
                    attachmentLabel = null
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = sem.danger)
                }
            }
        }

        // Composer Bar
        val isGenerating = aiState is AiStreamState.Thinking || aiState is AiStreamState.Streaming
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, sem.glassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("chat_attach_image_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = "Attach image", tint = sem.cyan)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Ask Bhabona anything...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_message_input")
                    )
                }
                if (isGenerating) {
                    Surface(
                        onClick = { vm.stopActiveGeneration() },
                        shape = CircleShape,
                        color = sem.danger,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_stop_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = Color.White)
                        }
                    }
                } else {
                    Surface(
                        onClick = {
                            if (inputText.isNotBlank() || attachedBitmap != null) {
                                val txt = inputText
                                val bmp = attachedBitmap
                                val lbl = attachmentLabel
                                inputText = ""
                                attachedBitmap = null
                                attachmentLabel = null
                                vm.sendThreadMessage(txt, bmp, lbl)
                            }
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(sem.neonPurple, sem.electricBlue, sem.cyan)))
                            .testTag("chat_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Conversations", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { showArchived = !showArchived }) {
                            Text(if (showArchived) "Active" else "Archived")
                        }
                        Button(onClick = {
                            vm.createNewChat(temporary = false)
                            showHistorySheet = false
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New")
                        }
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search chats...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val visible = threads.filter {
                    it.isArchived == showArchived &&
                        (searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true))
                }
                if (visible.isEmpty()) {
                    Text(
                        if (showArchived) "No archived chats." else "No conversations found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visible, key = { it.id }) { thread ->
                            val selected = thread.id == activeId
                            GlassCard(
                                borderColor = if (selected) MaterialTheme.colorScheme.primary else sem.glassBorder,
                                onClick = {
                                    vm.selectChat(thread.id)
                                    showHistorySheet = false
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            if (thread.isPinned) {
                                                Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = sem.cyan, modifier = Modifier.size(14.dp))
                                            }
                                            Text(thread.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text("${thread.messages.size} messages", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { vm.togglePinChat(thread.id) }) {
                                        Icon(Icons.Rounded.PushPin, contentDescription = "Pin", tint = if (thread.isPinned) sem.cyan else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { renameTarget = thread }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { vm.toggleArchiveChat(thread.id) }) {
                                        Icon(Icons.Rounded.Archive, contentDescription = "Archive", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { vm.deleteChat(thread.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = sem.danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Chat") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    vm.renameChat(target.id, text)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { OutlinedButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ChatEmptyHero(onPickPrompt: (String) -> Unit) {
    val sem = LocalNexoraColors.current
    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_bhabona_girl_ai) else null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .border(2.dp, Brush.linearGradient(listOf(sem.neonPurple, sem.cyan)), CircleShape)
        ) {
            AsyncImage(
                model = R.drawable.img_bhabona_girl_ai,
                contentDescription = "Bhabona AI",
                placeholder = preview,
                error = preview,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().scale(1.06f)
            )
        }
        Text("Start a smart conversation", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Ask in বাংলা or English, attach a photo, switch Gemini models, or start a private Temporary Chat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        listOf(
            "Explain quantum computing simply in Bengali",
            "Write a clean Kotlin ViewModel example",
            "Plan my study routine for today"
        ).forEach { prompt ->
            Surface(
                onClick = { onPickPrompt(prompt) },
                shape = RoundedCornerShape(14.dp),
                color = sem.glassFill,
                border = BorderStroke(1.dp, sem.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = sem.cyan, modifier = Modifier.size(16.dp))
                    Text(prompt, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun V2ChatBubble(
    message: ChatMessageEntity,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val isUser = message.role == "user"
    val sem = LocalNexoraColors.current
    val shape = RoundedCornerShape(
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
                    .widthIn(max = 300.dp)
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color(0xFF28205C), Color(0xFF1A345C))))
                    .border(1.dp, sem.electricBlue.copy(alpha = 0.45f), shape)
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Text(message.text, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            }
        } else {
            val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_bhabona_girl_ai) else null
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    AsyncImage(
                        model = R.drawable.img_bhabona_girl_ai,
                        contentDescription = "Bhabona",
                        placeholder = preview,
                        error = preview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().scale(1.06f)
                    )
                }
                Surface(
                    shape = shape,
                    color = sem.glassFill,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, sem.glassBorder),
                    modifier = Modifier.widthIn(max = 310.dp)
                ) {
                    Column(modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 4.dp)) {
                        MarkdownCodeText(markdown = message.text)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = message.modelUsed.ifBlank { "bhabona" }.take(18),
                                dotColor = if (message.modelUsed == "streaming") sem.cyan else sem.neonPurple
                            )
                            if (message.modelUsed != "streaming") {
                                Row {
                                    IconButton(onClick = onSpeak) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak", tint = sem.cyan, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = onCopy) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = onShare) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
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

private fun scaleDownBitmap(source: Bitmap, maxDim: Int): Bitmap {
    val maxSide = maxOf(source.width, source.height)
    if (maxSide <= maxDim) return source
    val ratio = maxDim.toFloat() / maxSide.toFloat()
    val w = (source.width * ratio).toInt().coerceAtLeast(1)
    val h = (source.height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, w, h, true)
}
