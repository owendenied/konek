package app.konek.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.konek.domain.HotColdState
import app.konek.domain.SignalTrend
import app.konek.domain.ThermalLevel
import app.konek.ui.components.KonekEaseOut
import app.konek.ui.components.KonekGroup
import app.konek.ui.components.KonekIconButton
import app.konek.ui.components.KonekListRow
import app.konek.ui.components.KonekPill
import app.konek.ui.components.KonekPrimaryButton
import app.konek.ui.components.KonekSecondaryButton
import app.konek.ui.components.KonekTextButton
import app.konek.ui.components.KoniAvatar
import app.konek.ui.components.KoniMood
import app.konek.ui.components.isReducedMotionEnabled
import app.konek.ui.theme.KonekShape
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.balanced
import app.konek.ui.theme.tabular
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Full-screen signal meter that uses no data and helps the user walk toward a stronger Wi-Fi or
 * cellular signal. The whole screen is a thermal field that warms from `coldField` to `hotField`.
 */
@Composable
fun HotAndColdScreen(
    hotColdState: HotColdState,
    hasActiveSignal: Boolean,
    signalSourceLabel: String,
    showSavePrompt: Boolean,
    onCheckAndSave: () -> Unit,
    onKeepLooking: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KonekTheme.colors
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    // Subtle haptic pulse whenever a new strongest dBm peak is found while walking.
    LaunchedEffect(hotColdState.strongestDbm, hotColdState.isNewPeak) {
        if (hasActiveSignal && hotColdState.isNewPeak) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val targetField = if (!hasActiveSignal) {
        colors.coldField
    } else {
        when (hotColdState.thermalLevel) {
            ThermalLevel.COLD -> colors.coldField
            ThermalLevel.WARM -> lerp(colors.coldField, colors.hotField, 0.5f)
            ThermalLevel.HOT -> colors.hotField
        }
    }
    val fieldColor by animateColorAsState(
        targetValue = targetField,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 420, easing = KonekEaseOut),
        label = "hotColdField"
    )
    val promptVisible = hasActiveSignal && hotColdState.isGoodToSave && showSavePrompt

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(fieldColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = KonekSpace.gutter)
            .padding(top = KonekSpace.sm, bottom = KonekSpace.lg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KonekIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Stop Hot and Cold",
                onClick = onStop,
                containerColor = colors.surface
            )
            Text(
                text = "Hot and Cold",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            KonekPill(text = "Uses no data", container = colors.surface)
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // The live dBm reading is the point of this screen: on a short phone (or with a large
            // font, or the save prompt open) Koni shrinks, then steps aside, so the number stays
            // in view instead of scrolling away under the meter.
            val koniSize = (maxHeight - ReadoutHeight).coerceIn(0.dp, 148.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (koniSize >= 72.dp) {
                    Spacer(modifier = Modifier.height(KonekSpace.lg))
                    KoniAvatar(
                        mood = if (hasActiveSignal) KoniMood.HOT_COLD else KoniMood.NO_INTERNET,
                        size = koniSize,
                        signalLevel = if (hasActiveSignal) hotColdState.normalizedSignalLevel else 0f
                    )
                }
                Spacer(modifier = Modifier.height(KonekSpace.lg))

                if (hasActiveSignal) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatDbmNumber(hotColdState.currentDbm),
                            style = MaterialTheme.typography.displayLarge.tabular(),
                            color = colors.ink
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "dBm",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.muted,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(KonekSpace.xs))
                }

                Text(
                    text = if (hasActiveSignal) hotColdState.headline else "No active signal",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                    textAlign = TextAlign.Center
                )
                // The save prompt below already offers "save or keep looking"; no need to say it twice.
                if (!promptVisible) {
                    Spacer(modifier = Modifier.height(KonekSpace.sm))
                    Text(
                        text = if (hasActiveSignal) {
                            if (hotColdState.thermalLevel == ThermalLevel.HOT) {
                                "Save it, or keep looking for a stronger spot."
                            } else {
                                "The screen warms up as the signal gets stronger."
                            }
                        } else {
                            "Connect to Wi-Fi or turn on mobile data so Konek can read your live signal."
                        },
                        style = MaterialTheme.typography.bodyMedium.balanced(),
                        color = colors.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = KonekSpace.lg)
                    )
                }
                Spacer(modifier = Modifier.height(KonekSpace.xl))
            }
        }

        if (!hasActiveSignal) {
            KonekGroup {
                KonekListRow(
                    title = "Radio disconnected",
                    supporting = "Waiting for a live Wi-Fi or cellular signal reading…",
                    leadingIcon = Icons.Rounded.WifiOff,
                    leadingTint = colors.onPoorField,
                    leadingContainer = colors.poorField
                )
            }
        } else {
            ThermalMeterGroup(state = hotColdState, sourceLabel = signalSourceLabel, reducedMotion = reducedMotion)

            if (!hotColdState.isGoodToSave || !showSavePrompt) {
                Spacer(modifier = Modifier.height(KonekSpace.md))
                KonekSecondaryButton(
                    text = "Check this spot now",
                    icon = Icons.Rounded.Speed,
                    onClick = onCheckAndSave,
                    containerColor = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        AnimatedVisibility(
            visible = promptVisible,
            enter = if (reducedMotion) fadeIn(tween(120)) else fadeIn(tween(220, easing = KonekEaseOut)) +
                slideInVertically(tween(240, easing = KonekEaseOut)) { it / 2 },
            exit = if (reducedMotion) fadeOut(tween(100)) else fadeOut(tween(160)) +
                slideOutVertically(tween(180)) { it / 2 }
        ) {
            SavePromptPanel(onCheckAndSave = onCheckAndSave, onKeepLooking = onKeepLooking)
        }
    }
}

/** The one tonal group on the thermal field: source, trend, 10-segment meter, strongest reading. */
@Composable
private fun ThermalMeterGroup(state: HotColdState, sourceLabel: String, reducedMotion: Boolean) {
    val colors = KonekTheme.colors
    KonekGroup {
        Column(Modifier.padding(KonekSpace.lg)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f)
                )
                TrendChip(trend = state.trend)
            }
            Spacer(modifier = Modifier.height(KonekSpace.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (index in 0 until 10) {
                    val target = if (index < state.segmentsFilled) {
                        thermalRamp(colors.cold, colors.hot, index / 9f)
                    } else {
                        colors.surfaceHigh.copy(alpha = 0.7f)
                    }
                    val segColor by animateColorAsState(
                        targetValue = target,
                        animationSpec = tween(if (reducedMotion) 0 else 240, easing = KonekEaseOut),
                        label = "thermalSegment$index"
                    )
                    Spacer(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(KonekShape.Pill)
                            .background(segColor)
                    )
                }
            }
            Spacer(modifier = Modifier.height(KonekSpace.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Cold", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                Text(
                    text = "Strongest so far: ${formatDbm(state.strongestDbm)}",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Text(text = "Hot", style = MaterialTheme.typography.labelSmall, color = colors.muted)
            }
        }
    }
}

