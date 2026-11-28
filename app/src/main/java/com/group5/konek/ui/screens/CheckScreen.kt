package com.group5.konek.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.HotColdTracker
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.ui.CheckState
import com.group5.konek.ui.components.KonekEaseOut
import com.group5.konek.ui.components.isReducedMotionEnabled
import com.group5.konek.ui.screens.check.CheckCheckingContent
import com.group5.konek.ui.screens.check.CheckErrorContent
import com.group5.konek.ui.screens.check.CheckIdleContent
import com.group5.konek.ui.screens.check.CheckNoConnectionContent
import com.group5.konek.ui.screens.check.CheckNoInternetContent
import com.group5.konek.ui.screens.check.CheckResultContent
import com.group5.konek.ui.screens.check.CheckSwitchedContent
import com.group5.konek.ui.screens.check.SaveSpotBottomSheet
import com.group5.konek.ui.theme.KonekTheme

/**
 * Primary Check screen rendering the complete finite state machine in the "Signal field" system:
 * Idle (one Koni hero, 5-tile activity picker, thumb-zone primary action, inline offline panel),
 * Checking (Koni + a single 10-bar probe group), Result (full-bleed verdict field, every-activity
 * list, explained metrics), the NoInternet / NoConnection / Switched / Error recovery template,
 * and the Save Spot sheet. State content lives in `ui/screens/check/`.
 *
 * @param lastCheckEpochMs epoch of the check shown in Result, used for the shared result text.
 */
@Composable
fun CheckScreen(
    checkState: CheckState,
    snapshot: NetworkSnapshot,
    selectedActivity: ActivityType,
    isSaveSheetVisible: Boolean,
    existingBuildings: List<String>,
    defaultBuilding: String,
    onSelectActivity: (ActivityType) -> Unit,
    onStartCheck: () -> Unit,
    onCancelCheck: () -> Unit,
    onBackToIdle: () -> Unit,
    onOpenSaveSheet: () -> Unit,
    onDismissSaveSheet: () -> Unit,
    onSaveSpot: (buildingName: String, spotName: String) -> Unit,
    onOpenHotAndCold: () -> Unit,
    onOpenDetails: () -> Unit,
    onViewSwitchLog: () -> Unit,
    modifier: Modifier = Modifier,
    lastCheckEpochMs: Long? = null
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val liveSignalLevel = remember(snapshot.activeSignalDbm) {
        snapshot.activeSignalDbm?.let { dbm ->
            val clamped = dbm.coerceIn(HotColdTracker.MIN_DBM, HotColdTracker.MAX_DBM)
            ((clamped - HotColdTracker.MIN_DBM) / 60f * 100f).coerceIn(0f, 100f)
        } ?: 65f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KonekTheme.colors.background)
    ) {
        AnimatedContent(
            targetState = checkState,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(140)) togetherWith fadeOut(tween(100))
                } else {
                    (fadeIn(tween(220, easing = KonekEaseOut)) +
                        scaleIn(initialScale = 0.98f, animationSpec = tween(220, easing = KonekEaseOut))) togetherWith
                        (fadeOut(tween(140)) + scaleOut(targetScale = 0.99f, animationSpec = tween(140)))
                }
            },
            contentKey = { state -> state::class },
            label = "checkStateTransition"
        ) { targetState ->
            when (targetState) {
                is CheckState.Idle -> CheckIdleContent(
                    snapshot = snapshot,
                    selectedActivity = selectedActivity,
                    signalLevel = liveSignalLevel,
                    onSelectActivity = onSelectActivity,
                    onStartCheck = onStartCheck,
                    onOpenDetails = onOpenDetails
                )

                is CheckState.Checking -> CheckCheckingContent(
                    snapshot = snapshot,
                    selectedActivity = selectedActivity,
                    completedRequests = targetState.completedRequests,
                    lastRttMs = targetState.lastRttMs,
                    rttHistory = targetState.rttHistory,
                    signalLevel = liveSignalLevel,
                    onCancelCheck = onCancelCheck,
                    onOpenDetails = onOpenDetails
                )

                is CheckState.Result -> CheckResultContent(
                    evaluation = targetState.evaluation,
                    lastCheckEpochMs = lastCheckEpochMs,
                    signalLevel = liveSignalLevel,
                    onBack = onBackToIdle,
                    onOpenSaveSheet = onOpenSaveSheet,
                    onOpenHotAndCold = onOpenHotAndCold,
                    onCheckAgain = onStartCheck
                )

                is CheckState.NoInternet -> CheckNoInternetContent(
                    snapshot = snapshot,
                    transport = targetState.transport,
                    onOpenDetails = onOpenDetails,
                    onCheckAgain = onStartCheck
                )

                is CheckState.NoConnection -> CheckNoConnectionContent(
                    snapshot = snapshot,
                    reason = targetState.reason,
                    onOpenDetails = onOpenDetails,
                    onCheckAgain = onStartCheck
                )

                is CheckState.Switched -> CheckSwitchedContent(
                    snapshot = snapshot,
                    state = targetState,
                    onOpenDetails = onOpenDetails,
                    onCheckAgain = onStartCheck,
                    onViewSwitchLog = onViewSwitchLog
                )

                is CheckState.Error -> CheckErrorContent(
                    snapshot = snapshot,
                    message = targetState.message,
                    onOpenDetails = onOpenDetails,
                    onCheckAgain = onStartCheck,
                    onBack = onBackToIdle
                )
            }
        }

        val currentResult = checkState as? CheckState.Result
        if (currentResult != null && isSaveSheetVisible) {
            SaveSpotBottomSheet(
                evaluation = currentResult.evaluation,
                existingBuildings = existingBuildings,
                defaultBuilding = defaultBuilding,
                onDismiss = onDismissSaveSheet,
                onSave = onSaveSpot
            )
        }
    }
}

/** Returns the representative Material icon for each student [ActivityType]. */
fun ActivityType.icon(): ImageVector = when (this) {
    ActivityType.MESSAGING -> Icons.Rounded.ChatBubbleOutline
    ActivityType.ONLINE_QUIZ -> Icons.AutoMirrored.Rounded.Assignment
    ActivityType.VIDEO_CALL -> Icons.Rounded.Videocam
    ActivityType.MOBILE_GAMES -> Icons.Rounded.SportsEsports
    ActivityType.SUBMIT_FILE -> Icons.Rounded.UploadFile
}
