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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group5.konek.domain.HotColdState
import com.group5.konek.domain.ThermalLevel
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.theme.KonekBorder
import com.group5.konek.ui.theme.KonekNavy
import com.group5.konek.ui.theme.KonekPrimaryOrange
import com.group5.konek.ui.theme.KonekSegmentCold
import com.group5.konek.ui.theme.KonekSegmentEmpty
import com.group5.konek.ui.theme.KonekSegmentHot
import com.group5.konek.ui.theme.KonekSoftWarmChip
import com.group5.konek.ui.theme.KonekSurface
import com.group5.konek.ui.theme.KonekTextMuted
import com.group5.konek.ui.theme.KonekThermalCold
import com.group5.konek.ui.theme.KonekThermalHot
import com.group5.konek.ui.theme.KonekThermalWarm
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full-screen zero-data signal meter helping students walk toward a stronger Wi-Fi or mobile signal.
 * Shifts screen warmth dynamically from soft blue (Cold) to warm peach (Hot).
 */
@Composable
fun HotAndColdScreen(
    hotColdState: HotColdState,
    signalSourceLabel: String,
    isSimulatedWalk: Boolean,
    simulatedDbm: Int,
    showSavePrompt: Boolean,
    onSimulatedDbmChange: (Int) -> Unit,
    onResetToLiveSensor: () -> Unit,
    onCheckAndSave: () -> Unit,
    onKeepLooking: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetBg = when (hotColdState.thermalLevel) {
        ThermalLevel.COLD -> KonekThermalCold
        ThermalLevel.WARM -> KonekThermalWarm
        ThermalLevel.HOT -> KonekThermalHot
    }
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 450),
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
                onClick = onStop,
                shape = RoundedCornerShape(22.dp),
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder)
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
                mood = KoniMood.HOT_COLD,
                size = 186.dp
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = hotColdState.headline,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Walk around slowly. The screen gets warmer as the signal gets stronger.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = KonekTextMuted
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 10-segment thermal signal card
            Surface(
                shape = RoundedCornerShape(22.dp),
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
                        Text(
                            text = formatDbm(hotColdState.currentDbm),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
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
                            )
                        )
                        Text(
                            text = "Hot",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subtle emulator walk simulation slider so Cold -> Warm -> Hot is easy to test
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = KonekSurface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, KonekBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSimulatedWalk) "Walk simulator (${formatDbm(simulatedDbm)})" else "Walk simulator (drag to test on emulator)",
                            style = MaterialTheme.typography.labelMedium.copy(color = KonekTextMuted)
                        )
                        if (isSimulatedWalk) {
                            Surface(
                                onClick = onResetToLiveSensor,
                                shape = RoundedCornerShape(10.dp),
                                color = KonekSoftWarmChip
                            ) {
                                Text(
                                    text = "Use live",
                                    style = MaterialTheme.typography.labelSmall.copy(color = KonekNavy),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Slider(
                        value = (if (isSimulatedWalk) simulatedDbm else hotColdState.currentDbm).toFloat(),
                        onValueChange = { onSimulatedDbmChange(it.roundToInt()) },
                        valueRange = -95f..-45f,
                        colors = SliderDefaults.colors(
                            thumbColor = KonekPrimaryOrange,
                            activeTrackColor = KonekPrimaryOrange,
                            inactiveTrackColor = KonekSegmentEmpty
                        )
                    )
                }
            }
        }

        // Dark navy prompt card when signal reaches HOT (>= -65 dBm)
        AnimatedVisibility(
            visible = hotColdState.isGoodToSave && showSavePrompt,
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
                            onClick = onCheckAndSave,
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KonekPrimaryOrange,
                                contentColor = KonekNavy
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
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
                            onClick = onKeepLooking,
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(1.dp, Color(0xFF4B5773)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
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

/** Formats negative dBm values using a clean typographic minus sign matching the mockup. */
fun formatDbm(dbm: Int): String = if (dbm < 0) "−${abs(dbm)} dBm" else "$dbm dBm"
