package com.group5.konek.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.SignalCellularOff
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.CheckEvaluation
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.HotColdTracker
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.OfflineReason
import com.group5.konek.ui.CheckState
import com.group5.konek.ui.components.KonekEaseOut
import com.group5.konek.ui.components.KonekStaggeredItem
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMiniBadge
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.components.isReducedMotionEnabled
import com.group5.konek.ui.components.konekPressScale
import com.group5.konek.ui.theme.KonekActiveNavOrange
import com.group5.konek.ui.theme.KonekBackground
import com.group5.konek.ui.theme.KonekBorder
import com.group5.konek.ui.theme.KonekCircleWarmBg
import com.group5.konek.ui.theme.KonekFairAmber
import com.group5.konek.ui.theme.KonekFairPillBg
import com.group5.konek.ui.theme.KonekGoodGreen
import com.group5.konek.ui.theme.KonekGoodPillBg
import com.group5.konek.ui.theme.KonekNavy
import com.group5.konek.ui.theme.KonekPoorCoral
import com.group5.konek.ui.theme.KonekPoorPillBg
import com.group5.konek.ui.theme.KonekPrimaryOrange
import com.group5.konek.ui.theme.KonekSoftWarmChip
import com.group5.konek.ui.theme.KonekSurface
import com.group5.konek.ui.theme.KonekTextMuted
import com.group5.konek.ui.theme.KonekTrackGrey
import com.group5.konek.ui.theme.KonekYourPickRowBg
import com.group5.konek.ui.theme.KonekYourPickText
import com.group5.konek.ui.theme.tabular
import java.util.Locale
import kotlin.math.abs

