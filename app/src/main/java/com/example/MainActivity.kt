package com.example

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.nexora.core.CrashGuard
import com.example.nexora.core.SavedCrashReport
import com.example.nexora.core.configureAppCheck
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.ApprovalDialog
import com.example.nexora.ui.components.BhabonaDrawerContent
import com.example.nexora.ui.components.NexoraAmbientBackdrop
import com.example.nexora.ui.screens.AgentScreen
import com.example.nexora.ui.screens.AutomationHistoryScreen
import com.example.nexora.ui.screens.BrowserScreen
import com.example.nexora.ui.screens.CallingScreen
import com.example.nexora.ui.screens.ChatScreen
import com.example.nexora.ui.screens.ControlHubScreen
import com.example.nexora.ui.screens.CreativeStudioScreen
import com.example.nexora.ui.screens.CyberLabScreen
import com.example.nexora.ui.screens.DashboardScreen
import com.example.nexora.ui.screens.DeveloperStudioScreen
import com.example.nexora.ui.screens.DocumentStudioScreen
import com.example.nexora.ui.screens.MemoryScreen
import com.example.nexora.ui.screens.OnboardingScreen
import com.example.nexora.ui.screens.ProductivityScreen
import com.example.nexora.ui.screens.ProfileScreen
import com.example.nexora.ui.screens.SecurityScreen
import com.example.nexora.ui.screens.SettingsScreen
import com.example.nexora.ui.screens.SplashScreen
import com.example.nexora.ui.screens.TaskPlannerScreen
import com.example.nexora.ui.screens.TermuxScreen
import com.example.nexora.ui.screens.ToolsHubScreen
import com.example.nexora.ui.screens.VoiceAssistantScreen
import com.example.nexora.ui.screens.WebResearchScreen
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.NexoraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE any UI or Firebase calls
        configureAppCheck(this, intent)
        CrashGuard.install(this)

        runCatching { WindowCompat.setDecorFitsSystemWindows(window, false) }
        runCatching { enableEdgeToEdge() }
        runCatching {
            findViewById<View>(android.R.id.content)?.let { contentView ->
                ViewCompat.setOnApplyWindowInsetsListener(contentView) { _, insets -> insets }
            }
        }

        val initialCrash = CrashGuard.readLastCrash(this)

        setContent {
            var pendingCrash by remember { mutableStateOf(initialCrash) }
            val crash = pendingCrash
            if (crash != null) {
                NexoraTheme(darkTheme = true) {
                    CrashReportScreen(
                        report = crash,
                        onCopy = { CrashGuard.copyReport(this, crash) },
                        onContinue = {
                            CrashGuard.clearLastCrash(this)
                            pendingCrash = null
                        },
                        onResetAndRestart = {
                            CrashGuard.resetLocalAppState(this)
                            pendingCrash = null
                            recreate()
                        }
                    )
                }
            } else {
                val factory = remember(application) { NexoraViewModel.factory(application) }
                val vm: NexoraViewModel = viewModel(factory = factory)
                val settings by vm.settings.collectAsStateWithLifecycle()

                NexoraTheme(darkTheme = settings.darkTheme) {
                    NexoraAppRoot(vm = vm)
                }
            }
        }
    }
}

@Composable
private fun CrashReportScreen(
    report: SavedCrashReport,
    onCopy: () -> Unit,
    onContinue: () -> Unit,
    onResetAndRestart: () -> Unit
) {
    val sem = LocalNexoraColors.current
    NexoraAmbientBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Bhabona Ai Safe Recovery",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "আগের বার অ্যাপটি বন্ধ হয়ে গিয়েছিল। নিচের রিপোর্টটি কপি করে শেয়ার করতে পারেন অথবা সরাসরি আবার চেষ্টা করুন।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = report.summary,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    if (report.timestamp.isNotBlank()) {
                        Text(
                            text = report.timestamp,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                SelectionContainer {
                    Text(
                        text = report.fullTrace,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("crash_copy_button")
                ) {
                    Text("Copy Report")
                }
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("crash_continue_button")
                ) {
                    Text("Open App")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onResetAndRestart,
                colors = ButtonDefaults.buttonColors(containerColor = sem.danger),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("crash_reset_button")
            ) {
                Text("Reset Saved Cache & Retry")
            }
        }
    }
}

