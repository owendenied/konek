package app.konek.ui.screens.check

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.SignalCellularOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.konek.domain.ActivityType
import app.konek.domain.NetworkSnapshot
import app.konek.domain.OfflineReason
import app.konek.ui.components.KonekEaseOut
import app.konek.ui.components.KonekGroup
import app.konek.ui.components.KonekPrimaryButton
import app.konek.ui.components.KonekSecondaryButton
import app.konek.ui.components.KonekSectionTitle
import app.konek.ui.components.KoniAvatar
import app.konek.ui.components.KoniMood
import app.konek.ui.components.isReducedMotionEnabled
import app.konek.ui.components.konekPressScale
import app.konek.ui.components.tone
import app.konek.ui.screens.icon
import app.konek.ui.theme.KonekShape
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.balanced
import app.konek.ui.theme.tabular

// ---------- Idle ----------

@Composable
internal fun CheckIdleContent(
    snapshot: NetworkSnapshot,
    selectedActivity: ActivityType,
    signalLevel: Float,
    onSelectActivity: (ActivityType) -> Unit,
    onStartCheck: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val context = LocalContext.current
    val offlineReason = remember(snapshot) { snapshot.effectiveOfflineReason() }
    val isOnlineReady = offlineReason == OfflineReason.NONE

    val greeting = when (offlineReason) {
        OfflineReason.AIRPLANE_MODE -> "Naka-Airplane Mode ka."
        OfflineReason.RADIOS_OFF -> "Naka-off ang Wi-Fi at data."
        OfflineReason.NO_SIGNAL -> "Walang signal dito ngayon."
        OfflineReason.CAPTIVE_OR_NO_INTERNET -> "Connected, pero walang internet."
        OfflineReason.NONE -> "Hi! Tara, check natin?"
    }

    CheckFillColumn(
        top = { CheckTopRow(snapshot = snapshot, onOpenDetails = onOpenDetails) },
        middle = {
            KoniAvatar(
                mood = if (isOnlineReady) KoniMood.WAVE else KoniMood.NO_INTERNET,
                size = if (isOnlineReady) 200.dp else 156.dp,
                signalLevel = if (isOnlineReady) signalLevel else 0f
            )
            Spacer(Modifier.height(KonekSpace.md))
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall.balanced(),
                color = KonekTheme.colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )

            AnimatedVisibility(visible = !isOnlineReady) {
                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(KonekSpace.lg))
                    OfflinePanel(
                        reason = offlineReason,
                        isWifiInUse = snapshot.isWifiInUse,
                        onAction = {
                            when (offlineReason) {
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
            KonekSectionTitle("What are you about to do?")
            ActivityTileRow(selected = selectedActivity, onSelect = onSelectActivity)
        },
        bottom = {
            // Thumb-zone primary action.
            KonekPrimaryButton(
                text = "Check ${selectedActivity.buttonSubtext}",
                onClick = onStartCheck,
                strongHaptic = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(KonekSpace.sm))
            Text(
                text = "About 5 seconds · uses under 20 KB",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = KonekTheme.colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}

/**
 * Activity tiles: icon over a short label, full name for accessibility. Five equal tiles in
 * one row; when the labels would not fit (narrow phone with a large font) the tiles reflow
 * into rows of three instead of clipping "Upload" to "Uploa".
 */
@Composable
private fun ActivityTileRow(
    selected: ActivityType,
    onSelect: (ActivityType) -> Unit
) {
    val labelStyle = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val widestLabel = remember(labelStyle, density) {
        with(density) {
            ActivityType.entries.maxOf {
                measurer.measure(it.shortLabel, labelStyle, softWrap = false, maxLines = 1).size.width
            }.toDp()
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val tileWidth = (maxWidth - TileGapSize * 4) / 5
        val columns = if (widestLabel <= tileWidth - TilePadding * 2) 5 else 3
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(TileGapSize)
        ) {
            ActivityType.entries.chunked(columns).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = TileGap) {
                    rowItems.forEach { activity ->
                        ActivityTile(
                            activity = activity,
                            isSelected = activity == selected,
                            onClick = { onSelect(activity) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private val TilePadding = KonekSpace.xs

@Composable
private fun ActivityTile(
    activity: ActivityType,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val container = if (isSelected) KonekTheme.colors.primaryField else KonekTheme.colors.surface
    val content = if (isSelected) KonekTheme.colors.onPrimaryField else KonekTheme.colors.ink

    Column(
        modifier = modifier
            .konekPressScale(0.96f, source)
            .clip(KonekShape.Tile)
            .background(container)
            .selectable(
                selected = isSelected,
                interactionSource = source,
                indication = ripple(),
                role = Role.RadioButton,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .semantics(mergeDescendants = true) { contentDescription = activity.label }
            .heightIn(min = 76.dp)
            .padding(horizontal = TilePadding, vertical = KonekSpace.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = activity.icon(),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = activity.shortLabel,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics { }
        )
    }
}

/** Inline offline explanation on the poor field with a tonal settings action. */
@Composable
private fun OfflinePanel(
    reason: OfflineReason,
    isWifiInUse: Boolean,
    onAction: () -> Unit
) {
    data class Copy(val title: String, val body: String, val action: String, val icon: ImageVector)

    val copy = when (reason) {
        OfflineReason.AIRPLANE_MODE -> Copy(
            "Airplane mode is on",
            "Turn it off to reconnect Wi-Fi or mobile data.",
            "Airplane mode settings",
            Icons.Rounded.AirplanemodeActive
        )
        OfflineReason.RADIOS_OFF -> Copy(
            "Wi-Fi and mobile data are off",
            "Switch one on to check your connection.",
            "Open Internet panel",
            Icons.Rounded.WifiOff
        )
        OfflineReason.NO_SIGNAL -> Copy(
            "No router or cell tower in range",
            "Move closer to signal or switch networks.",
            "Open Internet panel",
            Icons.Rounded.SignalCellularOff
        )
        OfflineReason.CAPTIVE_OR_NO_INTERNET -> Copy(
            "No internet access",
            if (isWifiInUse) "This Wi-Fi may need a login page." else "Check your mobile data promo or switch to Wi-Fi.",
            if (isWifiInUse) "Wi-Fi settings" else "Open Internet panel",
            Icons.Rounded.WifiOff
        )
        OfflineReason.NONE -> return
    }
    val onField = KonekTheme.colors.onPoorField

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(KonekShape.Group)
            .background(KonekTheme.colors.poorField)
            .padding(KonekSpace.lg)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(onField.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(copy.icon, contentDescription = null, tint = onField, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(KonekSpace.md))
            Column(Modifier.weight(1f)) {
                Text(text = copy.title, style = MaterialTheme.typography.titleSmall, color = onField)
                Text(text = copy.body, style = MaterialTheme.typography.bodyMedium, color = onField)
            }
        }
        Spacer(Modifier.height(KonekSpace.md))
        KonekSecondaryButton(
            text = copy.action,
            onClick = onAction,
            containerColor = onField.copy(alpha = 0.12f),
            contentColor = onField,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ---------- Checking ----------

@Composable
internal fun CheckCheckingContent(
    snapshot: NetworkSnapshot,
    selectedActivity: ActivityType,
    completedRequests: Int,
    lastRttMs: Int?,
    rttHistory: List<Int>,
    signalLevel: Float,
    onCancelCheck: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val probeProgressPercent = (completedRequests * 10f).coerceIn(0f, 100f)

    CheckFillColumn(
        top = { CheckTopRow(snapshot = snapshot, onOpenDetails = onOpenDetails) },
        middle = {
            KoniAvatar(
                mood = KoniMood.CHECKING,
                size = 200.dp,
                signalLevel = signalLevel,
                probeProgress = probeProgressPercent
            )
            Spacer(Modifier.height(KonekSpace.lg))
            Text(
                text = "Checking for ${selectedActivity.forPhrase}",
                style = MaterialTheme.typography.headlineMedium.balanced(),
                color = KonekTheme.colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(KonekSpace.xs))
            Text(
                text = "Sending 10 tiny requests. Konting hintay lang.",
                style = MaterialTheme.typography.bodyMedium.tabular().balanced(),
                color = KonekTheme.colors.muted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(KonekSpace.xl))
            ProbeProgressGroup(
                completedRequests = completedRequests,
                lastRttMs = lastRttMs,
                rttHistory = rttHistory
            )
        },
        bottom = {
            KonekSecondaryButton(
                text = "Cancel",
                onClick = onCancelCheck,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}

/** The single progress indicator: request counter, live RTT, and ten RTT bars. */
@Composable
private fun ProbeProgressGroup(
    completedRequests: Int,
    lastRttMs: Int?,
    rttHistory: List<Int>
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val requestNumber = completedRequests.coerceIn(1, 10)
    val rttText = when {
        lastRttMs != null -> "$lastRttMs ms"
        completedRequests > rttHistory.size -> "Timed out"
        else -> "Measuring…"
    }

    KonekGroup(
        modifier = Modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
        }
    ) {
        Column(Modifier.padding(KonekSpace.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Request $requestNumber of 10",
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    color = KonekTheme.colors.ink,
                    modifier = Modifier.weight(1f)
                )
                if (lastRttMs != null) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(rttGrade(lastRttMs).tone())
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = rttText,
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = KonekTheme.colors.ink
                )
            }
            Spacer(Modifier.height(KonekSpace.md))

            val maxRtt = (rttHistory.maxOrNull() ?: 200).coerceAtLeast(120)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clearAndSetSemantics { },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (slot in 0 until 10) {
                    val sample = rttHistory.getOrNull(slot)
                    val timedOut = sample == null && slot < completedRequests
                    val fraction = when {
                        sample != null -> (sample.toFloat() / maxRtt).coerceIn(0.22f, 1f)
                        timedOut -> 1f
                        else -> 0.12f
                    }
                    val animated by animateFloatAsState(
                        targetValue = fraction,
                        animationSpec = if (reducedMotion) snap() else tween(240, easing = KonekEaseOut),
                        label = "probeBar_$slot"
                    )
                    val color = when {
                        sample != null -> rttGrade(sample).tone()
                        timedOut -> KonekTheme.colors.poor.copy(alpha = 0.3f)
                        else -> KonekTheme.colors.surfaceHigh
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(animated)
                            .clip(RoundedCornerShape(6.dp))
                            .background(color)
                    )
                }
            }
            Spacer(Modifier.height(KonekSpace.sm))
            Text(
                text = "Shorter bars mean faster replies",
                style = MaterialTheme.typography.bodySmall,
                color = KonekTheme.colors.muted
            )
        }
    }
}
