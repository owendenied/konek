package com.group5.konek.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group5.konek.domain.HotColdState
import com.group5.konek.domain.SignalTrend
import com.group5.konek.domain.ThermalLevel
import com.group5.konek.ui.components.KonekEaseOut
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.components.konekPressScale
import com.group5.konek.ui.theme.KonekBorder
import com.group5.konek.ui.theme.KonekFairAmber
import com.group5.konek.ui.theme.KonekFairPillBg
import com.group5.konek.ui.theme.KonekGoodGreen
import com.group5.konek.ui.theme.KonekGoodPillBg
import com.group5.konek.ui.theme.KonekNavy
import com.group5.konek.ui.theme.KonekPoorCoral
import com.group5.konek.ui.theme.KonekPoorPillBg
import com.group5.konek.ui.theme.KonekPrimaryOrange
import com.group5.konek.ui.theme.KonekSegmentCold
import com.group5.konek.ui.theme.KonekSegmentEmpty
import com.group5.konek.ui.theme.KonekSegmentHot
import com.group5.konek.ui.theme.KonekSurface
import com.group5.konek.ui.theme.KonekTextMuted
import com.group5.konek.ui.theme.KonekThermalCold
import com.group5.konek.ui.theme.KonekThermalHot
import com.group5.konek.ui.theme.KonekThermalWarm
import com.group5.konek.ui.theme.tabular
import kotlin.math.abs

/**
 * Full-screen 100% live zero-data radio signal meter helping students walk toward a stronger
 * Wi-Fi or cellular signal. Shifts screen warmth dynamically from soft blue (Cold) to warm peach (Hot).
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
    val haptics = LocalHapticFeedback.current

    // Trigger subtle haptic pulse whenever a new strongest dBm peak is discovered while walking
    LaunchedEffect(hotColdState.strongestDbm, hotColdState.isNewPeak) {
        if (hasActiveSignal && hotColdState.isNewPeak) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val targetBg = if (!hasActiveSignal) {
        KonekThermalCold
    } else {
        when (hotColdState.thermalLevel) {
            ThermalLevel.COLD -> KonekThermalCold
            ThermalLevel.WARM -> KonekThermalWarm
            ThermalLevel.HOT -> KonekThermalHot
        }
    }
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 420, easing = KonekEaseOut),
        label = "hotColdBackground"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(animatedBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Top header bar: "✕ Stop", "Hot and Cold", "Uses no data"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onStop()
                },
                shape = RoundedCornerShape(22.dp),
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder),
                modifier = Modifier.konekPressScale(0.94f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Stop",
                        tint = KonekNavy,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Stop",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Text(
                text = "Hot and Cold",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder)
            ) {
                Text(
                    text = "Uses no data",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KonekNavy
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KoniAvatar(
                mood = if (hasActiveSignal) KoniMood.HOT_COLD else KoniMood.NO_INTERNET,
                size = 188.dp,
                signalLevel = if (hasActiveSignal) hotColdState.normalizedSignalLevel else 0f
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = if (hasActiveSignal) hotColdState.headline else "No active signal",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (hasActiveSignal) {
                    "Walk around slowly. The screen gets warmer as the signal gets stronger."
                } else {
                    "Connect to Wi-Fi or turn on mobile data so Konek can read your live radio signal."
                },
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = KonekTextMuted
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (!hasActiveSignal) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = KonekSurface,
                    border = BorderStroke(1.dp, KonekBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = KonekPoorCoral,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Radio disconnected",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = KonekNavy
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Waiting for an active Wi-Fi or cellular signal reading...",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = KonekTextMuted
                                )
                            )
                        }
                    }
                }
            } else {
                // 10-segment thermal signal card with live Signal Trend Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = KonekSurface,
                    border = BorderStroke(1.dp, KonekBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = signalSourceLabel,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SignalTrendPill(trend = hotColdState.trend)
                                Text(
                                    text = formatDbm(hotColdState.currentDbm),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ).tabular()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // 10 segments transitioning smoothly from cool blue to warm terracotta
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (index in 0 until 10) {
                                val isFilled = index < hotColdState.segmentsFilled
                                val segColor = if (isFilled) {
                                    lerp(KonekSegmentCold, KonekSegmentHot, index / 9f)
                                } else {
                                    KonekSegmentEmpty
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(segColor)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cold",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = "Strongest so far: ${formatDbm(hotColdState.strongestDbm)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = KonekNavy
                                ).tabular()
                            )
                            Text(
                                text = "Hot",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Always-available subtle probe action when not showing the HOT bottom banner
                if (!hotColdState.isGoodToSave || !showSavePrompt) {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCheckAndSave()
                        },
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, KonekBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KonekSurface.copy(alpha = 0.85f),
                            contentColor = KonekNavy
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .konekPressScale(0.95f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = KonekNavy,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Check this spot now",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = KonekNavy
                            )
                        )
                    }
                }
            }
        }

        // Dark navy prompt card when signal reaches HOT (>= -65 dBm)
        AnimatedVisibility(
            visible = hasActiveSignal && hotColdState.isGoodToSave && showSavePrompt,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KonekNavy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "This spot looks strong. Save it?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekSurface
                        )
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCheckAndSave()
                            },
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KonekPrimaryOrange,
                                contentColor = KonekNavy
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .konekPressScale(0.96f)
                        ) {
                            Text(
                                text = "Check and save",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KonekNavy
                                )
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onKeepLooking()
                            },
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(1.dp, Color(0xFF4B5773)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .konekPressScale(0.96f)
                        ) {
                            Text(
                                text = "Keep looking",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KonekSurface
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalTrendPill(trend: SignalTrend) {
    val (label, bgColor, textColor) = when (trend) {
        SignalTrend.STRONGER -> Triple("↑ Getting stronger", KonekGoodPillBg, KonekGoodGreen)
        SignalTrend.WEAKER -> Triple("↓ Getting weaker", KonekPoorPillBg, KonekPoorCoral)
        SignalTrend.STEADY -> Triple("• Steady", KonekFairPillBg, KonekFairAmber)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        )
    }
}

/** Formats negative dBm values using a clean typographic minus sign matching the mockup. */
fun formatDbm(dbm: Int): String = if (dbm < 0) "−${abs(dbm)} dBm" else "$dbm dBm"
