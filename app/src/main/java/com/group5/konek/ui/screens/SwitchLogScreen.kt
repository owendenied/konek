package com.group5.konek.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group5.konek.domain.SwitchLogEntity
import com.group5.konek.domain.formatDayGroup
import com.group5.konek.ui.components.KonekStaggeredItem
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.components.konekPressScale
import com.group5.konek.ui.theme.KonekActiveNavOrange
import com.group5.konek.ui.theme.KonekBackground
import com.group5.konek.ui.theme.KonekBorder
import com.group5.konek.ui.theme.KonekGoodGreen
import com.group5.konek.ui.theme.KonekGoodPillBg
import com.group5.konek.ui.theme.KonekNavy
import com.group5.konek.ui.theme.KonekPoorCoral
import com.group5.konek.ui.theme.KonekPoorPillBg
import com.group5.konek.ui.theme.KonekSoftWarmChip
import com.group5.konek.ui.theme.KonekSurface
import com.group5.konek.ui.theme.KonekTextMuted
import com.group5.konek.ui.theme.tabular
import java.util.Locale

/**
 * Vertical handoff history screen showing Wi-Fi <-> Mobile data switches, IP address changes,
 * transition gaps, status badges, and the Mobile IP educational card.
 */
@Composable
fun SwitchLogScreen(
    logs: List<SwitchLogEntity>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val nowMs = remember(logs) { System.currentTimeMillis() }
    val groupedLogs = remember(logs, nowMs) {
        logs.groupBy { formatDayGroup(it.epochMs, nowMs) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(KonekBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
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
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Switch Log",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Every time your phone moves between Wi-Fi and mobile data, Konek writes it here.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = KonekTextMuted
                    )
                )
            }
        }

        if (logs.isEmpty()) {
            item {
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
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        KoniAvatar(
                            mood = KoniMood.SWITCHED,
                            size = 112.dp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No network switches yet",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = KonekNavy
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "When your phone switches between Wi-Fi and mobile data (vertical handoff), Konek records the old and new IP addresses and gap time here.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 20.sp,
                                color = KonekTextMuted
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                }
            }
        } else {
            groupedLogs.forEach { (dayGroup, entries) ->
                item(key = "header_$dayGroup") {
                    Text(
                        text = dayGroup.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = KonekTextMuted
                        ).tabular(),
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }

                itemsIndexed(
                    items = entries,
                    key = { _, item -> item.id }
                ) { index, log ->
                    KonekStaggeredItem(index = index) {
                        SwitchLogCard(log = log)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KonekNavy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Why does the IP change?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekSurface
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Each network gives your phone a different address. Connections using the old address break, which is the problem Mobile IP was made to solve.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = Color(0xFFD6DCE8)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchLogCard(log: SwitchLogEntity) {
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = log.fromNetwork,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "to",
                        tint = KonekActiveNavOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = log.toNetwork,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        )
                    )
                }

                Text(
                    text = log.timeLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        color = KonekTextMuted
                    ).tabular()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "IP: ${log.fromIp} to ${log.toIp}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    color = KonekTextMuted
                ).tabular()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gap: ${formatGapSeconds(log.gapSeconds)}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KonekNavy
                    ).tabular()
                )

                log.statusBadge?.takeIf { it.isNotBlank() }?.let { badge ->
                    val isInterrupted = badge.contains("interrupt", ignoreCase = true)
                    val isSeamless = badge.contains("seamless", ignoreCase = true)
                    val (bgColor, textColor) = when {
                        isInterrupted -> KonekPoorPillBg to KonekPoorCoral
                        isSeamless -> KonekGoodPillBg to KonekGoodGreen
                        else -> KonekSoftWarmChip to KonekNavy
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        )
                    }
                }
            }
        }
    }
}

fun formatGapSeconds(gapSeconds: Double): String {
    return if (gapSeconds <= 0.0) {
        "0 seconds"
    } else {
        String.format(Locale.US, "%.1f seconds", gapSeconds)
    }
}
