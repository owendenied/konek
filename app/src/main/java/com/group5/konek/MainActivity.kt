package com.group5.konek

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.group5.konek.domain.TrialState
import com.group5.konek.ui.CheckState
import com.group5.konek.ui.KonekViewModel
import com.group5.konek.ui.LaunchRequests
import com.group5.konek.ui.components.KonekEaseOut
import com.group5.konek.ui.components.isReducedMotionEnabled
import com.group5.konek.ui.screens.CheckScreen
import com.group5.konek.ui.screens.DetailsScreen
import com.group5.konek.ui.screens.HistoryScreen
import com.group5.konek.ui.screens.HotAndColdScreen
import com.group5.konek.ui.screens.LaunchSplashScreen
import com.group5.konek.ui.screens.MySpotsScreen
import com.group5.konek.ui.screens.OnboardingScreen
import com.group5.konek.ui.screens.SwitchLogScreen
import com.group5.konek.ui.screens.TrialsScreen
import com.group5.konek.ui.theme.KonekShape
import com.group5.konek.ui.theme.KonekTheme

/** The four bottom-navigation destinations. */
internal enum class MainTab(val label: String, val icon: ImageVector) {
    CHECK("Check", Icons.Rounded.Wifi),
    SPOTS("Spots", Icons.Rounded.LocationOn),
    HISTORY("History", Icons.Rounded.History),
    NETWORK("Network", Icons.Rounded.SignalCellularAlt)
}

private enum class RootStage {
    SPLASH,
    ONBOARDING,
    HOT_AND_COLD,
    MAIN
}

private enum class MainDestination {
    CHECK,
    SPOTS,
    HISTORY,
    NETWORK,
    SWITCH_LOG,
    TRIALS
}

