package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.nexora.core.configureAppCheck
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.ApprovalDialog
import com.example.nexora.ui.components.NexoraAmbientBackdrop
import com.example.nexora.ui.screens.AutomationHistoryScreen
import com.example.nexora.ui.screens.BrowserScreen
import com.example.nexora.ui.screens.CallingScreen
import com.example.nexora.ui.screens.ControlHubScreen
import com.example.nexora.ui.screens.DashboardScreen
import com.example.nexora.ui.screens.MemoryScreen
import com.example.nexora.ui.screens.OnboardingScreen
import com.example.nexora.ui.screens.ProductivityScreen
import com.example.nexora.ui.screens.SecurityScreen
import com.example.nexora.ui.screens.SettingsScreen
import com.example.nexora.ui.screens.SplashScreen
import com.example.nexora.ui.screens.TaskPlannerScreen
import com.example.nexora.ui.screens.TermuxScreen
import com.example.nexora.ui.screens.VoiceAssistantScreen
import com.example.nexora.ui.screens.WebResearchScreen
import com.example.ui.theme.LocalNexoraColors
import com.example.ui.theme.NexoraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE any UI or Firebase calls
        configureAppCheck(this, intent)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()

        setContent {
            val vm: NexoraViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()

            NexoraTheme(darkTheme = settings.darkTheme) {
                NexoraAppRoot(vm = vm)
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
    BottomNavDest("home", "Assistant", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    BottomNavDest("voice", "Voice", Icons.Rounded.Mic, Icons.Outlined.Mic),
    BottomNavDest("control", "Control", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    BottomNavDest("memory", "Memory", Icons.Rounded.Psychology, Icons.Outlined.Psychology),
    BottomNavDest("security", "Security", Icons.Rounded.Security, Icons.Outlined.Security)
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

    NexoraAmbientBackdrop(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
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
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = sem.cyan,
                                    selectedTextColor = sem.cyan,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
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
                            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                        )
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

    pendingApproval?.let { approval ->
        ApprovalDialog(
            approval = approval,
            onApprove = { vm.approvePendingAction() },
            onCancel = { vm.dismissPendingApproval() }
        )
    }
}