private data class BottomNavDest(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

private val mainDestinations = listOf(
    BottomNavDest("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavDest("chat", "Chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    BottomNavDest("agent", "Agent", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    BottomNavDest("tools", "Tools", Icons.Rounded.GridView, Icons.Outlined.GridView),
    BottomNavDest("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

@Composable
private fun NexoraAppRoot(vm: NexoraViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val memories by vm.memories.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val aliases by vm.aliases.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val customCommands by vm.customCommands.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val voiceState by vm.voiceState.collectAsStateWithLifecycle()
    val pendingApproval by vm.pendingApproval.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val pendingNav by vm.pendingNavigation.collectAsStateWithLifecycle()
    val pendingBrowserQuery by vm.pendingBrowserQuery.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }

    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    if (!settings.onboardingDone) {
        OnboardingScreen(
            onComplete = { lang, name ->
                vm.completeOnboarding(lang, name)
            }
        )
        return
    }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"
    val showBottomBar = mainDestinations.any { it.route == currentRoute }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusBanner()
        }
    }

    LaunchedEffect(pendingNav) {
        if (!pendingNav.isNullOrBlank()) {
            val target = vm.consumeNavigation() ?: return@LaunchedEffect
            navController.navigate(target) {
                launchSingleTop = true
            }
        }
    }

    val sem = LocalNexoraColors.current
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val openMenu: () -> Unit = {
        drawerScope.launch { drawerState.open() }
    }
    val navigateFromDrawer: (String) -> Unit = { route ->
        drawerScope.launch { drawerState.close() }
        if (mainDestinations.any { it.route == route }) {
            navController.navigate(route) {
                popUpTo("home") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showBottomBar,
        drawerContent = {
            BhabonaDrawerContent(
                currentRoute = currentRoute,
                userName = settings.userName,
                modelName = settings.modelChoice.displayName,
                darkTheme = settings.darkTheme,
                isOnline = telemetry.isOnline,
                onToggleTheme = { vm.setDarkTheme(!settings.darkTheme) },
                onSelectRoute = navigateFromDrawer,
                onClose = { drawerScope.launch { drawerState.close() } }
            )
        }
    ) {
        NexoraAmbientBackdrop(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    Column {
                        androidx.compose.material3.HorizontalDivider(
                            thickness = 1.dp,
                            color = sem.glassBorder
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            tonalElevation = 0.dp
                        ) {
                            mainDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo("home") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1, softWrap = false) },
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = "home"
                ) {
                    composable("home") {
                        DashboardScreen(
                            vm = vm,
                            messages = messages,
                            aiState = aiState,
                            onOpenMenu = openMenu,
                            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                        )
                    }
                    composable("chat") {
                        ChatScreen(
                            vm = vm,
                            aiState = aiState,
                            onOpenMenu = openMenu
                        )
                    }
                    composable("agent") {
                        AgentScreen(
                            vm = vm,
                            tasks = tasks,
                            logs = logs,
                            onOpenMenu = openMenu,
                            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                        )
                    }
                    composable("tools") {
                        ToolsHubScreen(
                            onOpenMenu = openMenu,
                            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                        )
                    }
                    composable("profile") {
                        ProfileScreen(
                            vm = vm,
                            onOpenMenu = openMenu,
                            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                        )
                    }
                    composable("creative") {
                        CreativeStudioScreen(vm = vm, onBack = { navController.popBackStack() })
                    }
                    composable("documents") {
                        DocumentStudioScreen(vm = vm, onBack = { navController.popBackStack() })
                    }
                    composable("developer") {
                        DeveloperStudioScreen(vm = vm, onBack = { navController.popBackStack() })
                    }
                    composable("cyber") {
                        CyberLabScreen(vm = vm, onBack = { navController.popBackStack() })
                    }
                    composable("voice") {
                        VoiceAssistantScreen(
                            vm = vm,
                            voiceState = voiceState,
                            settings = settings,
                            messages = messages
                        )
                    }
                    composable("control") {
                        ControlHubScreen(
                            vm = vm,
                            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                        )
                    }
                    composable("memory") {
                        MemoryScreen(vm = vm, memories = memories)
                    }
                    composable("security") {
                        SecurityScreen(vm = vm, settings = settings)
                    }
                    composable("calling") {
                        CallingScreen(
                            vm = vm,
                            aliases = aliases,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("browser") {
                        val initialUrl = remember(pendingBrowserQuery) { vm.consumeBrowserQuery() }
                        BrowserScreen(
                            vm = vm,
                            initialUrl = initialUrl,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("productivity") {
                        ProductivityScreen(
                            vm = vm,
                            tasks = tasks,
                            notes = notes,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("termux") {
                        TermuxScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("research") {
                        WebResearchScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("tasks") {
                        TaskPlannerScreen(
                            vm = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("history") {
                        AutomationHistoryScreen(
                            vm = vm,
                            logs = logs,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            vm = vm,
                            settings = settings,
                            customCommands = customCommands,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
    }

    pendingApproval?.let { approval ->
        ApprovalDialog(
            approval = approval,
            onApprove = { vm.approvePendingAction() },
            onCancel = { vm.dismissPendingApproval() }
        )
    }
}
