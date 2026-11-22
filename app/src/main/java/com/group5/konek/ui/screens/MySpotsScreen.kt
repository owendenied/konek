package com.group5.konek.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.RoomNetworkAdvice
import com.group5.konek.domain.SavedSpotEntity
import com.group5.konek.domain.formatRelativeTimestamp
import com.group5.konek.ui.components.KonekStaggeredItem
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.components.konekPressScale
import com.group5.konek.ui.theme.KonekActiveNavOrange
import com.group5.konek.ui.theme.KonekBackground
import com.group5.konek.ui.theme.KonekBorder
import com.group5.konek.ui.theme.KonekFairAmber
import com.group5.konek.ui.theme.KonekFairPillBg
import com.group5.konek.ui.theme.KonekGoodGreen
import com.group5.konek.ui.theme.KonekGoodPillBg
import com.group5.konek.ui.theme.KonekNavy
import com.group5.konek.ui.theme.KonekPoorCoral
import com.group5.konek.ui.theme.KonekPoorPillBg
import com.group5.konek.ui.theme.KonekPrimaryOrange
import com.group5.konek.ui.theme.KonekRankNeutralBg
import com.group5.konek.ui.theme.KonekRankOneBg
import com.group5.konek.ui.theme.KonekSoftWarmChip
import com.group5.konek.ui.theme.KonekSurface
import com.group5.konek.ui.theme.KonekTextMuted
import com.group5.konek.ui.theme.KonekTrackGrey
import com.group5.konek.ui.theme.KonekYourPickText
import com.group5.konek.ui.theme.tabular

