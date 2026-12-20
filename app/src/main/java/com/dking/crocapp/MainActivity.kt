package com.dking.crocapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dking.crocapp.data.preferences.UserPreferencesRepository
import com.dking.crocapp.croc.BinarySetupPhase
import com.dking.crocapp.croc.CrocBinaryManager
import com.dking.crocapp.ui.guide.GuideScreen
import com.dking.crocapp.ui.history.HistoryScreen
import com.dking.crocapp.ui.navigation.CrocDestination
import com.dking.crocapp.ui.quick.QuickScreen
import com.dking.crocapp.ui.quick.QuickViewModel
import com.dking.crocapp.ui.receive.ReceiveScreen
import com.dking.crocapp.ui.receive.ReceiveViewModel
import com.dking.crocapp.ui.scanner.QrScannerScreen
import com.dking.crocapp.ui.send.SendScreen
import com.dking.crocapp.ui.send.SendViewModel
import com.dking.crocapp.ui.setup.CrocBinarySetupScreen
import com.dking.crocapp.ui.settings.SettingsScreen
import com.dking.crocapp.ui.settings.SettingsViewModel
import com.dking.crocapp.ui.theme.CrocTheme
import com.dking.crocapp.ui.util.LocalHasCamera
import com.dking.crocapp.ui.util.LocalIsTvDevice
import com.dking.crocapp.ui.util.hasCameraHardware
import com.dking.crocapp.ui.util.isTvDevice
import com.dking.crocapp.ui.util.rememberIsTvDevice
import com.dking.crocapp.ui.util.tvFocusOutline
import com.dking.crocapp.util.QrCodeParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        splashScreen.setKeepOnScreenCondition { !settingsViewModel.isLoaded.value }

        val sharedContent = handleShareIntent(intent)
        val binaryManager = (application as CrocApp).binaryManager
        val isTv = isTvDevice(this)
        val hasCamera = hasCameraHardware(this)

        setContent {
            val prefs by settingsViewModel.preferences.collectAsStateWithLifecycle()

            val isDark = when (prefs.themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            CompositionLocalProvider(
                LocalIsTvDevice provides isTv,
                LocalHasCamera provides hasCamera
            ) {
                CrocTheme(
                    darkTheme = isDark,
                    amoledDark = prefs.amoledDark
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        CrocApp(
                            sharedContent = sharedContent,
                            settingsViewModel = settingsViewModel,
                            binaryManager = binaryManager
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?): SharedContent {
        if (intent == null) return SharedContent.None

        return when (intent.action) {
            Intent.ACTION_SEND -> {
                // Check for file URI first
                val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                if (uri != null) {
                    SharedContent.Files(listOf(uri))
                } else {
                    // Fallback to shared text (e.g. URLs, copied text from other apps)
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!text.isNullOrBlank()) {
                        SharedContent.Text(text)
                    } else {
                        SharedContent.None
                    }
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                if (!uris.isNullOrEmpty()) {
                    SharedContent.Files(uris)
                } else {
                    SharedContent.None
                }
            }
            Intent.ACTION_VIEW -> {
                val rawData = intent.data?.toString().orEmpty()
                val code = QrCodeParser.parseCode(rawData)
                if (code.isNotEmpty()) SharedContent.ReceiveCode(code) else SharedContent.None
            }
            else -> SharedContent.None
        }
    }
}

sealed class SharedContent {
    data object None : SharedContent()
    data class Files(val uris: List<Uri>) : SharedContent()
    data class Text(val text: String) : SharedContent()
    data class ReceiveCode(val code: String) : SharedContent()
}

@Composable
fun CrocApp(
    sharedContent: SharedContent = SharedContent.None,
    settingsViewModel: SettingsViewModel,
    binaryManager: CrocBinaryManager
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val setupState by binaryManager.setupState.collectAsStateWithLifecycle()
    val retryScope = rememberCoroutineScope()

    val bottomNavRoutes = remember { CrocDestination.bottomNavItems.map { it.route }.toSet() }
    val showBottomBar = currentRoute == null || currentRoute in bottomNavRoutes
    val isTv = rememberIsTvDevice()

    val sendViewModel: SendViewModel = viewModel()
    val receiveViewModel: ReceiveViewModel = viewModel()
    val quickViewModel: QuickViewModel = viewModel()

    var handledSharedContent by rememberSaveable { mutableStateOf(false) }
    if (sharedContent !is SharedContent.None && !handledSharedContent) {
        handledSharedContent = true
        when (sharedContent) {
            is SharedContent.Files -> {
                sendViewModel.addFiles(sharedContent.uris)
                // Navigate to Send tab so user sees shared files
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    navController.navigate(CrocDestination.Send.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
            is SharedContent.Text -> {
                sendViewModel.setSharedText(sharedContent.text)
                // Navigate to Send tab in text mode
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    navController.navigate(CrocDestination.Send.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
            is SharedContent.ReceiveCode -> {
                // croc:// deep link: fill the code and (if the croc binary is ready)
                // start receiving, mirroring the QR-scan flow.
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    receiveViewModel.setCodeFromQr(sharedContent.code)
                    navController.navigate(CrocDestination.Receive.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                    if (binaryManager.isBinaryReady()) receiveViewModel.startReceive()
                }
            }
            else -> {}
        }
    }

    // Determine tab indices for directional animations
    val tabRoutes = CrocDestination.bottomNavItems.map { it.route }

    val binaryReady = remember(setupState.phase) { binaryManager.isBinaryReady() }
    val shouldShowSetup = setupState.phase == BinarySetupPhase.Error ||
            (!binaryReady && setupState.phase != BinarySetupPhase.Ready)

    if (shouldShowSetup) {
        CrocBinarySetupScreen(
            state = setupState,
            onRetry = {
                retryScope.launch(Dispatchers.IO) {
                    binaryManager.initialize()
                }
            }
        )
        return
    }

    val navigateToTopLevel: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val navigateToSecondary: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
        Box(
            modifier = contentModifier
                .fillMaxSize()
                .then(
                    if (isTv) {
                        Modifier.padding(
                            start = if (showBottomBar) 8.dp else 32.dp,
                            end = 32.dp,
                            top = 16.dp,
                            bottom = 16.dp
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            NavHost(
                navController = navController,
                startDestination = CrocDestination.Quick.route,
                modifier = if (isTv) Modifier.widthIn(max = 980.dp).fillMaxSize() else Modifier.fillMaxSize(),
                enterTransition = {
                    if (isTv) {
                        fadeIn(animationSpec = tween(140))
                    } else {
                        val fromIndex = tabRoutes.indexOf(initialState.destination.route)
                        val toIndex = tabRoutes.indexOf(targetState.destination.route)
                        when {
                            fromIndex >= 0 && toIndex >= 0 -> {
                                // M3 Fade-Through + gentle directional parallax between main tabs
                                val direction = if (toIndex > fromIndex) 1 else -1
                                slideInHorizontally(
                                    initialOffsetX = { direction * it / 8 },
                                    animationSpec = tween(280, easing = FastOutSlowInEasing)
                                ) + scaleIn(
                                    initialScale = 0.98f,
                                    animationSpec = tween(280, easing = FastOutSlowInEasing)
                                ) + fadeIn(
                                    animationSpec = tween(240, delayMillis = 40, easing = FastOutSlowInEasing)
                                )
                            }
                            else -> {
                                // Depth-layered elevation reveal when opening Settings / History / Guide / Scanner
                                slideInHorizontally(
                                    initialOffsetX = { it / 10 },
                                    animationSpec = spring(
                                        dampingRatio = 0.9f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) + scaleIn(
                                    initialScale = 0.95f,
                                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                                ) + fadeIn(
                                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    }
                },
                exitTransition = {
                    if (isTv) {
                        fadeOut(animationSpec = tween(120))
                    } else {
                        val fromIndex = tabRoutes.indexOf(initialState.destination.route)
                        val toIndex = tabRoutes.indexOf(targetState.destination.route)
                        when {
                            fromIndex >= 0 && toIndex >= 0 -> {
                                val direction = if (toIndex > fromIndex) -1 else 1
                                slideOutHorizontally(
                                    targetOffsetX = { direction * it / 10 },
                                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                                ) + scaleOut(
                                    targetScale = 0.98f,
                                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                                ) + fadeOut(
                                    animationSpec = tween(160, easing = FastOutSlowInEasing)
                                )
                            }
                            else -> {
                                scaleOut(
                                    targetScale = 0.94f,
                                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                                ) + fadeOut(
                                    animationSpec = tween(180, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    }
                },
                popEnterTransition = {
                    if (isTv) {
                        fadeIn(animationSpec = tween(140))
                    } else {
                        scaleIn(
                            initialScale = 0.94f,
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        ) + fadeIn(
                            animationSpec = tween(220, delayMillis = 30, easing = FastOutSlowInEasing)
                        )
                    }
                },
                popExitTransition = {
                    if (isTv) {
                        fadeOut(animationSpec = tween(120))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { it / 10 },
                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                        ) + scaleOut(
                            targetScale = 0.95f,
                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                        ) + fadeOut(
                            animationSpec = tween(170, easing = FastOutSlowInEasing)
                        )
                    }
                }
            ) {
                composable(CrocDestination.Quick.route) {
                    QuickScreen(
                        viewModel = quickViewModel,
                        onOpenScanner = { onCodeScanned ->
                            navigateToSecondary("scanner_quick")
                        },
                        onNavigateToSettings = {
                            navigateToSecondary(CrocDestination.Settings.route)
                        },
                        onNavigateToGuide = {
                            navigateToSecondary(CrocDestination.Guide.route)
                        }
                    )
                }
                composable(CrocDestination.Send.route) {
                    SendScreen(
                        viewModel = sendViewModel,
                        onNavigateToHistory = {
                            navigateToSecondary(CrocDestination.History.route)
                        },
                        onNavigateToSettings = {
                            navigateToSecondary(CrocDestination.Settings.route)
                        }
                    )
                }
                composable(CrocDestination.Receive.route) {
                    ReceiveScreen(
                        viewModel = receiveViewModel,
                        onOpenScanner = {
                            navigateToSecondary("scanner")
                        },
                        onNavigateToHistory = {
                            navigateToSecondary(CrocDestination.History.route)
                        },
                        onNavigateToSettings = {
                            navigateToSecondary(CrocDestination.Settings.route)
                        }
                    )
                }
                composable(CrocDestination.History.route) {
                    HistoryScreen(
                        onCodeSelected = { code ->
                            receiveViewModel.setCodeFromQr(code)
                            navController.navigate(CrocDestination.Receive.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                            }
                        },
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }
                composable(CrocDestination.Settings.route) {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }
                composable(CrocDestination.Guide.route) {
                    GuideScreen(
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }
                composable("scanner") {
                    QrScannerScreen(
                        onCodeScanned = { code ->
                            receiveViewModel.setCodeFromQr(code)
                            receiveViewModel.startReceive()
                            navController.navigate(CrocDestination.Receive.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }
                composable("scanner_quick") {
                    QrScannerScreen(
                        onCodeScanned = { code ->
                            quickViewModel.startReceiveFromQr(code)
                            navController.navigate(CrocDestination.Quick.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateBack = {
                            navController.popBackStack()
                        }
                    )
                }
            }
        }
    }

    if (isTv) {
        Row(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(visible = showBottomBar) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    val railColors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CrocDestination.bottomNavItems.forEach { destination ->
                        val selected = currentRoute == destination.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTopLevel(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = stringResource(destination.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(destination.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = railColors,
                            modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large, focusedScale = 1.04f)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    NavigationRailItem(
                        selected = false,
                        onClick = {
                            navController.navigate(CrocDestination.History.route) {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = stringResource(R.string.nav_history)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_history),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = railColors,
                        modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large, focusedScale = 1.04f)
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = {
                            navController.navigate(CrocDestination.Guide.route) {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.guide_title)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_guide),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = railColors,
                        modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large, focusedScale = 1.04f)
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = {
                            navController.navigate(CrocDestination.Settings.route) {
                                launchSingleTop = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.nav_settings)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_settings),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = railColors,
                        modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large, focusedScale = 1.04f)
                    )
                }
            }
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { paddingValues ->
                mainContent(Modifier.padding(paddingValues))
            }
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(170, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 0.dp
                    ) {
                        CrocDestination.bottomNavItems.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(destination.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(destination.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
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
        ) { paddingValues ->
            mainContent(Modifier.padding(paddingValues))
        }
    }
}