/**
 * Primary Check screen rendering the complete finite state machine:
 * Idle (activity picker + proactive 4-case offline banner), Checking (5-dot probe + live RTT sparkline),
 * Result (animated arc gauge + staggered 5 activities + tabular metrics),
 * NoInternet (Wi-Fi vs Mobile data tips), NoConnection (Airplane mode / Radios off / No signal),
 * Switched (vertical handoff), and Save Spot ModalBottomSheet.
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
    modifier: Modifier = Modifier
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
            .background(KonekBackground)
    ) {
        AnimatedContent(
            targetState = checkState,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(140)) togetherWith fadeOut(tween(100))
                } else {
                    (fadeIn(tween(220, easing = KonekEaseOut)) +
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = tween(220, easing = KonekEaseOut)
                        )) togetherWith
                        (fadeOut(tween(140)) +
                            scaleOut(
                                targetScale = 0.98f,
                                animationSpec = tween(140)
                            ))
                }
            },
            contentKey = { state -> state::class },
            label = "checkStateTransition"
        ) { targetState ->
            when (targetState) {
                is CheckState.Idle -> {
                    CheckIdleContent(
                        snapshot = snapshot,
                        selectedActivity = selectedActivity,
                        signalLevel = liveSignalLevel,
                        onSelectActivity = onSelectActivity,
                        onStartCheck = onStartCheck,
                        onOpenDetails = onOpenDetails
                    )
                }

                is CheckState.Checking -> {
                    CheckProgressContent(
                        snapshot = snapshot,
                        selectedActivity = selectedActivity,
                        completedRequests = targetState.completedRequests,
                        lastRttMs = targetState.lastRttMs,
                        rttHistory = targetState.rttHistory,
                        signalLevel = liveSignalLevel,
                        onCancelCheck = onCancelCheck,
                        onOpenDetails = onOpenDetails
                    )
                }

                is CheckState.Result -> {
                    CheckResultContent(
                        evaluation = targetState.evaluation,
                        signalLevel = liveSignalLevel,
                        onBack = onBackToIdle,
                        onOpenSaveSheet = onOpenSaveSheet,
                        onOpenHotAndCold = onOpenHotAndCold,
                        onOpenDetails = onOpenDetails,
                        onCheckAgain = onStartCheck
                    )
                }

                is CheckState.NoInternet -> {
                    CheckNoInternetContent(
                        snapshot = snapshot,
                        transport = targetState.transport,
                        onOpenDetails = onOpenDetails,
                        onCheckAgain = onStartCheck
                    )
                }

                is CheckState.NoConnection -> {
                    CheckNoConnectionContent(
                        snapshot = snapshot,
                        reason = targetState.reason,
                        onOpenDetails = onOpenDetails,
                        onCheckAgain = onStartCheck
                    )
                }

                is CheckState.Switched -> {
                    CheckSwitchedContent(
                        snapshot = snapshot,
                        state = targetState,
                        onOpenDetails = onOpenDetails,
                        onCheckAgain = onStartCheck,
                        onViewSwitchLog = onViewSwitchLog
                    )
                }

                is CheckState.Error -> {
                    CheckErrorContent(
                        snapshot = snapshot,
                        message = targetState.message,
                        onOpenDetails = onOpenDetails,
                        onCheckAgain = onStartCheck,
                        onBack = onBackToIdle
                    )
                }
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

private fun openInternetConnectivityPanel(context: Context, preferWifiSettings: Boolean = false) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(panelIntent) }.isSuccess) return
    }
    val fallbackAction = if (preferWifiSettings) {
        Settings.ACTION_WIFI_SETTINGS
    } else {
        Settings.ACTION_WIRELESS_SETTINGS
    }
    val fallbackIntent = Intent(fallbackAction).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(fallbackIntent) }
        .onFailure {
            val wifiIntent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(wifiIntent) }
        }
}

private fun openAirplaneModeSettings(context: Context) {
    val airplaneIntent = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(airplaneIntent) }
        .onFailure { openInternetConnectivityPanel(context) }
}

private fun openWifiSettings(context: Context) {
    val wifiIntent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(wifiIntent) }
        .onFailure { openInternetConnectivityPanel(context, preferWifiSettings = true) }
}

@Composable
private fun KonekBrandHeader(
    snapshot: NetworkSnapshot,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KoniMiniBadge(size = 34.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Konek",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
        }
        NetworkStatusPill(
            snapshot = snapshot,
            onClick = onOpenDetails
        )
    }
}

@Composable
private fun NetworkStatusPill(
    snapshot: NetworkSnapshot,
    textOverride: String? = null,
    onClick: (() -> Unit)? = null
) {
    val haptics = LocalHapticFeedback.current
    val icon = when {
        snapshot.offlineReason == OfflineReason.AIRPLANE_MODE -> Icons.Rounded.AirplanemodeActive
        snapshot.offlineReason == OfflineReason.NO_SIGNAL -> Icons.Rounded.SignalCellularOff
        !snapshot.isConnected || !snapshot.hasInternet ||
            snapshot.offlineReason != OfflineReason.NONE -> Icons.Rounded.WifiOff
        snapshot.isMobileInUse -> Icons.Rounded.Smartphone
        else -> Icons.Rounded.Wifi
    }
    Surface(
        onClick = {
            if (onClick != null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        },
        enabled = onClick != null,
        shape = RoundedCornerShape(22.dp),
        color = KonekSurface,
        border = BorderStroke(1.dp, KonekBorder),
        modifier = if (onClick != null) Modifier.konekPressScale(0.95f) else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KonekNavy,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = textOverride ?: snapshot.statusPillText(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KonekNavy
                ).tabular()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckIdleContent(
    snapshot: NetworkSnapshot,
    selectedActivity: ActivityType,
    signalLevel: Float,
    onSelectActivity: (ActivityType) -> Unit,
    onStartCheck: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val effectiveOfflineReason = remember(snapshot) {
        when {
            snapshot.offlineReason != OfflineReason.NONE -> snapshot.offlineReason
            !snapshot.isConnected -> OfflineReason.NO_SIGNAL
            !snapshot.hasInternet -> OfflineReason.CAPTIVE_OR_NO_INTERNET
            else -> OfflineReason.NONE
        }
    }
    val isOnlineReady = effectiveOfflineReason == OfflineReason.NONE

    val greetingText = remember(effectiveOfflineReason) {
        when (effectiveOfflineReason) {
            OfflineReason.AIRPLANE_MODE -> "Naka-Airplane Mode ka."
            OfflineReason.RADIOS_OFF -> "Naka-off ang Wi-Fi at data."
            OfflineReason.NO_SIGNAL -> "Walang signal dito ngayon."
            OfflineReason.CAPTIVE_OR_NO_INTERNET -> "Connected, pero walang internet."
            OfflineReason.NONE -> "Hi! Tara, check natin?"
        }
    }

    val auraTransition = rememberInfiniteTransition(label = "checkButtonAura")
    val auraPulse by auraTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = KonekEaseOut),
            repeatMode = RepeatMode.Restart
        ),
        label = "auraPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(
            snapshot = snapshot,
            onOpenDetails = onOpenDetails
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Adaptive Taglish speech bubble pill
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder)
        ) {
            Text(
                text = greetingText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekNavy
                ),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        KoniAvatar(
            mood = if (isOnlineReady) KoniMood.WAVE else KoniMood.NO_INTERNET,
            size = 178.dp,
            signalLevel = if (isOnlineReady) signalLevel else 0f
        )

        // Proactive compact inline offline status card with direct action button
        AnimatedVisibility(visible = !isOnlineReady) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(10.dp))
                InlineOfflineStatusCard(
                    reason = effectiveOfflineReason,
                    isWifiInUse = snapshot.isWifiInUse,
                    onActionClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        when (effectiveOfflineReason) {
                            OfflineReason.AIRPLANE_MODE -> openAirplaneModeSettings(context)
                            OfflineReason.RADIOS_OFF -> openInternetConnectivityPanel(context)
                            OfflineReason.NO_SIGNAL -> openInternetConnectivityPanel(context)
                            OfflineReason.CAPTIVE_OR_NO_INTERNET -> {
                                if (snapshot.isWifiInUse) {
                                    openWifiSettings(context)
                                } else {
                                    openInternetConnectivityPanel(context)
                                }
                            }
                            OfflineReason.NONE -> Unit
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "What do you want to do?",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = KonekNavy
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActivityType.entries.forEach { activity ->
                val isSelected = activity == selectedActivity
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectActivity(activity)
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = if (isSelected) KonekNavy else KonekSurface,
                    border = if (isSelected) null else BorderStroke(1.dp, KonekBorder),
                    modifier = Modifier.konekPressScale(0.95f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = activity.icon(),
                            contentDescription = null,
                            tint = if (isSelected) KonekPrimaryOrange else KonekTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = activity.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) KonekSurface else KonekNavy
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Large circular orange Check CTA button with living outer aura ring when online & ready
        Box(
            modifier = Modifier.size(196.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isOnlineReady && !reducedMotion) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseRadius = 83.dp.toPx()
                    val expandedRadius = baseRadius + (15.dp.toPx() * auraPulse)
                    val ringAlpha = (1f - auraPulse) * 0.28f
                    drawCircle(
                        color = KonekPrimaryOrange.copy(alpha = ringAlpha),
                        radius = expandedRadius,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStartCheck()
                },
                shape = CircleShape,
                color = KonekPrimaryOrange,
                modifier = Modifier
                    .size(166.dp)
                    .konekPressScale(0.93f)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = KonekPrimaryOrange.copy(alpha = 0.35f),
                        spotColor = KonekPrimaryOrange.copy(alpha = 0.35f)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Check",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KonekNavy
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = selectedActivity.buttonSubtext,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = KonekNavy
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "About 5 seconds, uses less than 20 KB",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                color = KonekTextMuted
            ).tabular(),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun InlineOfflineStatusCard(
    reason: OfflineReason,
    isWifiInUse: Boolean,
    onActionClick: () -> Unit
) {
    val (title, subtitle, buttonLabel, icon) = when (reason) {
        OfflineReason.AIRPLANE_MODE -> Quadruple(
            "Airplane mode is on",
            "Turn it off to reconnect Wi-Fi or mobile data.",
            "Airplane mode settings",
            Icons.Rounded.AirplanemodeActive
        )
        OfflineReason.RADIOS_OFF -> Quadruple(
            "Wi-Fi and mobile data are off",
            "Switch one on to check your connection.",
            "Open Internet panel",
            Icons.Rounded.WifiOff
        )
        OfflineReason.NO_SIGNAL -> Quadruple(
            "No router or cell tower in range",
            "Move closer to signal or switch networks.",
            "Open Internet panel",
            Icons.Rounded.SignalCellularOff
        )
        OfflineReason.CAPTIVE_OR_NO_INTERNET -> Quadruple(
            "No internet access",
            if (isWifiInUse) "This Wi-Fi may need a login page." else "Check your mobile data promo or switch to Wi-Fi.",
            if (isWifiInUse) "Wi-Fi settings" else "Open Internet panel",
            Icons.Rounded.WifiOff
        )
        OfflineReason.NONE -> return
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KonekSurface,
        border = BorderStroke(1.dp, KonekBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KonekPoorPillBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = KonekPoorCoral,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        )
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            color = KonekTextMuted
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onActionClick,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, KonekPrimaryOrange),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = KonekSoftWarmChip,
                    contentColor = KonekActiveNavOrange
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .konekPressScale(0.97f)
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekActiveNavOrange
                    )
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun CheckProgressContent(
    snapshot: NetworkSnapshot,
    selectedActivity: ActivityType,
    completedRequests: Int,
    lastRttMs: Int?,
    rttHistory: List<Int>,
    signalLevel: Float,
    onCancelCheck: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val pulseTransition = rememberInfiniteTransition(label = "checkingDots")
    val pulsePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dotWave"
    )
    val litCount = ((completedRequests + 1) / 2).coerceIn(1, 5)
    val probeProgressPercent = (completedRequests * 10f).coerceIn(0f, 100f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(
            snapshot = snapshot,
            onOpenDetails = onOpenDetails
        )

        Spacer(modifier = Modifier.height(16.dp))

        KoniAvatar(
            mood = KoniMood.CHECKING,
            size = 188.dp,
            signalLevel = signalLevel,
            probeProgress = probeProgressPercent
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 5 animated progress dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0 until 5) {
                val isProgressFilled = index < litCount
                val isPulseHighlight = abs(pulsePhase - index) < 1.1f
                val dotColor = when {
                    isProgressFilled -> KonekPrimaryOrange
                    isPulseHighlight -> Color(0xFFF4C5AA)
                    else -> Color(0xFFE0D7CA)
                }
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Checking your connection",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Sending tiny test requests.\nKonting hintay lang.",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        LiveRttSparklineCard(
            completedRequests = completedRequests,
            lastRttMs = lastRttMs,
            rttHistory = rttHistory
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = selectedActivity.icon(),
                    contentDescription = null,
                    tint = KonekActiveNavOrange,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "For: ${selectedActivity.label}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        OutlinedButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCancelCheck()
            },
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, KonekBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = KonekSurface,
                contentColor = KonekNavy
            ),
            modifier = Modifier
                .width(180.dp)
                .height(50.dp)
                .konekPressScale(0.95f)
        ) {
            Text(
                text = "Cancel",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = KonekNavy
                )
            )
        }
    }
}

@Composable
private fun LiveRttSparklineCard(
    completedRequests: Int,
    lastRttMs: Int?,
    rttHistory: List<Int>
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KonekSurface,
        border = BorderStroke(1.dp, KonekBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Request ${completedRequests.coerceIn(1, 10)} of 10",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KonekTextMuted
                    ).tabular()
                )
                Text(
                    text = when {
                        lastRttMs != null -> "$lastRttMs ms"
                        completedRequests > rttHistory.size -> "Timed out"
                        else -> "Measuring..."
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = KonekNavy
                    ).tabular()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val maxRtt = (rttHistory.maxOrNull() ?: 200).coerceAtLeast(120)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (slot in 0 until 10) {
                    val sample = rttHistory.getOrNull(slot)
                    val fraction = if (sample != null) {
                        (sample.toFloat() / maxRtt.toFloat()).coerceIn(0.22f, 1f)
                    } else {
                        0.18f
                    }
                    val animatedFraction by animateFloatAsState(
                        targetValue = fraction,
                        animationSpec = tween(durationMillis = 220, easing = KonekEaseOut),
                        label = "sparklineBar_$slot"
                    )
                    val barColor = when {
                        sample == null && slot < completedRequests -> KonekPoorCoral.copy(alpha = 0.55f)
                        sample == null -> KonekTrackGrey
                        sample <= 120 -> KonekGoodGreen
                        sample <= 250 -> KonekFairAmber
                        else -> KonekPoorCoral
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(animatedFraction)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckResultContent(
    evaluation: CheckEvaluation,
    signalLevel: Float,
    onBack: () -> Unit,
    onOpenSaveSheet: () -> Unit,
    onOpenHotAndCold: () -> Unit,
    onOpenDetails: () -> Unit,
    onCheckAgain: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(evaluation.overallScore, evaluation.timestampLabel) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val isPoor = evaluation.overallGrade == ConnectionGrade.POOR
    val (bannerBg, bannerText) = when (evaluation.pickedGrade) {
        ConnectionGrade.GOOD -> KonekGoodPillBg to KonekGoodGreen
        ConnectionGrade.FAIR -> KonekFairPillBg to KonekFairAmber
        ConnectionGrade.POOR -> KonekPoorPillBg to KonekPoorCoral
    }
    val koniMood = when (evaluation.overallGrade) {
        ConnectionGrade.GOOD -> KoniMood.GOOD
        ConnectionGrade.FAIR -> KoniMood.FAIR
        ConnectionGrade.POOR -> KoniMood.POOR
    }
    val shortTransport = when {
        evaluation.networkSnapshot.isWifiInUse -> "Wi-Fi"
        evaluation.networkSnapshot.isMobileInUse -> "Mobile data"
        else -> evaluation.networkSnapshot.transport
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top header bar: < | "Your result" | Tappable network pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBack()
                },
                shape = CircleShape,
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder),
                modifier = Modifier
                    .size(44.dp)
                    .konekPressScale(0.93f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = KonekNavy,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Text(
                text = "Your result",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            NetworkStatusPill(
                snapshot = evaluation.networkSnapshot,
                textOverride = shortTransport,
                onClick = onOpenDetails
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Score Gauge + Koni Side-by-Side Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScoreArcGauge(
                score = evaluation.overallScore,
                grade = evaluation.overallGrade
            )
            Spacer(modifier = Modifier.width(18.dp))
            KoniAvatar(
                mood = koniMood,
                size = 138.dp,
                signalLevel = signalLevel,
                probeProgress = 100f
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Taglish Verdict Banner Pill
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = bannerBg
        ) {
            Text(
                text = evaluation.bannerMessage,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = bannerText
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 5-row Activity Breakdown Card with smooth 40ms staggered deal-in
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ActivityType.entries.forEachIndexed { index, activity ->
                    val isPicked = activity == evaluation.pickedActivity
                    val grade = evaluation.activityGrades[activity] ?: ConnectionGrade.POOR

                    KonekStaggeredItem(index = index) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isPicked) KonekYourPickRowBg else Color.Transparent)
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = activity.icon(),
                                        contentDescription = null,
                                        tint = if (isPicked) KonekYourPickText else KonekTextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = activity.label,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 15.5.sp,
                                            fontWeight = if (isPicked) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = KonekNavy
                                        )
                                    )
                                    if (isPicked) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "YOUR PICK",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = KonekYourPickText
                                            )
                                        )
                                    } else if (activity.isEstimate) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "(estimate)",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.sp,
                                                color = KonekTextMuted
                                            )
                                        )
                                    }
                                }
                                GradePill(grade = grade)
                            }

                            if (index < ActivityType.entries.lastIndex) {
                                HorizontalDivider(color = KonekBorder.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3 Tabular Metric Cards staggered cleanly after activity rows
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KonekStaggeredItem(index = 3, modifier = Modifier.weight(1f)) {
                MetricSummaryCard(
                    label = "Latency",
                    value = "${evaluation.metrics.latencyMs} ms",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            KonekStaggeredItem(index = 4, modifier = Modifier.weight(1f)) {
                MetricSummaryCard(
                    label = "Jitter",
                    value = "${evaluation.metrics.jitterMs} ms",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            KonekStaggeredItem(index = 5, modifier = Modifier.weight(1f)) {
                MetricSummaryCard(
                    label = "Failed",
                    value = "${evaluation.metrics.failedCount} of ${evaluation.metrics.totalRequests}",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = String.format(
                Locale.US,
                "Data used: %.1f KB  ·  Checked %s",
                evaluation.metrics.dataUsedKb,
                evaluation.timestampLabel
            ),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                color = KonekTextMuted
            ).tabular()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Bottom Dual CTA Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isPoor) {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSaveSheet()
                    },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KonekPrimaryOrange,
                        contentColor = KonekNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .konekPressScale(0.96f)
                ) {
                    Text(
                        text = "Save as spot",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        ),
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenHotAndCold()
                    },
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, KonekBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KonekSurface,
                        contentColor = KonekNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .konekPressScale(0.96f)
                ) {
                    Text(
                        text = "Find a better spot",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        ),
                        maxLines = 1
                    )
                }
            } else {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenHotAndCold()
                    },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KonekPrimaryOrange,
                        contentColor = KonekNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .konekPressScale(0.96f)
                ) {
                    Text(
                        text = "Find a better spot",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        ),
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCheckAgain()
                    },
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, KonekBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KonekSurface,
                        contentColor = KonekNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .konekPressScale(0.96f)
                ) {
                    Text(
                        text = "Check again",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreArcGauge(
    score: Int,
    grade: ConnectionGrade
) {
    val targetSweep = (score.coerceIn(0, 100) / 100f) * 360f
    var animationTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(targetSweep) {
        animationTarget = targetSweep
    }
    val animatedSweep by animateFloatAsState(
        targetValue = animationTarget,
        animationSpec = tween(durationMillis = 700, easing = KonekEaseOut),
        label = "scoreArcSweep"
    )
    val arcColor = when (grade) {
        ConnectionGrade.GOOD -> KonekGoodGreen
        ConnectionGrade.FAIR -> KonekFairAmber
        ConnectionGrade.POOR -> KonekPoorCoral
    }

    Box(
        modifier = Modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 12.dp.toPx()
            drawArc(
                color = KonekTrackGrey,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KonekNavy
                ).tabular()
            )
            Text(
                text = "out of 100",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    color = KonekTextMuted
                ).tabular()
            )
        }
    }
}

@Composable
private fun MetricSummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KonekSurface,
        border = BorderStroke(1.dp, KonekBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    color = KonekTextMuted
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KonekNavy
                ).tabular(),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CheckNoInternetContent(
    snapshot: NetworkSnapshot,
    transport: String,
    onOpenDetails: () -> Unit,
    onCheckAgain: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isMobileTransport = transport.contains("Mobile", ignoreCase = true)

    val step1 = if (isMobileTransport) {
        "Check if your prepaid load or mobile data promo is still active."
    } else {
        "Open Wi-Fi settings — some campus or public networks need you to log in first."
    }
    val step2 = if (isMobileTransport) {
        "Toggle Airplane mode on for 5 seconds to refresh signal, or switch to Wi-Fi."
    } else {
        "The router’s internet may be down. Switch to mobile data, then check again."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(
            snapshot = snapshot,
            onOpenDetails = onOpenDetails
        )

        Spacer(modifier = Modifier.height(18.dp))

        KoniAvatar(
            mood = KoniMood.NO_INTERNET,
            size = 188.dp,
            signalLevel = 20f
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Connected ka, pero\nwalang internet",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Your phone is on $transport, but this network can’t reach the internet right now.",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        KonekStaggeredItem(index = 0) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Things you can try",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    TryTipRow(stepNumber = "1", text = step1)
                    TryTipRow(stepNumber = "2", text = step2)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "No test requests were sent, so 0 KB of data was used.",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                color = KonekTextMuted
            ).tabular(),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    openInternetConnectivityPanel(
                        context = context,
                        preferWifiSettings = !isMobileTransport
                    )
                },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KonekPrimaryOrange,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .konekPressScale(0.96f)
            ) {
                Text(
                    text = "Internet settings",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCheckAgain()
                },
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, KonekBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = KonekSurface,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .konekPressScale(0.96f)
            ) {
                Text(
                    text = "Check again",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CheckNoConnectionContent(
    snapshot: NetworkSnapshot,
    reason: OfflineReason,
    onOpenDetails: () -> Unit,
    onCheckAgain: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    val headline: String
    val subtitle: String
    val step1: String
    val step2: String
    val primaryActionLabel: String
    val primaryAction: () -> Unit

    when (reason) {
        OfflineReason.AIRPLANE_MODE -> {
            headline = "Naka-Airplane Mode ka"
            subtitle = "Airplane mode disables Wi-Fi and mobile data, so Konek can’t test your connection."
            step1 = "Turn off Airplane mode to reconnect to Wi-Fi or mobile data."
            step2 = "You can also turn Wi-Fi back on while keeping Airplane mode active."
            primaryActionLabel = "Airplane mode settings"
            primaryAction = { openAirplaneModeSettings(context) }
        }

        OfflineReason.RADIOS_OFF -> {
            headline = "Naka-off ang Wi-Fi at mobile data"
            subtitle = "Both Wi-Fi and mobile data are switched off right now."
            step1 = "Open the Internet panel and turn on Wi-Fi or mobile data."
            step2 = "Wait a few seconds for a signal, then tap Check again."
            primaryActionLabel = "Open Internet panel"
            primaryAction = { openInternetConnectivityPanel(context) }
        }

        else -> {
            headline = "Walang signal dito"
            subtitle = "Wi-Fi or mobile data is turned on, but your phone can’t reach a router or cell tower right now."
            step1 = "Move closer to a router, doorway, or window where signal can reach."
            step2 = "Open Internet settings to pick another Wi-Fi network or check mobile data."
            primaryActionLabel = "Internet settings"
            primaryAction = { openInternetConnectivityPanel(context) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(
            snapshot = snapshot,
            onOpenDetails = onOpenDetails
        )

        Spacer(modifier = Modifier.height(18.dp))

        KoniAvatar(
            mood = KoniMood.NO_INTERNET,
            size = 188.dp,
            signalLevel = 0f
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = headline,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        KonekStaggeredItem(index = 0) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Things you can try",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    TryTipRow(stepNumber = "1", text = step1)
                    TryTipRow(stepNumber = "2", text = step2)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "No test requests were sent, so 0 KB of data was used.",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                color = KonekTextMuted
            ).tabular(),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    primaryAction()
                },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KonekPrimaryOrange,
                    contentColor = KonekNavy
                ),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .konekPressScale(0.96f)
            ) {
                Text(
                    text = primaryActionLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCheckAgain()
                },
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, KonekBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = KonekSurface,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .konekPressScale(0.96f)
            ) {
                Text(
                    text = "Check again",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TryTipRow(
    stepNumber: String,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(KonekCircleWarmBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekYourPickText
                ).tabular()
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
                color = KonekNavy
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CheckSwitchedContent(
    snapshot: NetworkSnapshot,
    state: CheckState.Switched,
    onOpenDetails: () -> Unit,
    onCheckAgain: () -> Unit,
    onViewSwitchLog: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(
            snapshot = snapshot,
            onOpenDetails = onOpenDetails
        )

        Spacer(modifier = Modifier.height(18.dp))

        KoniAvatar(
            mood = KoniMood.SWITCHED,
            size = 186.dp
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Nag-switch ang network\nmo",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Your phone moved from ${state.fromNet} to ${state.toNet.lowercase()} during the check, so we stopped it to keep the result accurate.",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        KonekStaggeredItem(index = 0) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IpEndpointCard(
                            tag = "FROM",
                            networkName = state.fromNet,
                            ipAddress = state.fromIp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "switched to",
                            tint = KonekActiveNavOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        IpEndpointCard(
                            tag = "TO",
                            networkName = state.toNet,
                            ipAddress = state.toIp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gap: ${formatGapSeconds(state.gapSec)}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KonekNavy
                            ).tabular()
                        )
                        Text(
                            text = "Saved to Switch Log",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KonekTextMuted
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCheckAgain()
                },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KonekPrimaryOrange,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .konekPressScale(0.96f)
            ) {
                Text(
                    text = "Check again",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onViewSwitchLog()
                },
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, KonekBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = KonekSurface,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .konekPressScale(0.96f)
            ) {
                Text(
                    text = "View Switch Log",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun IpEndpointCard(
    tag: String,
    networkName: String,
    ipAddress: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = KonekSoftWarmChip,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekTextMuted
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = networkName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekNavy
                ),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = ipAddress,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    color = KonekTextMuted
                ).tabular(),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CheckErrorContent(
    snapshot: NetworkSnapshot,
    message: String,
    onOpenDetails: () -> Unit,
    onCheckAgain: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(
            snapshot = snapshot,
            onOpenDetails = onOpenDetails
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KoniAvatar(mood = KoniMood.NO_INTERNET, size = 170.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Hindi matapos ang check",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onCheckAgain,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KonekPrimaryOrange,
                        contentColor = KonekNavy
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .konekPressScale(0.96f)
                ) {
                    Text(text = "Check again", fontWeight = FontWeight.Bold, color = KonekNavy)
                }
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, KonekBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .konekPressScale(0.96f)
                ) {
                    Text(text = "Back", fontWeight = FontWeight.Bold, color = KonekNavy)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SaveSpotBottomSheet(
    evaluation: CheckEvaluation,
    existingBuildings: List<String>,
    defaultBuilding: String,
    onDismiss: () -> Unit,
    onSave: (buildingName: String, spotName: String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val starterSuggestions = remember { listOf("Home", "School", "Dorm", "Cafe") }
    val initialBuildings = remember(existingBuildings) {
        val saved = existingBuildings
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        saved.ifEmpty { starterSuggestions }
    }
    var buildingList by remember(initialBuildings) { mutableStateOf(initialBuildings) }
    var selectedBuilding by rememberSaveable {
        mutableStateOf(
            buildingList.firstOrNull { it.equals(defaultBuilding, ignoreCase = true) }
                ?: buildingList.firstOrNull()
                ?: "Home"
        )
    }
    var showNewBuildingInput by remember { mutableStateOf(false) }
    var newBuildingText by remember { mutableStateOf("") }
    var spotName by rememberSaveable { mutableStateOf("") }

    val shortTransport = when {
        evaluation.networkSnapshot.isWifiInUse -> "Wi-Fi"
        evaluation.networkSnapshot.isMobileInUse -> "Mobile data"
        else -> evaluation.networkSnapshot.transport
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KonekSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Save this spot",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Badge summary row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = KonekSoftWarmChip,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GradePill(grade = evaluation.overallGrade)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Score ${evaluation.overallScore}, $shortTransport, ${evaluation.timestampLabel}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KonekNavy
                        ).tabular()
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Building or place",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                buildingList.forEach { building ->
                    val isSelected = building.equals(selectedBuilding, ignoreCase = true)
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedBuilding = building
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = if (isSelected) KonekNavy else KonekSurface,
                        border = if (isSelected) null else BorderStroke(1.dp, KonekBorder),
                        modifier = Modifier.konekPressScale(0.95f)
                    ) {
                        Text(
                            text = building,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) KonekSurface else KonekNavy
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                // Dashed "+ New building" pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .konekPressScale(0.95f)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showNewBuildingInput = !showNewBuildingInput
                        }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val stroke = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                        drawRoundRect(
                            color = KonekBorder,
                            cornerRadius = CornerRadius(24.dp.toPx()),
                            style = stroke
                        )
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = KonekNavy,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "New building",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = KonekNavy
                            )
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showNewBuildingInput) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newBuildingText,
                        onValueChange = { newBuildingText = it },
                        placeholder = { Text("e.g. Science Building") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KonekPrimaryOrange,
                            unfocusedBorderColor = KonekBorder,
                            focusedTextColor = KonekNavy,
                            unfocusedTextColor = KonekNavy
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val trimmed = newBuildingText.trim()
                            if (trimmed.isNotEmpty()) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (buildingList.none { it.equals(trimmed, ignoreCase = true) }) {
                                    buildingList = buildingList + trimmed
                                }
                                selectedBuilding = trimmed
                                newBuildingText = ""
                                showNewBuildingInput = false
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KonekNavy,
                            contentColor = KonekSurface
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .konekPressScale(0.95f)
                    ) {
                        Text(text = "Add", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Spot name",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = spotName,
                onValueChange = { spotName = it },
                placeholder = { Text("e.g. Study desk, 2nd floor lobby") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KonekPrimaryOrange,
                    unfocusedBorderColor = KonekBorder,
                    focusedTextColor = KonekNavy,
                    unfocusedTextColor = KonekNavy
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, KonekBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KonekSurface,
                        contentColor = KonekNavy
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .konekPressScale(0.96f)
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        )
                    )
                }

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(selectedBuilding, spotName)
                    },
                    enabled = spotName.trim().isNotEmpty() && selectedBuilding.trim().isNotEmpty(),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KonekPrimaryOrange,
                        contentColor = KonekNavy,
                        disabledContainerColor = KonekPrimaryOrange.copy(alpha = 0.4f),
                        disabledContentColor = KonekNavy.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .konekPressScale(0.96f)
                ) {
                    Text(
                        text = "Save spot",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