/**
 * Saved spots screen grouped by building, ranked dynamically for the chosen [selectedActivity],
 * with a Beli-inspired circular score ring badge, Hot and Cold entry button,
 * and dynamic Wi-Fi vs Mobile data room comparison advice.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MySpotsScreen(
    buildingsWithCounts: List<Pair<String, Int>>,
    selectedBuilding: String,
    selectedActivity: ActivityType,
    rankedSpots: List<SavedSpotEntity>,
    roomAdviceList: List<RoomNetworkAdvice>,
    onSelectBuilding: (String) -> Unit,
    onSelectActivity: (ActivityType) -> Unit,
    onOpenHotAndCold: () -> Unit,
    onRunCheck: () -> Unit,
    onDeleteSpot: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var showActivityPicker by remember { mutableStateOf(false) }
    var spotPendingInspect by remember { mutableStateOf<SavedSpotEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KonekBackground)
    ) {
        // Header row: "My Spots" + "Hot and Cold" pill button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My Spots",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenHotAndCold()
                },
                shape = RoundedCornerShape(24.dp),
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder),
                modifier = Modifier.konekPressScale(0.95f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HotColdTargetIcon(
                        color = KonekNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hot and Cold",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        if (buildingsWithCounts.isEmpty()) {
            // Production empty state (Beli + Finch inspired)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = KonekSurface,
                    border = BorderStroke(1.dp, KonekBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        KoniAvatar(
                            mood = KoniMood.WAVE,
                            size = 132.dp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No saved spots yet",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Run a 5-second connection check and save your spot to compare rooms across your building, school, or dorm.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                color = KonekTextMuted
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRunCheck()
                            },
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KonekPrimaryOrange,
                                contentColor = KonekNavy
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .konekPressScale(0.96f)
                        ) {
                            Text(
                                text = "Run a check",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KonekNavy
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenHotAndCold()
                            },
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(1.dp, KonekBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = KonekSurface,
                                contentColor = KonekNavy
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .konekPressScale(0.96f)
                        ) {
                            Text(
                                text = "Try Hot & Cold",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KonekNavy
                                )
                            )
                        }
                    }
                }
            }
        } else {
            // Building filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                buildingsWithCounts.forEach { (building, count) ->
                    val isSelected = building.equals(selectedBuilding, ignoreCase = true)
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectBuilding(building)
                        },
                        shape = RoundedCornerShape(24.dp),
                        color = if (isSelected) KonekNavy else KonekSurface,
                        border = if (isSelected) null else BorderStroke(1.dp, KonekBorder),
                        modifier = Modifier.konekPressScale(0.95f)
                    ) {
                        Text(
                            text = "$building ($count)",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) KonekSurface else KonekNavy
                            ).tabular(),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Ranking label + "Change" action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = selectedActivity.icon(),
                        contentDescription = null,
                        tint = KonekTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = KonekTextMuted, fontWeight = FontWeight.Normal)) {
                                append("Ranked for ")
                            }
                            withStyle(SpanStyle(color = KonekNavy, fontWeight = FontWeight.Bold)) {
                                append(selectedActivity.label)
                            }
                        },
                        fontSize = 15.sp
                    )
                }
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekActiveNavOrange
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showActivityPicker = true
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(
                    items = rankedSpots,
                    key = { _, spot -> spot.id }
                ) { index, spot ->
                    val rank = index + 1
                    val grade = spot.gradeFor(selectedActivity)
                    KonekStaggeredItem(index = index) {
                        RankedSpotCard(
                            rank = rank,
                            spot = spot,
                            grade = grade,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                spotPendingInspect = spot
                            }
                        )
                    }
                }

                if (roomAdviceList.isNotEmpty()) {
                    itemsIndexed(
                        items = roomAdviceList,
                        key = { _, advice -> "advice_${advice.roomName}" }
                    ) { idx, advice ->
                        KonekStaggeredItem(index = rankedSpots.size + idx) {
                            RoomAdviceCard(advice = advice)
                        }
                    }
                }
            }
        }
    }

    if (showActivityPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showActivityPicker = false },
            sheetState = sheetState,
            containerColor = KonekSurface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Rank spots for which activity?",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Spots are sorted by how well they meet each activity’s latency and jitter limits.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(14.dp))
                ActivityType.entries.forEach { activity ->
                    val isSelected = activity == selectedActivity
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectActivity(activity)
                            showActivityPicker = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) KonekSoftWarmChip else KonekSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) KonekPrimaryOrange else KonekBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = activity.icon(),
                                    contentDescription = null,
                                    tint = if (isSelected) KonekActiveNavOrange else KonekTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = activity.label,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    if (activity.isEstimate) {
                                        Text(
                                            text = "Based on latency, drops, and signal strength",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectActivity(activity)
                                    showActivityPicker = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = KonekPrimaryOrange,
                                    unselectedColor = KonekTextMuted
                                )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    spotPendingInspect?.let { spot ->
        val relativeTime = remember(spot.epochMs) { formatRelativeTimestamp(spot.epochMs) }
        AlertDialog(
            onDismissRequest = { spotPendingInspect = null },
            containerColor = KonekSurface,
            title = {
                Text(
                    text = "${spot.spotName} (${spot.buildingName})",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${spot.networkType}  •  Score ${spot.score}/100  •  $relativeTime",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = KonekNavy,
                            fontWeight = FontWeight.SemiBold
                        ).tabular()
                    )
                    Text(
                        text = "Latency: ${spot.latencyMs} ms  •  Jitter: ${spot.jitterMs} ms  •  Failed: ${spot.failedCount} of 10",
                        style = MaterialTheme.typography.bodyMedium.tabular()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            spotPendingInspect = null
                            onRunCheck()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = KonekActiveNavOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Re-check", color = KonekActiveNavOrange, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { spotPendingInspect = null }) {
                        Text("Close", color = KonekNavy, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDeleteSpot(spot.id)
                        spotPendingInspect = null
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = KonekPoorCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove", color = KonekPoorCoral, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun RankedSpotCard(
    rank: Int,
    spot: SavedSpotEntity,
    grade: ConnectionGrade,
    onClick: () -> Unit
) {
    val isBest = rank == 1
    val relativeTimestamp = remember(spot.epochMs) { formatRelativeTimestamp(spot.epochMs) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = KonekSurface,
        border = BorderStroke(
            width = if (isBest) 1.5.dp else 1.dp,
            color = if (isBest) KonekPrimaryOrange else KonekBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .konekPressScale(0.98f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isBest) KonekRankOneBg else KonekRankNeutralBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isBest) KonekYourPickText else KonekTextMuted
                    ).tabular()
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = spot.spotName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isBest) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(KonekPrimaryOrange)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "BEST SPOT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = KonekNavy
                                )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${spot.networkType}, $relativeTimestamp",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        color = KonekTextMuted
                    ).tabular()
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Beli-inspired circular score ring badge + grade pill
            Column(horizontalAlignment = Alignment.End) {
                BeliScoreRingBadge(
                    score = spot.score,
                    grade = grade
                )
                Spacer(modifier = Modifier.height(5.dp))
                GradePill(grade = grade)
            }
        }
    }
}

@Composable
private fun BeliScoreRingBadge(
    score: Int,
    grade: ConnectionGrade
) {
    val ringColor = when (grade) {
        ConnectionGrade.GOOD -> KonekGoodGreen
        ConnectionGrade.FAIR -> KonekFairAmber
        ConnectionGrade.POOR -> KonekPoorCoral
    }
    Box(
        modifier = Modifier.size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 3.2.dp.toPx()
            drawArc(
                color = KonekTrackGrey,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = (score.coerceIn(0, 100) / 100f) * 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = score.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = KonekNavy
            ).tabular()
        )
    }
}

@Composable
private fun RoomAdviceCard(advice: RoomNetworkAdvice) {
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
            Text(
                text = "${advice.roomName}: Wi-Fi or mobile data?",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekNavy
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TransportAdviceChip(
                    label = "Wi-Fi",
                    grade = advice.wifiGrade,
                    modifier = Modifier.weight(1f)
                )
                TransportAdviceChip(
                    label = "Mobile data",
                    grade = advice.mobileGrade,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = KonekActiveNavOrange,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = advice.recommendationText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = KonekActiveNavOrange
                    )
                )
            }
        }
    }
}

@Composable
private fun TransportAdviceChip(
    label: String,
    grade: ConnectionGrade,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = KonekSoftWarmChip,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = KonekNavy
                )
            )
            GradePill(grade = grade)
        }
    }
}

/** Shared traffic-light pill ("Good" / "Fair" / "Poor") used across Result and My Spots. */
@Composable
fun GradePill(
    grade: ConnectionGrade,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when (grade) {
        ConnectionGrade.GOOD -> KonekGoodPillBg to KonekGoodGreen
        ConnectionGrade.FAIR -> KonekFairPillBg to KonekFairAmber
        ConnectionGrade.POOR -> KonekPoorPillBg to KonekPoorCoral
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = grade.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        )
    }
}

@Composable
private fun HotColdTargetIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.11f
        drawCircle(
            color = color,
            radius = size.minDimension * 0.44f,
            style = Stroke(width = strokeWidth)
        )
        drawCircle(
            color = color,
            radius = size.minDimension * 0.17f
        )
    }
}