@Composable
private fun TrendChip(trend: SignalTrend) {
    val colors = KonekTheme.colors
    when (trend) {
        SignalTrend.STRONGER -> KonekPill(
            text = "Stronger",
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            container = colors.goodField,
            content = colors.onGoodField
        )
        SignalTrend.WEAKER -> KonekPill(
            text = "Weaker",
            icon = Icons.AutoMirrored.Rounded.TrendingDown,
            container = colors.poorField,
            content = colors.onPoorField
        )
        SignalTrend.STEADY -> KonekPill(
            text = "Steady",
            icon = Icons.AutoMirrored.Rounded.TrendingFlat,
            container = colors.surfaceHigh,
            content = colors.ink
        )
    }
}

/**
 * Docked inverse panel shown once the signal is HOT enough to be worth saving. The primary
 * action spans the panel ("Check and save" was cut to "Check a…" sharing a row on a 360dp
 * phone); "Keep looking" is the quiet way out underneath.
 */
@Composable
private fun SavePromptPanel(onCheckAndSave: () -> Unit, onKeepLooking: () -> Unit) {
    val colors = KonekTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = KonekSpace.md)
            .clip(KonekShape.Group)
            .background(colors.inverse)
            .padding(start = KonekSpace.lg, end = KonekSpace.lg, top = KonekSpace.lg, bottom = KonekSpace.xs)
    ) {
        Text(
            text = "Ang lakas dito! Save this spot?",
            style = MaterialTheme.typography.titleMedium,
            color = colors.onInverse
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "A 5-second check runs first.",
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = colors.onInverse.copy(alpha = 0.75f)
        )
        Spacer(modifier = Modifier.height(KonekSpace.md))
        KonekPrimaryButton(
            text = "Check and save",
            onClick = onCheckAndSave,
            strongHaptic = true,
            modifier = Modifier.fillMaxWidth()
        )
        KonekTextButton(
            text = "Keep looking",
            onClick = onKeepLooking,
            color = colors.onInverse,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

/** Room the readout needs under Koni: dBm number, two-line headline, hint and spacing. */
private val ReadoutHeight = 300.dp

/**
 * Cold-to-hot ramp interpolated in Oklch (lightness, chroma, hue) so the middle segments stay
 * vivid (blue, violet, rose, orange) instead of the gray a straight RGB/Oklab mix produces.
 */
private fun thermalRamp(from: Color, to: Color, fraction: Float): Color {
    val a = from.convert(ColorSpaces.Oklab)
    val b = to.convert(ColorSpaces.Oklab)
    val c1 = hypot(a.green, a.blue)
    val c2 = hypot(b.green, b.blue)
    val h1 = atan2(a.blue, a.green)
    var h2 = atan2(b.blue, b.green)
    val tau = (2 * PI).toFloat()
    if (h2 - h1 > PI) h2 -= tau else if (h1 - h2 > PI) h2 += tau
    val l = a.red + (b.red - a.red) * fraction
    val c = c1 + (c2 - c1) * fraction
    val h = h1 + (h2 - h1) * fraction
    return Color(
        red = l.coerceIn(0f, 1f),
        green = (c * cos(h)).coerceIn(-0.5f, 0.5f),
        blue = (c * sin(h)).coerceIn(-0.5f, 0.5f),
        alpha = 1f,
        colorSpace = ColorSpaces.Oklab
    ).convert(ColorSpaces.Srgb)
}

/** dBm number alone with a typographic minus ("−63"), for the big live readout. */
private fun formatDbmNumber(dbm: Int): String = if (dbm < 0) "−${abs(dbm)}" else "$dbm"

/** Formats negative dBm values using a clean typographic minus sign ("−63 dBm"). */
fun formatDbm(dbm: Int): String = if (dbm < 0) "−${abs(dbm)} dBm" else "$dbm dBm"
