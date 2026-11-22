package com.group5.konek

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.group5.konek.ui.CheckState
import com.group5.konek.ui.KonekViewModel
import com.group5.konek.ui.screens.CheckScreen
import com.group5.konek.ui.screens.DetailsScreen
import com.group5.konek.ui.screens.HotAndColdScreen
import com.group5.konek.ui.screens.MySpotsScreen
import com.group5.konek.ui.screens.OnboardingScreen
import com.group5.konek.ui.screens.SwitchLogScreen
import com.group5.konek.ui.theme.KonekActiveNavOrange
import com.group5.konek.ui.theme.KonekBackground
import com.group5.konek.ui.theme.KonekBorder
import com.group5.konek.ui.theme.KonekSurface
import com.group5.konek.ui.theme.KonekTextMuted
import com.group5.konek.ui.theme.KonekTheme

private enum class MainTab(val label: String, val icon: ImageVector) {
    CHECK("Check", Icons.Rounded.Wifi),
    MY_SPOTS("My Spots", Icons.Outlined.LocationOn),
    DETAILS("Details", Icons.Rounded.SignalCellularAlt)
}

/**
 * Single-activity Compose entry point hosting Konek's Onboarding, Check FSM, My Spots,
 * Connection Details, Switch Log, and zero-data Hot and Cold mode.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.WHITE,
                AndroidColor.WHITE
            )
        )
        setContent {
            KonekTheme {
                KonekApp()
            }
        }
    }
}

@Composable
fun KonekApp(
    viewModel: KonekViewModel = viewModel()
) {
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val checkState by viewModel.checkState.collectAsStateWithLifecycle()
    val selectedActivity by viewModel.selectedActivity.collectAsStateWithLifecycle()
    val snapshot by viewModel.currentSnapshot.collectAsStateWithLifecycle()
    val hasLocationPermission by viewModel.hasLocationPermission.collectAsStateWithLifecycle()
    val hasPhonePermission by viewModel.hasPhonePermission.collectAsStateWithLifecycle()
    val lastMetrics by viewModel.lastMetrics.collectAsStateWithLifecycle()
    val lastCheckLabel by viewModel.lastCheckLabel.collectAsStateWithLifecycle()
    val isSaveSheetVisible by viewModel.isSaveSheetVisible.collectAsStateWithLifecycle()
    val saveConfirmationMessage by viewModel.saveConfirmationMessage.collectAsStateWithLifecycle()

    val buildingsWithCounts by viewModel.buildingsWithCounts.collectAsStateWithLifecycle()
    val activeBuilding by viewModel.activeBuilding.collectAsStateWithLifecycle()
    val rankingActivity by viewModel.rankingActivity.collectAsStateWithLifecycle()
    val rankedSpots by viewModel.rankedSpots.collectAsStateWithLifecycle()
    val roomAdviceList by viewModel.roomAdviceList.collectAsStateWithLifecycle()
    val switchLogs by viewModel.switchLogs.collectAsStateWithLifecycle()
    val todaySwitchCount by viewModel.todaySwitchCount.collectAsStateWithLifecycle()

    val hotColdState by viewModel.hotColdState.collectAsStateWithLifecycle()
    val showHotColdSavePrompt by viewModel.showHotColdSavePrompt.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.CHECK) }
    var isSwitchLogOpen by rememberSaveable { mutableStateOf(false) }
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

    val openHotAndCold = {
        viewModel.startHotAndCold()
        isHotColdOpen = true
    }

    val closeHotAndCold = {
        viewModel.stopHotAndCold()
        isHotColdOpen = false
    }

    if (!onboardingCompleted) {
        OnboardingScreen(
            onFinishOnboarding = { viewModel.completeOnboarding() },
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    if (isHotColdOpen) {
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
                currentTab = MainTab.CHECK
                viewModel.startCheck(autoOpenSaveAfterCheck = true)
            },
            onKeepLooking = { viewModel.dismissHotColdSavePrompt() },
            onStop = closeHotAndCold,
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    BackHandler(enabled = isSwitchLogOpen || (currentTab == MainTab.CHECK && checkState !is CheckState.Idle)) {
        when {
            isSwitchLogOpen -> isSwitchLogOpen = false
            currentTab == MainTab.CHECK && checkState is CheckState.Checking -> viewModel.cancelCheck()
            currentTab == MainTab.CHECK && checkState !is CheckState.Idle -> viewModel.resetCheckToIdle()
        }
    }

    Scaffold(
        containerColor = KonekBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            KonekBottomBar(
                selectedTab = if (isSwitchLogOpen) MainTab.DETAILS else currentTab,
                onSelectTab = { tab ->
                    isSwitchLogOpen = false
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
            if (isSwitchLogOpen) {
                SwitchLogScreen(
                    logs = switchLogs,
                    onBack = { isSwitchLogOpen = false }
                )
            } else {
                when (currentTab) {
                    MainTab.CHECK -> {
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
                                currentTab = MainTab.MY_SPOTS
                            },
                            onOpenHotAndCold = openHotAndCold,
                            onOpenDetails = {
                                isSwitchLogOpen = false
                                currentTab = MainTab.DETAILS
                            },
                            onViewSwitchLog = {
                                currentTab = MainTab.DETAILS
                                isSwitchLogOpen = true
                            }
                        )
                    }

                    MainTab.MY_SPOTS -> {
                        MySpotsScreen(
                            buildingsWithCounts = buildingsWithCounts,
                            selectedBuilding = activeBuilding,
                            selectedActivity = rankingActivity,
                            rankedSpots = rankedSpots,
                            roomAdviceList = roomAdviceList,
                            onSelectBuilding = { viewModel.selectBuilding(it) },
                            onSelectActivity = { viewModel.selectRankingActivity(it) },
                            onOpenHotAndCold = openHotAndCold,
                            onRunCheck = {
                                isSwitchLogOpen = false
                                currentTab = MainTab.CHECK
                                viewModel.startCheck()
                            },
                            onDeleteSpot = { viewModel.deleteSpot(it) }
                        )
                    }

                    MainTab.DETAILS -> {
                        DetailsScreen(
                            snapshot = snapshot,
                            hasLocationPermission = hasLocationPermission,
                            hasPhonePermission = hasPhonePermission,
                            lastMetrics = lastMetrics,
                            lastCheckLabel = lastCheckLabel,
                            todaySwitchCount = todaySwitchCount,
                            onPermissionsUpdated = { viewModel.refreshLiveSnapshot() },
                            onRunCheck = {
                                isSwitchLogOpen = false
                                currentTab = MainTab.CHECK
                                viewModel.startCheck()
                            },
                            onOpenSwitchLog = { isSwitchLogOpen = true },
                            onReplayOnboarding = { viewModel.replayOnboarding() },
                            onClearAllSpots = { viewModel.clearAllSpots() },
                            onClearAllSwitchLogs = { viewModel.clearAllSwitchLogs() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KonekBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        color = KonekSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = KonekBorder, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val tint = if (isSelected) KonekActiveNavOrange else KonekTextMuted
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelectTab(tab)
                            }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tint
                            )
                        )
                    }
                }
            }
        }
    }
}
