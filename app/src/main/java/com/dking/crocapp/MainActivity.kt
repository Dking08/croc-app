package com.dking.crocapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.dking.crocapp.ui.util.LocalPagerSwipeLock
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

    val tabsRoute = "tabs"
    val showBottomBar = currentRoute == null || currentRoute == tabsRoute
    val isTv = rememberIsTvDevice()
    var tvSelectedPage by rememberSaveable { mutableIntStateOf(1) }
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { CrocDestination.bottomNavItems.size })
    val activeTabPage = if (isTv) tvSelectedPage else pagerState.currentPage
    val pagerSwipeLockKeys = remember { mutableStateMapOf<Any, Boolean>() }
    val onPagerSwipeLock: (Any, Boolean) -> Unit = remember {
        { key, locked ->
            if (locked) pagerSwipeLockKeys[key] = true else pagerSwipeLockKeys.remove(key)
        }
    }

    val sendViewModel: SendViewModel = viewModel()
    val receiveViewModel: ReceiveViewModel = viewModel()
    val quickViewModel: QuickViewModel = viewModel()

    val selectTab: (Int, Boolean) -> Unit = { targetPage, animate ->
        if (isTv) {
            tvSelectedPage = targetPage
        } else {
            retryScope.launch {
                if (animate) {
                    pagerState.animateScrollToPage(
                        page = targetPage,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 400f)
                    )
                } else {
                    pagerState.scrollToPage(targetPage)
                }
            }
        }
    }

    BackHandler(enabled = currentRoute == tabsRoute && activeTabPage != 1) {
        selectTab(1, true)
    }

    var handledSharedContent by rememberSaveable { mutableStateOf(false) }
    if (sharedContent !is SharedContent.None && !handledSharedContent) {
        handledSharedContent = true
        when (sharedContent) {
            is SharedContent.Files -> {
                sendViewModel.addFiles(sharedContent.uris)
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    selectTab(0, false)
                }
            }
            is SharedContent.Text -> {
                sendViewModel.setSharedText(sharedContent.text)
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    selectTab(0, false)
                }
            }
            is SharedContent.ReceiveCode -> {
                // croc:// deep link: fill the code and (if the croc binary is ready)
                // start receiving, mirroring the QR-scan flow.
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    receiveViewModel.setCodeFromQr(sharedContent.code)
                    selectTab(2, false)
                    if (binaryManager.isBinaryReady()) receiveViewModel.startReceive()
                }
            }
            else -> {}
        }
    }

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
        val targetIndex = CrocDestination.bottomNavItems.indexOfFirst { it.route == route }
        if (targetIndex >= 0) {
            if (currentRoute != tabsRoute) {
                navController.popBackStack(tabsRoute, inclusive = false)
            }
            selectTab(targetIndex, true)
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
                startDestination = tabsRoute,
                modifier = if (isTv) Modifier.widthIn(max = 980.dp).fillMaxSize() else Modifier.fillMaxSize(),
                enterTransition = {
                    if (isTv) {
                        fadeIn(animationSpec = tween(140))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { it / 3 },
                            animationSpec = spring(
                                dampingRatio = 0.88f,
                                stiffness = 380f
                            )
                        ) + scaleIn(
                            initialScale = 0.95f,
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeIn(
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        )
                    }
                },
                exitTransition = {
                    if (isTv) {
                        fadeOut(animationSpec = tween(120))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { -it / 6 },
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        ) + scaleOut(
                            targetScale = 0.94f,
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        ) + fadeOut(
                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                        )
                    }
                },
                popEnterTransition = {
                    if (isTv) {
                        fadeIn(animationSpec = tween(140))
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 6 },
                            animationSpec = spring(
                                dampingRatio = 0.88f,
                                stiffness = 380f
                            )
                        ) + scaleIn(
                            initialScale = 0.94f,
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        ) + fadeIn(
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        )
                    }
                },
                popExitTransition = {
                    if (isTv) {
                        fadeOut(animationSpec = tween(120))
                    } else {
                        slideOutHorizontally(
                            targetOffsetX = { it / 3 },
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        ) + scaleOut(
                            targetScale = 0.95f,
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        ) + fadeOut(
                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                        )
                    }
                }
            ) {
                composable(tabsRoute) {
                    val renderTabPage: @Composable (Int) -> Unit = { page ->
                        when (page) {
                            0 -> SendScreen(
                                viewModel = sendViewModel,
                                onNavigateToHistory = {
                                    navigateToSecondary(CrocDestination.History.route)
                                },
                                onNavigateToSettings = {
                                    navigateToSecondary(CrocDestination.Settings.route)
                                }
                            )
                            1 -> QuickScreen(
                                viewModel = quickViewModel,
                                onOpenScanner = {
                                    navigateToSecondary("scanner_quick")
                                },
                                onNavigateToSettings = {
                                    navigateToSecondary(CrocDestination.Settings.route)
                                },
                                onNavigateToGuide = {
                                    navigateToSecondary(CrocDestination.Guide.route)
                                }
                            )
                            else -> ReceiveScreen(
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
                    }

                    if (isTv) {
                        // Android TV uses left NavigationRail; avoid HorizontalPager so off-screen
                        // pages never stay in the 2D D-pad focus tree or trigger BringIntoView jumps.
                        AnimatedContent(
                            targetState = tvSelectedPage,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(120))
                            },
                            label = "tvTabContent",
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            renderTabPage(page)
                        }
                    } else {
                        CompositionLocalProvider(LocalPagerSwipeLock provides onPagerSwipeLock) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 2,
                                userScrollEnabled = pagerSwipeLockKeys.isEmpty(),
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                renderTabPage(page)
                            }
                        }
                    }
                }
                composable(CrocDestination.History.route) {
                    HistoryScreen(
                        onCodeSelected = { code ->
                            receiveViewModel.setCodeFromQr(code)
                            navController.popBackStack(tabsRoute, inclusive = false)
                            selectTab(2, true)
                        },
                        onNavigateBack = {
                            navController.popBackStack(tabsRoute, inclusive = false)
                        }
                    )
                }
                composable(CrocDestination.Settings.route) {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onNavigateBack = {
                            navController.popBackStack(tabsRoute, inclusive = false)
                        }
                    )
                }
                composable(CrocDestination.Guide.route) {
                    GuideScreen(
                        onNavigateBack = {
                            navController.popBackStack(tabsRoute, inclusive = false)
                        }
                    )
                }
                composable("scanner") {
                    QrScannerScreen(
                        onCodeScanned = { code ->
                            receiveViewModel.setCodeFromQr(code)
                            receiveViewModel.startReceive()
                            navController.popBackStack(tabsRoute, inclusive = false)
                            selectTab(2, true)
                        },
                        onNavigateBack = {
                            navController.popBackStack(tabsRoute, inclusive = false)
                        }
                    )
                }
                composable("scanner_quick") {
                    QrScannerScreen(
                        onCodeScanned = { code ->
                            quickViewModel.startReceiveFromQr(code)
                            navController.popBackStack(tabsRoute, inclusive = false)
                            selectTab(1, true)
                        },
                        onNavigateBack = {
                            navController.popBackStack(tabsRoute, inclusive = false)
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
                    CrocDestination.bottomNavItems.forEachIndexed { index, destination ->
                        val selected = currentRoute == tabsRoute && activeTabPage == index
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
                        CrocDestination.bottomNavItems.forEachIndexed { index, destination ->
                            val selected = (currentRoute == null || currentRoute == tabsRoute) && activeTabPage == index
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
