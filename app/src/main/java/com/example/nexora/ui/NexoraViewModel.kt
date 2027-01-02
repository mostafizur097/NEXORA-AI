package com.example.nexora.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nexora.ai.AiBrainRepository
import com.example.nexora.ai.OfflineAction
import com.example.nexora.ai.OfflineCommandEngine
import com.example.nexora.ai.StructuredTaskPlan
import com.example.nexora.calling.CallingManager
import com.example.nexora.calling.DeviceContact
import com.example.nexora.core.AiModelChoice
import com.example.nexora.core.DeviceTelemetry
import com.example.nexora.core.InstalledAppInfo
import com.example.nexora.core.NexoraLanguage
import com.example.nexora.core.NexoraPreferences
import com.example.nexora.core.SystemUtils
import com.example.nexora.core.UserSettings
import com.example.nexora.core.VoicePersona
import com.example.nexora.core.getFirebaseInitDiagnostic
import com.example.nexora.core.isFirebaseReady
import com.example.nexora.data.AutomationLogEntity
import com.example.nexora.data.ChatMessageEntity
import com.example.nexora.data.ChatThread
import com.example.nexora.data.ContactAliasEntity
import com.example.nexora.data.ConversationStore
import com.example.nexora.data.CustomCommandEntity
import com.example.nexora.data.MemoryEntity
import com.example.nexora.data.NexoraDatabase
import com.example.nexora.data.NexoraRepository
import com.example.nexora.data.NoteEntity
import com.example.nexora.data.TaskItemEntity
import com.example.nexora.data.UsageStats
import com.example.nexora.research.ResearchSnapshot
import com.example.nexora.research.WebResearchEngine
import com.example.nexora.security.KeystoreHelper
import com.example.nexora.security.KeystoreStatus
import com.example.nexora.termux.TermuxBridge
import com.example.nexora.voice.VoiceAssistantManager
import com.example.nexora.voice.VoiceUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Thinking : AiStreamState
    data class Streaming(val partialText: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class PendingApproval(
    val title: String,
    val description: String,
    val actionType: String,
    val payload: String
)

class NexoraViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val tag = "NexoraViewModel"

    val preferences = NexoraPreferences(appContext)
    private val repository = NexoraRepository(appContext)
    private val conversationStore = ConversationStore(appContext)
    private val aiBrain = AiBrainRepository()
    val storageStatus: StateFlow<String> = repository.storageMode

    val chatThreads: StateFlow<List<ChatThread>> = conversationStore.threads
    val activeThreadId: StateFlow<String> = conversationStore.activeThreadId
    val usageStats: StateFlow<UsageStats> = conversationStore.stats

    val settings: StateFlow<UserSettings> = preferences.settingsFlow
        .catch { e ->
            Log.e(tag, "settingsFlow failed", e)
            emit(UserSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val messages: StateFlow<List<ChatMessageEntity>> = repository.messages
        .catch { e -> Log.e(tag, "messages flow failed", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .catch { e -> Log.e(tag, "memories flow failed", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskItemEntity>> = repository.tasks
        .catch { e -> Log.e(tag, "tasks flow failed", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .catch { e -> Log.e(tag, "notes flow failed", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aliases: StateFlow<List<ContactAliasEntity>> = repository.aliases
        .catch { e -> Log.e(tag, "aliases flow failed", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<AutomationLogEntity>> = repository.logs
        .catch { e -> Log.e(tag, "logs flow failed", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customCommands: StateFlow<List<CustomCommandEntity>> = repository.customCommands
        .catch { e -> Log.e(tag, "customCommands flow failed", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiState: StateFlow<AiStreamState> = _aiState.asStateFlow()

    private val _telemetry = MutableStateFlow(SystemUtils.safeDefaultTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _flashlightOn = MutableStateFlow(false)
    val flashlightOn: StateFlow<Boolean> = _flashlightOn.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _contacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val contacts: StateFlow<List<DeviceContact>> = _contacts.asStateFlow()

    private val _keystoreStatus = MutableStateFlow(KeystoreHelper.initialStatus())
    val keystoreStatus: StateFlow<KeystoreStatus> = _keystoreStatus.asStateFlow()

    private val _pendingApproval = MutableStateFlow<PendingApproval?>(null)
    val pendingApproval: StateFlow<PendingApproval?> = _pendingApproval.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingNavigation = MutableStateFlow<String?>(null)
    val pendingNavigation: StateFlow<String?> = _pendingNavigation.asStateFlow()

    private val _pendingBrowserQuery = MutableStateFlow<String?>(null)
    val pendingBrowserQuery: StateFlow<String?> = _pendingBrowserQuery.asStateFlow()

    private val _browserSummary = MutableStateFlow("")
    val browserSummary: StateFlow<String> = _browserSummary.asStateFlow()

    private val _browserSummarizing = MutableStateFlow(false)
    val browserSummarizing: StateFlow<Boolean> = _browserSummarizing.asStateFlow()

    private val _researchSnapshot = MutableStateFlow<ResearchSnapshot?>(null)
    val researchSnapshot: StateFlow<ResearchSnapshot?> = _researchSnapshot.asStateFlow()

    private val _researchLoading = MutableStateFlow(false)
    val researchLoading: StateFlow<Boolean> = _researchLoading.asStateFlow()

    private val _researchReport = MutableStateFlow("")
    val researchReport: StateFlow<String> = _researchReport.asStateFlow()

    private val _taskPlan = MutableStateFlow<StructuredTaskPlan?>(null)
    val taskPlan: StateFlow<StructuredTaskPlan?> = _taskPlan.asStateFlow()

    private val _planningLoading = MutableStateFlow(false)
    val planningLoading: StateFlow<Boolean> = _planningLoading.asStateFlow()

    val voiceManager = VoiceAssistantManager(appContext) { transcript ->
        sendCommand(transcript, fromVoice = true)
    }
    val voiceState: StateFlow<VoiceUiState> = voiceManager.state

    private var activeAiJob: Job? = null
    private var lastFailedPrompt: String? = null

    init {
        refreshTelemetry()
        checkKeystoreAsync()
        loadInstalledApps()
        viewModelScope.launch {
            runCatching { voiceManager.warmUp() }
            settings.collect { s ->
                runCatching { voiceManager.updateSpeechParams(s.speechRate, s.speechPitch, s.preferredVoiceName) }
            }
        }
        viewModelScope.launch {
            messages.collect { legacy ->
                if (legacy.isNotEmpty()) {
                    conversationStore.seedFromLegacyMessagesIfEmpty(legacy)
                }
            }
        }
    }

    private fun checkKeystoreAsync() {
        viewModelScope.launch(Dispatchers.IO) {
            _keystoreStatus.value = KeystoreHelper.ensureAndCheckVaultKey()
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun consumeNavigation(): String? {
        val route = _pendingNavigation.value
        _pendingNavigation.value = null
        return route
    }

    fun consumeBrowserQuery(): String? {
        val q = _pendingBrowserQuery.value
        _pendingBrowserQuery.value = null
        return q
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun refreshTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            _telemetry.value = SystemUtils.readTelemetry(appContext)
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = SystemUtils.getLaunchableApps(appContext)
        }
    }

    fun searchContacts(query: String) {
        viewModelScope.launch {
            _contacts.value = CallingManager.searchContacts(appContext, query)
        }
    }

    fun completeOnboarding(language: NexoraLanguage, userName: String) {
        viewModelScope.launch {
            preferences.completeOnboarding(language, userName)
            if (userName.isNotBlank()) {
                repository.addMemory("Preference", "User Name", userName, language.code)
            }
            val welcome = if (language == NexoraLanguage.BENGALI) {
                "স্বাগতম${if (userName.isNotBlank()) " $userName" else ""}! আমি Bhabona Ai। ভয়েস বা টেক্সটে বাংলা ও ইংরেজিতে যেকোনো প্রশ্ন বা কমান্ড দিন।"
            } else {
                "Welcome${if (userName.isNotBlank()) ", $userName" else ""}! I am Bhabona Ai. Ask anything or give voice/text commands in Bengali or English."
            }
            if (messages.value.isEmpty()) {
                repository.addMessage("model", welcome, language.code, "WELCOME", "bhabona-core")
            }
        }
    }

    fun sendCommand(rawText: String, fromVoice: Boolean = false) {
        val text = rawText.trim()
        if (text.isBlank()) return
        val langTag = if (SystemUtils.containsBengali(text)) "bn" else "en"

        viewModelScope.launch {
            val currentSettings = settings.first()
            conversationStore.recordPrompt(fromVoice)
            val activeThread = conversationStore.getActiveThread()
            val userMsg = ChatMessageEntity(
                id = System.currentTimeMillis(),
                role = "user",
                text = text,
                language = langTag,
                intentTag = if (fromVoice) "VOICE" else "TEXT"
            )
            if (!activeThread.isTemporary) {
                repository.addMessage("user", text, langTag, userMsg.intentTag)
            }
            conversationStore.appendMessage(activeThread.id, userMsg)

            // Emergency stop blocks device automation
            val offlineMatch = OfflineCommandEngine.match(
                rawCommand = text,
                aliases = repository.getAliasesSnapshot(),
                customCommands = repository.getCustomCommandsSnapshot()
            )
            if (offlineMatch != null && !currentSettings.emergencyStopActive) {
                val handled = executeOfflineAction(offlineMatch, text, langTag, currentSettings, fromVoice)
                if (handled) return@launch
            }

            if (offlineMatch != null && currentSettings.emergencyStopActive) {
                val msg = if (langTag == "bn") {
                    "জরুরি স্টপ (Emergency Stop) চালু আছে। ডিভাইস অটোমেশন বন্ধ রাখা হয়েছে।"
                } else {
                    "Emergency Stop is active. Device automation is paused until you disable it in Security Center."
                }
                repository.addMessage("model", msg, langTag, "SAFETY_BLOCK")
                repository.logAction(text, langTag, "OFFLINE_ACTION", "CANCELLED", "Blocked by Emergency Stop")
                if (fromVoice || currentSettings.autoSpeakReplies) voiceManager.speak(msg, currentSettings.language)
                return@launch
            }

            // Route to real Gemini AI Brain via Firebase AI Logic
            runGeminiChat(text, langTag, currentSettings, fromVoice)
        }
    }

    private suspend fun executeOfflineAction(
        action: OfflineAction,
        rawCommand: String,
        lang: String,
        currentSettings: UserSettings,
        fromVoice: Boolean
    ): Boolean {
        val bn = lang == "bn"
        val reply: String
        var intentName = "DEVICE_ACTION"
        var status = "SUCCESS"

        when (action) {
            is OfflineAction.OpenApp -> {
                intentName = "LAUNCH_APP"
                if (!currentSettings.allowAppLaunch) {
                    reply = if (bn) "Security Center-এ অ্যাপ লঞ্চ অনুমতি বন্ধ আছে।" else "App launching is disabled in the Automation Allowlist."
                    status = "CANCELLED"
                } else {
                    val res = SystemUtils.launchAppByName(appContext, action.query)
                    if (res.isSuccess) {
                        reply = if (bn) "${action.displayLabel} খোলা হয়েছে।" else "Opened ${action.displayLabel}."
                    } else {
                        reply = if (bn) "${action.displayLabel} পাওয়া যায়নি।" else (res.exceptionOrNull()?.message ?: "App not found.")
                        status = "FAILED"
                    }
                }
            }
            is OfflineAction.OpenSettings -> {
                intentName = "OPEN_SETTINGS"
                if (!currentSettings.allowSettingsOpen) {
                    reply = if (bn) "Security Center-এ সেটিংস খোলার অনুমতি বন্ধ আছে।" else "Settings shortcuts are disabled in Allowlist."
                    status = "CANCELLED"
                } else {
                    val ok = SystemUtils.openSettingsAction(appContext, action.settingsAction)
                    reply = if (ok) {
                        if (bn) "${action.label} খোলা হয়েছে।" else "Opened ${action.label}."
                    } else {
                        status = "FAILED"
                        "Unable to open ${action.label}."
                    }
                }
            }
            is OfflineAction.Flashlight -> {
                intentName = "FLASHLIGHT"
                val res = SystemUtils.setFlashlight(appContext, action.enabled)
                if (res.isSuccess) {
                    _flashlightOn.value = action.enabled
                    reply = if (bn) {
                        if (action.enabled) "ফ্ল্যাশলাইট চালু করা হয়েছে।" else "ফ্ল্যাশলাইট বন্ধ করা হয়েছে।"
                    } else {
                        if (action.enabled) "Flashlight turned on." else "Flashlight turned off."
                    }
                } else {
                    status = "FAILED"
                    reply = res.exceptionOrNull()?.message ?: "Flashlight unavailable."
                }
            }
            is OfflineAction.VolumeAdjust -> {
                intentName = "VOLUME"
                SystemUtils.adjustVolume(appContext, action.raise)
                refreshTelemetry()
                reply = if (bn) {
                    if (action.raise) "ভলিউম বাড়ানো হয়েছে।" else "ভলিউম কমানো হয়েছে।"
                } else {
                    if (action.raise) "Media volume raised." else "Media volume lowered."
                }
            }
            is OfflineAction.RingerMode -> {
                intentName = "RINGER_MODE"
                val res = SystemUtils.setRingerMode(appContext, action.mode)
                refreshTelemetry()
                if (res.isSuccess) {
                    reply = if (bn) "${action.label} মোড চালু করা হয়েছে।" else "Switched ringer mode to ${action.label}."
                } else {
                    status = "FAILED"
                    reply = res.exceptionOrNull()?.message ?: "Cannot change ringer mode."
                }
            }
            is OfflineAction.DialContact -> {
                intentName = "CALLING"
                if (action.resolvedPhone != null) {
                    _pendingApproval.value = PendingApproval(
                        title = if (bn) "কল নিশ্চিত করুন" else "Confirm Call",
                        description = if (bn) "${action.resolvedName} (${action.resolvedPhone}) নম্বরে কল করবেন?" else "Place call to ${action.resolvedName} (${action.resolvedPhone})?",
                        actionType = "CALL",
                        payload = action.resolvedPhone
                    )
                    status = "CONFIRM_REQUIRED"
                    reply = if (bn) "${action.resolvedName} (${action.resolvedPhone})-কে কল করার আগে আপনার অনুমতি প্রয়োজন।" else "Please approve the call to ${action.resolvedName} (${action.resolvedPhone})."
                } else {
                    CallingManager.openDialer(appContext, "")
                    _pendingNavigation.value = "calling"
                    reply = if (bn) "কলিং সেন্টার ও ডায়ালার খোলা হয়েছে। কন্ট্যাক্ট অ্যাড করতে আলিয়াস সেভ করুন।" else "Opened Calling Center & Dialer. Save an alias like 'Dad' for quick lookup."
                }
            }
            is OfflineAction.WebSearch -> {
                intentName = "WEB_SEARCH"
                if (!currentSettings.allowBrowserActions) {
                    reply = if (bn) "ব্রাউজার অ্যাকশন Allowlist-এ বন্ধ আছে।" else "Browser actions are disabled in Allowlist."
                    status = "CANCELLED"
                } else {
                    _pendingBrowserQuery.value = "https://www.google.com/search?q=${android.net.Uri.encode(action.query)}"
                    _pendingNavigation.value = "browser"
                    reply = if (bn) "ব্রাউজারে \"${action.query}\" সার্চ করা হচ্ছে।" else "Searching for \"${action.query}\" in Browser Agent."
                }
            }
            is OfflineAction.OpenUrl -> {
                intentName = "OPEN_URL"
                _pendingBrowserQuery.value = action.url
                _pendingNavigation.value = "browser"
                reply = if (bn) "${action.url} ব্রাউজারে খোলা হচ্ছে।" else "Opening ${action.url} in Browser Agent."
            }
            is OfflineAction.OpenTermux -> {
                intentName = "TERMUX"
                _pendingNavigation.value = "termux"
                if (!currentSettings.allowTermuxLaunch) {
                    reply = if (bn) "Termux লঞ্চ Allowlist-এ বন্ধ আছে।" else "Termux launching is disabled in Allowlist."
                    status = "CANCELLED"
                } else {
                    val res = TermuxBridge.openTermux(appContext)
                    reply = if (res.isSuccess) {
                        if (bn) "Termux খোলা হয়েছে।" else "Termux opened."
                    } else {
                        status = "FAILED"
                        res.exceptionOrNull()?.message ?: "Termux not installed."
                    }
                }
            }
            is OfflineAction.AddTask -> {
                intentName = "ADD_TASK"
                repository.addTask(action.title, priority = "HIGH")
                reply = if (bn) "টাস্ক যোগ করা হয়েছে: \"${action.title}\"" else "Task saved: \"${action.title}\""
            }
            is OfflineAction.AddNote -> {
                intentName = "ADD_NOTE"
                repository.addNote(action.title, action.content)
                reply = if (bn) "নোট সংরক্ষণ করা হয়েছে: \"${action.title}\"" else "Note saved: \"${action.title}\""
            }
            is OfflineAction.SaveMemory -> {
                intentName = "SAVE_MEMORY"
                repository.addMemory("Preference", action.key, action.value, lang)
                reply = if (bn) "মেমোরিতে সংরক্ষণ করা হয়েছে: ${action.value}" else "Saved to memory: ${action.value}"
            }
            is OfflineAction.ShowTasks -> {
                intentName = "SHOW_TASKS"
                _pendingNavigation.value = "productivity"
                val openCount = tasks.value.count { !it.isCompleted }
                reply = if (bn) "আপনার $openCount টি চলমান কাজ আছে। Personal Assistant খোলা হচ্ছে।" else "You have $openCount pending tasks. Opening Personal Assistant."
            }
            is OfflineAction.NavigateScreen -> {
                intentName = "NAVIGATE"
                _pendingNavigation.value = action.route
                reply = if (bn) "${action.label} খোলা হচ্ছে।" else "Opening ${action.label}."
            }
        }

        val activeThread = conversationStore.getActiveThread()
        val replyEntity = ChatMessageEntity(
            id = System.currentTimeMillis() + 1L,
            role = "model",
            text = reply,
            language = lang,
            intentTag = intentName,
            modelUsed = "offline-engine"
        )
        conversationStore.appendMessage(activeThread.id, replyEntity)
        if (!activeThread.isTemporary) {
            repository.addMessage("model", reply, lang, intentName, "offline-engine")
        }
        repository.logAction(rawCommand, lang, intentName, status, reply)
        if (fromVoice || currentSettings.autoSpeakReplies) {
            voiceManager.speak(reply, currentSettings.language)
        }
        return true
    }

    fun retryLastPrompt() {
        val last = lastFailedPrompt ?: return
        sendCommand(last)
    }

    fun stopActiveGeneration() {
        activeAiJob?.cancel()
        activeAiJob = null
        _aiState.value = AiStreamState.Idle
        showBanner("Generation stopped.")
    }

    fun sendThreadMessage(
        rawText: String,
        attachedBitmap: Bitmap? = null,
        attachmentLabel: String? = null
    ) {
        val text = rawText.trim()
        if (text.isBlank() && attachedBitmap == null) return
        val promptDisplay = if (!attachmentLabel.isNullOrBlank()) {
            "[📎 $attachmentLabel]\n$text".trim()
        } else text
        val langTag = if (SystemUtils.containsBengali(text)) "bn" else "en"

        viewModelScope.launch {
            val currentSettings = settings.first()
            val activeThread = conversationStore.getActiveThread()
            conversationStore.recordPrompt(fromVoice = false)
            if (attachedBitmap != null) conversationStore.recordAttachmentAnalyzed()

            val userEntity = ChatMessageEntity(
                id = System.currentTimeMillis(),
                role = "user",
                text = promptDisplay,
                language = langTag,
                intentTag = if (attachedBitmap != null) "MULTIMODAL" else "CHAT"
            )
            conversationStore.appendMessage(activeThread.id, userEntity)
            if (!activeThread.isTemporary) {
                repository.addMessage("user", promptDisplay, langTag, userEntity.intentTag)
            }
            runGeminiChat(
                prompt = text.ifBlank { "Analyze the attached image carefully and summarize what you see." },
                lang = langTag,
                currentSettings = currentSettings,
                fromVoice = false,
                targetThreadId = activeThread.id,
                isTemporary = activeThread.isTemporary,
                bitmap = attachedBitmap
            )
        }
    }

    fun createNewChat(temporary: Boolean = false) {
        conversationStore.createNewThread(
            title = if (temporary) "Temporary Chat" else "New Chat",
            isTemporary = temporary
        )
        _aiState.value = AiStreamState.Idle
        showBanner(if (temporary) "Temporary chat started (memory off)." else "New conversation started.")
    }

    fun selectChat(threadId: String) {
        conversationStore.selectThread(threadId)
        _aiState.value = AiStreamState.Idle
    }

    fun renameChat(threadId: String, title: String) = conversationStore.renameThread(threadId, title)
    fun togglePinChat(threadId: String) = conversationStore.togglePin(threadId)
    fun toggleArchiveChat(threadId: String) = conversationStore.toggleArchive(threadId)
    fun deleteChat(threadId: String) = conversationStore.deleteThread(threadId)

    fun exportChatThread(threadId: String) {
        val md = conversationStore.exportThreadMarkdown(threadId)
        if (md.isNotBlank()) SystemUtils.shareText(appContext, "Bhabona AI Chat Export", md)
    }

    fun runSpecializedStudio(
        systemRole: String,
        prompt: String,
        bitmap: Bitmap? = null,
        onChunk: (String) -> Unit,
        onComplete: (String, String) -> Unit,
        onError: (String) -> Unit
    ): Job {
        return viewModelScope.launch {
            if (!isFirebaseReady(appContext)) {
                onError("Firebase AI is not initialized in this build.")
                return@launch
            }
            try {
                conversationStore.recordStudioRun(withAttachment = bitmap != null)
                val (result, modelUsed) = aiBrain.streamSpecializedStudio(
                    systemRole = systemRole,
                    prompt = prompt,
                    bitmap = bitmap,
                    language = settings.value.language,
                    preferredModel = settings.value.modelChoice,
                    onChunk = onChunk
                )
                conversationStore.recordAiReply()
                repository.logAction(prompt.take(60), settings.value.language.code, "STUDIO", "SUCCESS", modelUsed)
                onComplete(result, modelUsed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Studio generation failed.")
            }
        }
    }

    private fun runGeminiChat(
        prompt: String,
        lang: String,
        currentSettings: UserSettings,
        fromVoice: Boolean,
        targetThreadId: String = conversationStore.getActiveThread().id,
        isTemporary: Boolean = conversationStore.getActiveThread().isTemporary,
        bitmap: Bitmap? = null
    ) {
        activeAiJob?.cancel()
        lastFailedPrompt = prompt
        activeAiJob = viewModelScope.launch {
            if (!isFirebaseReady(appContext)) {
                val diag = getFirebaseInitDiagnostic()?.let { "\n\nDetails: $it" }.orEmpty()
                val msg = if (lang == "bn") {
                    "Firebase AI এখনো চালু হয়নি। প্যাকেজ `com.bhaboba.ai`-এর জন্য সঠিক `google-services.json` যুক্ত করে নতুন APK বিল্ড করুন।$diag"
                } else {
                    "Firebase AI is not initialized in this build. Make sure `google-services.json` for `com.bhaboba.ai` is included and rebuild the app.$diag"
                }
                _aiState.value = AiStreamState.Error(msg)
                repository.logAction(prompt, lang, "AI_CHAT", "FAILED", "FirebaseApp not initialized: ${diag.trim()}")
                return@launch
            }
            _aiState.value = AiStreamState.Thinking
            try {
                val memoriesSnapshot = if (!isTemporary && currentSettings.memoryEnabled) {
                    repository.getMemoriesSnapshot()
                } else emptyList()
                val historySnapshot = conversationStore.threads.value
                    .firstOrNull { it.id == targetThreadId }?.messages ?: messages.value

                val (fullReply, usedModel) = if (bitmap != null) {
                    aiBrain.streamChatWithBitmap(
                        prompt = prompt,
                        bitmap = bitmap,
                        historyMessages = historySnapshot,
                        language = currentSettings.language,
                        preferredModel = currentSettings.modelChoice,
                        memories = memoriesSnapshot,
                        userName = currentSettings.userName,
                        onChunk = { partial -> _aiState.value = AiStreamState.Streaming(partial) }
                    )
                } else {
                    aiBrain.streamChatReply(
                        prompt = prompt,
                        historyMessages = historySnapshot,
                        language = currentSettings.language,
                        preferredModel = currentSettings.modelChoice,
                        memories = memoriesSnapshot,
                        userName = currentSettings.userName,
                        onChunk = { partial -> _aiState.value = AiStreamState.Streaming(partial) }
                    )
                }
                if (fullReply.isNotBlank()) {
                    lastFailedPrompt = null
                    conversationStore.recordAiReply()
                    val replyEntity = ChatMessageEntity(
                        id = System.currentTimeMillis() + 1L,
                        role = "model",
                        text = fullReply,
                        language = lang,
                        intentTag = if (isTemporary) "TEMP_CHAT" else "GEMINI_CHAT",
                        modelUsed = usedModel
                    )
                    conversationStore.appendMessage(targetThreadId, replyEntity)
                    if (!isTemporary) {
                        repository.addMessage("model", fullReply, lang, "GEMINI_CHAT", usedModel)
                    }
                    repository.logAction(prompt, lang, "AI_CHAT", "SUCCESS", "Replied via $usedModel")
                    _aiState.value = AiStreamState.Idle
                    if (fromVoice || currentSettings.autoSpeakReplies) {
                        voiceManager.speak(fullReply, currentSettings.language)
                    }
                } else {
                    _aiState.value = AiStreamState.Error("Empty response received from Gemini.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(tag, "AI chat timed out", e)
                _aiState.value = AiStreamState.Error("AI request timed out. Check your connection and retry.")
                repository.logAction(prompt, lang, "AI_CHAT", "FAILED", "Timeout")
            } catch (e: CancellationException) {
                _aiState.value = AiStreamState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(tag, "AI chat failed", e)
                val raw = e.localizedMessage ?: "Gemini AI request failed."
                val msg = if (raw.contains("Default FirebaseApp is not initialized", ignoreCase = true)) {
                    if (lang == "bn") {
                        "Firebase AI ইনিশিয়ালাইজ হয়নি। `com.bhaboba.ai` প্যাকেজের `google-services.json` যুক্ত করে নতুন বিল্ড করুন।"
                    } else {
                        "Firebase AI is not initialized for this package. Ensure `google-services.json` matches `com.bhaboba.ai` and rebuild."
                    }
                } else {
                    raw
                }
                _aiState.value = AiStreamState.Error(msg)
                repository.logAction(prompt, lang, "AI_CHAT", "FAILED", raw)
            }
        }
    }

    fun approvePendingAction() {
        val pending = _pendingApproval.value ?: return
        _pendingApproval.value = null
        when (pending.actionType) {
            "CALL" -> {
                val res = CallingManager.placeDirectCall(appContext, pending.payload)
                val ok = res.isSuccess
                showBanner(if (ok) "Calling ${pending.payload}" else (res.exceptionOrNull()?.message ?: "Opened dialer."))
                viewModelScope.launch {
                    repository.logAction("Call ${pending.payload}", "en", "CALL_PHONE", if (ok) "SUCCESS" else "FAILED", pending.description)
                }
            }
            "TERMUX" -> {
                val res = TermuxBridge.openTermux(appContext, pending.payload)
                showBanner(res.getOrElse { it.message ?: "Command copied." })
                viewModelScope.launch {
                    repository.logAction(pending.payload, "en", "TERMUX_EXEC", if (res.isSuccess) "SUCCESS" else "FAILED", "Approved by user")
                }
            }
        }
    }

    fun dismissPendingApproval() {
        val pending = _pendingApproval.value ?: return
        _pendingApproval.value = null
        viewModelScope.launch {
            repository.logAction(pending.title, "en", pending.actionType, "CANCELLED", "Cancelled by user")
        }
    }

    fun requestCallApproval(name: String, phone: String) {
        _pendingApproval.value = PendingApproval(
            title = "Confirm Outgoing Call",
            description = "Call $name ($phone)? Bhabona Ai never places calls silently without confirmation.",
            actionType = "CALL",
            payload = phone
        )
    }

    fun requestTermuxRun(command: String, isHighRisk: Boolean) {
        val trimmed = command.trim()
        if (trimmed.isBlank()) return
        if (settings.value.emergencyStopActive) {
            showBanner("Emergency Stop is active. Disable it in Security Center first.")
            return
        }
        if (isHighRisk) {
            _pendingApproval.value = PendingApproval(
                title = "High-Risk Command Warning",
                description = "Command:\n$trimmed\n\nCopy & open in Termux only if you understand the impact.",
                actionType = "TERMUX",
                payload = trimmed
            )
        } else {
            val res = TermuxBridge.openTermux(appContext, trimmed)
            showBanner(res.getOrElse { it.message ?: "Copied to clipboard." })
            viewModelScope.launch {
                repository.logAction(trimmed, "en", "TERMUX_COPY", if (res.isSuccess) "SUCCESS" else "FAILED", "Rootless Termux handoff")
            }
        }
    }

    fun toggleFlashlight() {
        val next = !_flashlightOn.value
        val res = SystemUtils.setFlashlight(appContext, next)
        if (res.isSuccess) {
            _flashlightOn.value = next
            showBanner(if (next) "Flashlight ON" else "Flashlight OFF")
        } else {
            showBanner(res.exceptionOrNull()?.message ?: "Flashlight unavailable.")
        }
    }

    fun setMediaVolume(value: Int) {
        SystemUtils.setMediaVolume(appContext, value)
        refreshTelemetry()
    }

    fun setBrightness(value: Int) {
        val res = SystemUtils.setBrightness(appContext, value)
        if (res.isFailure) {
            showBanner(res.exceptionOrNull()?.message ?: "Grant Modify System Settings first.")
        }
        refreshTelemetry()
    }

    fun setRingerMode(mode: Int) {
        val res = SystemUtils.setRingerMode(appContext, mode)
        if (res.isFailure) {
            showBanner(res.exceptionOrNull()?.message ?: "DND access required for silent mode.")
        }
        refreshTelemetry()
    }

    // Emergency Stop kills active AI job, voice listening, speech, and pauses automation
    fun triggerEmergencyStop() {
        activeAiJob?.cancel()
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        _aiState.value = AiStreamState.Idle
        viewModelScope.launch {
            val newState = !settings.value.emergencyStopActive
            preferences.setEmergencyStop(newState)
            repository.logAction(
                "Emergency Stop",
                "en",
                "SECURITY",
                if (newState) "CANCELLED" else "SUCCESS",
                if (newState) "All automated actions halted." else "Automation resumed by user."
            )
            showBanner(if (newState) "EMERGENCY STOP ACTIVE — Automation halted." else "Automation resumed.")
        }
    }

    fun generateTaskPlan(goal: String) {
        if (goal.isBlank()) return
        viewModelScope.launch {
            _planningLoading.value = true
            try {
                val plan = aiBrain.generateTaskPlan(goal)
                _taskPlan.value = plan
                repository.logAction(goal, plan.language, "TASK_PLAN", "SUCCESS", "${plan.steps.size} steps generated")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showBanner("Plan failed: ${e.localizedMessage}")
            } finally {
                _planningLoading.value = false
            }
        }
    }

    fun applyPlanToTasks() {
        val plan = _taskPlan.value ?: return
        viewModelScope.launch {
            plan.steps.forEach { step ->
                repository.addTask(
                    title = "${step.stepNumber}. ${step.action}",
                    description = step.detail,
                    priority = if (step.requiresApproval) "HIGH" else "MEDIUM"
                )
            }
            showBanner("Added ${plan.steps.size} steps to your Task List.")
        }
    }

    fun summarizeBrowserText(url: String, pageText: String) {
        if (pageText.isBlank()) {
            showBanner("No readable text extracted from this page yet.")
            return
        }
        viewModelScope.launch {
            _browserSummarizing.value = true
            _browserSummary.value = ""
            try {
                val prompt = "Summarize this webpage clearly in 4-6 bullet points:\nURL: $url\n\nContent:\n${pageText.take(6000)}"
                aiBrain.streamUtility(prompt, settings.value.language) { partial ->
                    _browserSummary.value = partial
                }
                repository.logAction("Summarize $url", settings.value.language.code, "BROWSER_SUMMARY", "SUCCESS", "Summarized via Gemini")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _browserSummary.value = "Error: ${e.localizedMessage}"
            } finally {
                _browserSummarizing.value = false
            }
        }
    }

    fun clearBrowserSummary() {
        _browserSummary.value = ""
    }

    fun runWebResearch(target: String) {
        if (target.isBlank()) return
        viewModelScope.launch {
            _researchLoading.value = true
            _researchReport.value = ""
            val snap = WebResearchEngine.inspectPublicUrl(target)
            _researchSnapshot.value = snap
            if (snap.error == null) {
                try {
                    val headerLines = snap.headers.joinToString("\n") { "${it.first}: ${it.second}" }
                    val prompt = """
Create a concise, ethical public-source research summary for:
Domain: ${snap.domain}
IPs: ${snap.resolvedIps.joinToString(", ")}
HTTP Status: ${snap.httpStatus}
Title: ${snap.pageTitle}
Meta Description: ${snap.metaDescription}
Security Header Note: ${snap.securityScoreNote}
Observed Headers:
$headerLines

Summarize what this public site appears to do, its observed security header posture, and 2 practical defensive recommendations.
                    """.trimIndent()
                    aiBrain.streamUtility(prompt, settings.value.language) { partial ->
                        _researchReport.value = partial
                    }
                    repository.logAction("Research ${snap.domain}", settings.value.language.code, "WEB_RESEARCH", "SUCCESS", "HTTP ${snap.httpStatus}")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _researchReport.value = "AI report unavailable: ${e.localizedMessage}"
                }
            }
            _researchLoading.value = false
        }
    }

    // Room CRUD helpers
    fun addMemory(category: String, key: String, value: String) {
        viewModelScope.launch {
            repository.addMemory(category, key.trim(), value.trim(), settings.value.language.code)
        }
    }

    fun updateMemory(memory: MemoryEntity) {
        viewModelScope.launch { repository.updateMemory(memory) }
    }

    fun deleteMemory(memory: MemoryEntity) {
        viewModelScope.launch { repository.deleteMemory(memory) }
    }

    fun addTask(title: String, desc: String = "", priority: String = "MEDIUM", due: String = "") {
        viewModelScope.launch { repository.addTask(title.trim(), desc.trim(), priority, due.trim()) }
    }

    fun toggleTask(task: TaskItemEntity) {
        viewModelScope.launch { repository.toggleTask(task) }
    }

    fun deleteTask(task: TaskItemEntity) {
        viewModelScope.launch { repository.deleteTask(task) }
    }

    fun addNote(title: String, content: String, category: String = "Personal") {
        viewModelScope.launch { repository.addNote(title.trim(), content.trim(), category) }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch { repository.deleteNote(note) }
    }

    fun addAlias(alias: String, name: String, phone: String) {
        viewModelScope.launch { repository.addAlias(alias.trim(), name.trim(), phone.trim()) }
    }

    fun deleteAlias(alias: ContactAliasEntity) {
        viewModelScope.launch { repository.deleteAlias(alias) }
    }

    fun addCustomCommand(trigger: String, actionType: String, target: String) {
        viewModelScope.launch { repository.addCustomCommand(trigger.trim(), actionType, target.trim()) }
    }

    fun deleteCustomCommand(cmd: CustomCommandEntity) {
        viewModelScope.launch { repository.deleteCustomCommand(cmd) }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            conversationStore.clearThreadMessages(conversationStore.getActiveThread().id)
            showBanner("Conversation history cleared.")
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
            showBanner("Automation history cleared.")
        }
    }

    fun exportAllData() {
        viewModelScope.launch {
            val json = repository.exportMemoriesAsJson()
            SystemUtils.shareText(appContext, "Bhabona Ai Data Export", json)
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            repository.wipePersonalData()
            conversationStore.clearAllThreads()
            showBanner("Local messages, memories, and logs wiped.")
        }
    }

    // Settings updates
    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { preferences.setDarkTheme(enabled) }
    fun setLanguage(lang: NexoraLanguage) = viewModelScope.launch { preferences.setLanguage(lang) }
    fun setModelChoice(choice: AiModelChoice) = viewModelScope.launch { preferences.setModelChoice(choice) }
    fun setVoicePersona(persona: VoicePersona) = viewModelScope.launch { preferences.setVoicePersona(persona) }
    fun setPreferredVoiceName(voiceName: String) = viewModelScope.launch { preferences.setPreferredVoiceName(voiceName) }
    fun setSpeechRate(rate: Float) = viewModelScope.launch { preferences.setSpeechRate(rate) }
    fun setSpeechPitch(pitch: Float) = viewModelScope.launch { preferences.setSpeechPitch(pitch) }
    fun setAutoSpeak(enabled: Boolean) = viewModelScope.launch { preferences.setAutoSpeak(enabled) }
    fun setAllowAppLaunch(enabled: Boolean) = viewModelScope.launch { preferences.setAllowAppLaunch(enabled) }
    fun setAllowSettings(enabled: Boolean) = viewModelScope.launch { preferences.setAllowSettings(enabled) }
    fun setAllowBrowser(enabled: Boolean) = viewModelScope.launch { preferences.setAllowBrowser(enabled) }
    fun setAllowTermux(enabled: Boolean) = viewModelScope.launch { preferences.setAllowTermux(enabled) }
    fun setAllowAccessibility(enabled: Boolean) = viewModelScope.launch { preferences.setAllowAccessibility(enabled) }
    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setMemoryEnabled(enabled) }
    fun setUserName(name: String) = viewModelScope.launch { preferences.setUserName(name) }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NexoraViewModel(application) as T
                }
            }
    }
}