/**
 * Single-activity Compose entry point hosting Konek's Launch Splash, Onboarding, Check FSM,
 * Spots, History, Network (with the Switch Log and Test lab sub-screens), and zero-data
 * Hot and Cold mode.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Quick Settings tile / launcher shortcut start-check request (first creation only,
        // so a rotation does not start another check).
        if (savedInstanceState == null) LaunchRequests.handleIntent(intent)
        // Transparent bars in both schemes; KonekTheme flips the icon colors to match.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            KonekTheme {
                KonekApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        LaunchRequests.handleIntent(intent)
    }
}

@Composable
fun KonekApp(
    viewModel: KonekViewModel = viewModel()
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val checkState by viewModel.checkState.collectAsStateWithLifecycle()
    val selectedActivity by viewModel.selectedActivity.collectAsStateWithLifecycle()
    val snapshot by viewModel.currentSnapshot.collectAsStateWithLifecycle()
    val hasLocationPermission by viewModel.hasLocationPermission.collectAsStateWithLifecycle()
    val hasPhonePermission by viewModel.hasPhonePermission.collectAsStateWithLifecycle()
    val lastMetrics by viewModel.lastMetrics.collectAsStateWithLifecycle()
    val lastCheckLabel by viewModel.lastCheckLabel.collectAsStateWithLifecycle()
    val lastCheckEpochMs by viewModel.lastCheckEpochMs.collectAsStateWithLifecycle()
    val isSaveSheetVisible by viewModel.isSaveSheetVisible.collectAsStateWithLifecycle()
    val saveConfirmationMessage by viewModel.saveConfirmationMessage.collectAsStateWithLifecycle()

    val buildingsWithCounts by viewModel.buildingsWithCounts.collectAsStateWithLifecycle()
    val activeBuilding by viewModel.activeBuilding.collectAsStateWithLifecycle()
    val rankingActivity by viewModel.rankingActivity.collectAsStateWithLifecycle()
    val rankedSpots by viewModel.rankedSpots.collectAsStateWithLifecycle()
    val roomAdviceList by viewModel.roomAdviceList.collectAsStateWithLifecycle()
    val switchLogs by viewModel.switchLogs.collectAsStateWithLifecycle()
    val todaySwitchCount by viewModel.todaySwitchCount.collectAsStateWithLifecycle()

    val history by viewModel.history.collectAsStateWithLifecycle()
    val historySummary by viewModel.historySummary.collectAsStateWithLifecycle()
    val trialState by viewModel.trialState.collectAsStateWithLifecycle()
    val launchCheck by viewModel.launchCheckRequest.collectAsStateWithLifecycle()

    val hotColdState by viewModel.hotColdState.collectAsStateWithLifecycle()
    val showHotColdSavePrompt by viewModel.showHotColdSavePrompt.collectAsStateWithLifecycle()

    var showLaunchSplash by rememberSaveable { mutableStateOf(true) }
    var currentTab by rememberSaveable { mutableStateOf(MainTab.CHECK) }
    var isSwitchLogOpen by rememberSaveable { mutableStateOf(false) }
    var isTrialsOpen by rememberSaveable { mutableStateOf(false) }
    var isHotColdOpen by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh network snapshot whenever the user returns from system settings (e.g. Wi-Fi picker).
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLiveSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(saveConfirmationMessage) {
        val message = saveConfirmationMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSaveConfirmation()
        }
    }

    // Quick Settings tile / launcher shortcut: start a check and show the Check tab. When no
    // check was started (trial run in progress, check already running) navigation stays where
    // it is, so the Test lab screen stays open; the snackbar explains why.
    LaunchedEffect(launchCheck, onboardingCompleted, showLaunchSplash) {
        if (launchCheck && onboardingCompleted && !showLaunchSplash) {
            if (viewModel.consumeLaunchCheckRequest()) {
                currentTab = MainTab.CHECK
                if (isHotColdOpen) viewModel.stopHotAndCold()
                isHotColdOpen = false
                isSwitchLogOpen = false
                isTrialsOpen = false
            }
        }
    }

    val openHotAndCold = {
        viewModel.startHotAndCold()
        isHotColdOpen = true
    }

    val closeHotAndCold = {
        viewModel.stopHotAndCold()
        isHotColdOpen = false
    }

    val closeTrials = {
        // A finished report is dropped on close; the rows stay in History.
        if (trialState is TrialState.Done) viewModel.dismissTrialResult()
        isTrialsOpen = false
    }

    val runCheckOnCheckTab = {
        isSwitchLogOpen = false
        isTrialsOpen = false
        currentTab = MainTab.CHECK
        viewModel.startCheck()
    }

    val rootStage = when {
        showLaunchSplash -> RootStage.SPLASH
        !onboardingCompleted -> RootStage.ONBOARDING
        isHotColdOpen -> RootStage.HOT_AND_COLD
        else -> RootStage.MAIN
    }

    AnimatedContent(
        targetState = rootStage,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(140)) togetherWith fadeOut(tween(100))
            } else {
                (fadeIn(tween(220, easing = KonekEaseOut)) +
                    scaleIn(
                        initialScale = 0.98f,
                        animationSpec = tween(220, easing = KonekEaseOut)
                    )) togetherWith
                    (fadeOut(tween(180)) +
                        scaleOut(
                            targetScale = 1.03f,
                            animationSpec = tween(180)
                        ))
            }
        },
        label = "rootStageTransition"
    ) { stage ->
        when (stage) {
            RootStage.SPLASH -> {
                LaunchSplashScreen(
                    isConnectionReady = true,
                    onSplashComplete = {
                        viewModel.refreshLiveSnapshot()
                        showLaunchSplash = false
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            RootStage.ONBOARDING -> {
                OnboardingScreen(
                    onFinishOnboarding = { viewModel.completeOnboarding() },
                    modifier = Modifier.fillMaxSize()
                )
            }

            RootStage.HOT_AND_COLD -> {
                BackHandler { closeHotAndCold() }
                val sourceLabel = when {
                    snapshot.isMobileInUse -> "Mobile signal"
                    else -> "Wi-Fi signal"
                }
                HotAndColdScreen(
                    hotColdState = hotColdState,
                    hasActiveSignal = snapshot.activeSignalDbm != null,
                    signalSourceLabel = sourceLabel,
                    showSavePrompt = showHotColdSavePrompt,
                    onCheckAndSave = {
                        closeHotAndCold()
                        isSwitchLogOpen = false
                        isTrialsOpen = false
                        currentTab = MainTab.CHECK
                        viewModel.startCheck(autoOpenSaveAfterCheck = true)
                    },
                    onKeepLooking = { viewModel.dismissHotColdSavePrompt() },
                    onStop = closeHotAndCold,
                    modifier = Modifier.fillMaxSize()
                )
            }

            RootStage.MAIN -> {
                // Sub-screens close first, then an active Check result returns to idle.
                // (While trials run, TrialsScreen's own BackHandler asks before leaving.)
                BackHandler(
                    enabled = isSwitchLogOpen || isTrialsOpen ||
                        (currentTab == MainTab.CHECK && checkState !is CheckState.Idle)
                ) {
                    when {
                        isTrialsOpen -> closeTrials()
                        isSwitchLogOpen -> isSwitchLogOpen = false
                        currentTab == MainTab.CHECK && checkState is CheckState.Checking ->
                            viewModel.cancelCheck()
                        currentTab == MainTab.CHECK && checkState !is CheckState.Idle ->
                            viewModel.resetCheckToIdle()
                    }
                }

                val destination = when {
                    isTrialsOpen -> MainDestination.TRIALS
                    isSwitchLogOpen -> MainDestination.SWITCH_LOG
                    currentTab == MainTab.CHECK -> MainDestination.CHECK
                    currentTab == MainTab.SPOTS -> MainDestination.SPOTS
                    currentTab == MainTab.HISTORY -> MainDestination.HISTORY
                    else -> MainDestination.NETWORK
                }

                Scaffold(
                    containerColor = KonekTheme.colors.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { KonekSnackbarHost(snackbarHostState) },
                    bottomBar = {
                        KonekNavigationBar(
                            selectedTab = if (isSwitchLogOpen || isTrialsOpen) MainTab.NETWORK else currentTab,
                            onSelectTab = { tab ->
                                isSwitchLogOpen = false
                                if (isTrialsOpen) closeTrials()
                                currentTab = tab
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = destination,
                            transitionSpec = {
                                fadeIn(tween(160, easing = KonekEaseOut)) togetherWith
                                    fadeOut(tween(110))
                            },
                            label = "mainTabTransition"
                        ) { activeDest ->
                            when (activeDest) {
                                MainDestination.SWITCH_LOG -> {
                                    SwitchLogScreen(
                                        logs = switchLogs,
                                        onBack = { isSwitchLogOpen = false }
                                    )
                                }

                                MainDestination.TRIALS -> {
                                    TrialsScreen(
                                        trialState = trialState,
                                        onStartTrials = { count -> viewModel.startTrials(count) },
                                        onCancelTrials = { viewModel.cancelTrials() },
                                        onBack = closeTrials
                                    )
                                }

                                MainDestination.CHECK -> {
                                    CheckScreen(
                                        checkState = checkState,
                                        snapshot = snapshot,
                                        selectedActivity = selectedActivity,
                                        isSaveSheetVisible = isSaveSheetVisible,
                                        existingBuildings = buildingsWithCounts.map { it.first },
                                        defaultBuilding = activeBuilding,
                                        onSelectActivity = { viewModel.selectActivity(it) },
                                        onStartCheck = { viewModel.startCheck() },
                                        onCancelCheck = { viewModel.cancelCheck() },
                                        onBackToIdle = { viewModel.resetCheckToIdle() },
                                        onOpenSaveSheet = { viewModel.openSaveSheet() },
                                        onDismissSaveSheet = { viewModel.dismissSaveSheet() },
                                        onSaveSpot = { building, spotName ->
                                            viewModel.saveCurrentSpot(building, spotName)
                                            currentTab = MainTab.SPOTS
                                        },
                                        onOpenHotAndCold = openHotAndCold,
                                        onOpenDetails = {
                                            isSwitchLogOpen = false
                                            isTrialsOpen = false
                                            currentTab = MainTab.NETWORK
                                        },
                                        onViewSwitchLog = {
                                            currentTab = MainTab.NETWORK
                                            isSwitchLogOpen = true
                                        },
                                        lastCheckEpochMs = lastCheckEpochMs
                                    )
                                }

                                MainDestination.SPOTS -> {
                                    MySpotsScreen(
                                        buildingsWithCounts = buildingsWithCounts,
                                        selectedBuilding = activeBuilding,
                                        selectedActivity = rankingActivity,
                                        rankedSpots = rankedSpots,
                                        roomAdviceList = roomAdviceList,
                                        onSelectBuilding = { viewModel.selectBuilding(it) },
                                        onSelectActivity = { viewModel.selectRankingActivity(it) },
                                        onOpenHotAndCold = openHotAndCold,
                                        onRunCheck = runCheckOnCheckTab,
                                        onDeleteSpot = { viewModel.deleteSpot(it) }
                                    )
                                }

                                MainDestination.HISTORY -> {
                                    HistoryScreen(
                                        records = history,
                                        summary = historySummary,
                                        onRunCheck = runCheckOnCheckTab,
                                        onDeleteRecord = { viewModel.deleteHistoryRecord(it) },
                                        onClearHistory = { viewModel.clearHistory() }
                                    )
                                }

                                MainDestination.NETWORK -> {
                                    val running = trialState as? TrialState.Running
                                    DetailsScreen(
                                        snapshot = snapshot,
                                        hasLocationPermission = hasLocationPermission,
                                        hasPhonePermission = hasPhonePermission,
                                        lastMetrics = lastMetrics,
                                        lastCheckLabel = lastCheckLabel,
                                        todaySwitchCount = todaySwitchCount,
                                        onPermissionsUpdated = { viewModel.refreshLiveSnapshot() },
                                        onRunCheck = runCheckOnCheckTab,
                                        onOpenSwitchLog = { isSwitchLogOpen = true },
                                        onReplayOnboarding = { viewModel.replayOnboarding() },
                                        onClearAllSpots = { viewModel.clearAllSpots() },
                                        onClearAllSwitchLogs = { viewModel.clearAllSwitchLogs() },
                                        onOpenTrials = { isTrialsOpen = true },
                                        onClearHistory = { viewModel.clearHistory() },
                                        testLabStatus = running?.let {
                                            "Running · trial ${it.current} of ${it.total}"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Snackbars on the inverse tone so they read over any screen in light and dark. */
@Composable
private fun KonekSnackbarHost(hostState: SnackbarHostState) {
    val colors = KonekTheme.colors
    SnackbarHost(hostState = hostState) { data ->
        Snackbar(
            snackbarData = data,
            shape = KonekShape.Tile,
            containerColor = colors.inverse,
            contentColor = colors.onInverse,
            actionColor = colors.primary,
            dismissActionContentColor = colors.onInverse
        )
    }
}

/**
 * Material 3 bottom navigation: Check, Spots, History, Network. Labels always shown; a haptic
 * tick when the tab changes. Window insets for the gesture/nav bar are handled by NavigationBar.
 */
@Composable
internal fun KonekNavigationBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KonekTheme.colors
    val haptics = LocalHapticFeedback.current
    NavigationBar(
        modifier = modifier,
        containerColor = colors.surface,
        contentColor = colors.ink,
        tonalElevation = 0.dp
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(tab)
                },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.onPrimaryField,
                    selectedTextColor = colors.ink,
                    indicatorColor = colors.primaryField,
                    unselectedIconColor = colors.muted,
                    unselectedTextColor = colors.muted
                )
            )
        }
    }
}
