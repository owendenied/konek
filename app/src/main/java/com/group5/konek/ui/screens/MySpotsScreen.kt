package com.group5.konek.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.RoomNetworkAdvice
import com.group5.konek.domain.SavedSpotEntity
import com.group5.konek.domain.formatRelativeTimestamp
import com.group5.konek.ui.components.GradeChip
import com.group5.konek.ui.components.KonekEmptyState
import com.group5.konek.ui.components.KonekGroup
import com.group5.konek.ui.components.KonekListRow
import com.group5.konek.ui.components.KonekPill
import com.group5.konek.ui.components.KonekSectionTitle
import com.group5.konek.ui.components.KonekStaggeredItem
import com.group5.konek.ui.components.KonekTextButton
import com.group5.konek.ui.components.KonekTopBar
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.components.field
import com.group5.konek.ui.components.konekPressScale
import com.group5.konek.ui.components.onField
import com.group5.konek.ui.theme.KonekShape
import com.group5.konek.ui.theme.KonekSpace
import com.group5.konek.ui.theme.KonekTheme
import com.group5.konek.ui.theme.tabular

/**
 * Saved spots for one building, ranked for the chosen [selectedActivity]. The #1 spot is a
 * verdict field filled with its grade color; the rest sit in one tonal group. Room advice
 * compares Wi-Fi vs mobile data where a room was tested on both.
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
    val colors = KonekTheme.colors
    val haptics = LocalHapticFeedback.current
    var showActivityPicker by remember { mutableStateOf(false) }
    var spotPendingInspect by remember { mutableStateOf<SavedSpotEntity?>(null) }

    val isEmpty = buildingsWithCounts.isEmpty()
    val subtitle = when {
        isEmpty -> "Save a spot after a check"
        rankedSpots.size == 1 -> "1 spot in $selectedBuilding"
        else -> "${rankedSpots.size} spots in $selectedBuilding"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        KonekTopBar(
            title = "Spots",
            subtitle = subtitle,
            actions = {
                KonekPill(
                    text = "Hot and Cold",
                    icon = Icons.Rounded.Radar,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenHotAndCold()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 40.dp)
                        .konekPressScale(0.96f)
                )
            }
        )

        if (isEmpty) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                KonekEmptyState(
                    title = "No saved spots yet",
                    body = "Run a 5-second check, then save the spot to compare rooms in your building, school, or dorm.",
                    mood = KoniMood.WAVE,
                    actionText = "Run a check",
                    onAction = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRunCheck()
                    }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = KonekSpace.xl)
            ) {
                item(key = "buildings") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = KonekSpace.gutter),
                        horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(buildingsWithCounts, key = { it.first }) { (building, count) ->
                            val isSelected = building.equals(selectedBuilding, ignoreCase = true)
                            KonekPill(
                                text = "$building  $count",
                                container = if (isSelected) colors.inverse else colors.surfaceHigh,
                                content = if (isSelected) colors.onInverse else colors.ink,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectBuilding(building)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 40.dp)
                                    .konekPressScale(0.96f)
                            )
                        }
                    }
                }

                item(key = "ranked_for") {
                    RankedForRow(
                        activity = selectedActivity,
                        onChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showActivityPicker = true
                        }
                    )
                }

                rankedSpots.firstOrNull()?.let { best ->
                    item(key = best.id) {
                        KonekStaggeredItem(index = 0) {
                            FeaturedSpotField(
                                spot = best,
                                activity = selectedActivity,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    spotPendingInspect = best
                                },
                                modifier = Modifier.padding(horizontal = KonekSpace.gutter)
                            )
                        }
                    }
                }

                val others = rankedSpots.drop(1)
                if (others.isNotEmpty()) {
                    item(key = "others") {
                        KonekStaggeredItem(index = 1) {
                            KonekGroup(
                                modifier = Modifier.padding(
                                    start = KonekSpace.gutter,
                                    end = KonekSpace.gutter,
                                    top = KonekSpace.md
                                )
                            ) {
                                others.forEachIndexed { index, spot ->
                                    SpotRow(
                                        rank = index + 2,
                                        spot = spot,
                                        grade = spot.gradeFor(selectedActivity),
                                        showDivider = index < others.lastIndex,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            spotPendingInspect = spot
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (roomAdviceList.isNotEmpty()) {
                    item(key = "advice_title") {
                        KonekSectionTitle(
                            text = "Wi-Fi or mobile data?",
                            modifier = Modifier.padding(horizontal = KonekSpace.gutter)
                        )
                    }
                    itemsIndexed(
                        items = roomAdviceList,
                        key = { _, advice -> "advice_${advice.roomName}" }
                    ) { idx, advice ->
                        KonekStaggeredItem(index = 2 + idx) {
                            RoomAdviceGroup(
                                advice = advice,
                                modifier = Modifier
                                    .padding(horizontal = KonekSpace.gutter)
                                    .padding(bottom = KonekSpace.md)
                            )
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
            containerColor = colors.surface,
            contentColor = colors.ink,
            shape = KonekShape.Group
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KonekSpace.xl)
                    .padding(bottom = KonekSpace.xl)
            ) {
                Text(
                    text = "Rank spots for which activity?",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
                Spacer(modifier = Modifier.height(KonekSpace.xs))
                Text(
                    text = "Spots are sorted by how well they meet each activity's latency and jitter limits.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
                Spacer(modifier = Modifier.height(KonekSpace.lg))
                ActivityType.entries.forEach { activity ->
                    val isSelected = activity == selectedActivity
                    val select = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectActivity(activity)
                        showActivityPicker = false
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(KonekShape.Tile)
                            .background(if (isSelected) colors.primaryField else colors.surface)
                            .clickable(onClick = select)
                            .heightIn(min = 56.dp)
                            .padding(start = KonekSpace.lg, end = KonekSpace.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = activity.icon(),
                            contentDescription = null,
                            tint = if (isSelected) colors.onPrimaryField else colors.muted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(KonekSpace.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activity.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) colors.onPrimaryField else colors.ink
                            )
                            if (activity.isEstimate) {
                                Text(
                                    text = "Based on latency, drops, and signal strength",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) colors.onPrimaryField else colors.muted
                                )
                            }
                        }
                        RadioButton(
                            selected = isSelected,
                            onClick = select,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = colors.primary,
                                unselectedColor = colors.muted
                            )
                        )
                    }
                }
            }
        }
    }

    spotPendingInspect?.let { spot ->
        val relativeTime = remember(spot.epochMs) { formatRelativeTimestamp(spot.epochMs) }
        AlertDialog(
            onDismissRequest = { spotPendingInspect = null },
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.muted,
            shape = KonekShape.Group,
            title = {
                Text(
                    text = "${spot.spotName} (${spot.buildingName})",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(KonekSpace.sm)) {
                    Text(
                        text = "${spot.networkType}  ·  Score ${spot.score}/100  ·  $relativeTime",
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        color = colors.ink
                    )
                    Text(
                        text = "Latency ${spot.latencyMs} ms  ·  Jitter ${spot.jitterMs} ms  ·  Failed ${spot.failedCount} of 10",
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = colors.muted
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(KonekSpace.xs)) {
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
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(KonekSpace.xs))
                        Text("Re-check", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    }
                    TextButton(onClick = { spotPendingInspect = null }) {
                        Text("Close", style = MaterialTheme.typography.labelLarge, color = colors.ink)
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
                        tint = colors.poor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(KonekSpace.xs))
                    Text("Remove", style = MaterialTheme.typography.labelLarge, color = colors.poor)
                }
            }
        )
    }
}

@Composable
private fun RankedForRow(activity: ActivityType, onChange: () -> Unit) {
    val colors = KonekTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = KonekSpace.gutter, end = KonekSpace.sm, top = KonekSpace.sm, bottom = KonekSpace.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = activity.icon(),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(KonekSpace.sm))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.muted)) { append("Ranked for ") }
                withStyle(SpanStyle(color = colors.ink, fontWeight = FontWeight.SemiBold)) {
                    append(activity.label)
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        KonekTextButton(text = "Change", onClick = onChange)
    }
}

/** The #1 spot as a verdict field: the grade color fills the panel edge to edge. */
@Composable
private fun FeaturedSpotField(
    spot: SavedSpotEntity,
    activity: ActivityType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val grade = spot.gradeFor(activity)
    val onField = grade.onField()
    val relativeTimestamp = remember(spot.epochMs) { formatRelativeTimestamp(spot.epochMs) }
    val source = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .konekPressScale(0.98f, source)
            .clip(KonekShape.Field)
            .background(grade.field())
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(KonekSpace.xl)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(KonekShape.Pill)
                    .background(onField.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "#1 · Best spot",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = onField
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = transportIcon(spot.networkType),
                contentDescription = null,
                tint = onField,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(KonekSpace.lg))
        Text(
            text = spot.spotName,
            style = MaterialTheme.typography.headlineSmall,
            color = onField,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "${spot.networkType} · $relativeTimestamp",
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = onField.copy(alpha = 0.82f)
        )
        Spacer(modifier = Modifier.height(KonekSpace.xl))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = spot.score.toString(),
                style = MaterialTheme.typography.displaySmall.tabular(),
                color = onField
            )
            Spacer(modifier = Modifier.width(KonekSpace.xs))
            Text(
                text = "/100",
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = onField.copy(alpha = 0.82f),
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Spacer(modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = grade.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = onField
                )
                Text(
                    text = "Best for ${activity.label.lowercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = onField.copy(alpha = 0.82f)
                )
            }
        }
    }
}

@Composable
private fun SpotRow(
    rank: Int,
    spot: SavedSpotEntity,
    grade: ConnectionGrade,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val colors = KonekTheme.colors
    val relativeTimestamp = remember(spot.epochMs) { formatRelativeTimestamp(spot.epochMs) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 64.dp)
                .padding(horizontal = KonekSpace.lg, vertical = KonekSpace.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    color = colors.muted
                )
            }
            Spacer(modifier = Modifier.width(KonekSpace.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spot.spotName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${spot.networkType} · $relativeTimestamp",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(KonekSpace.md))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = spot.score.toString(),
                    style = MaterialTheme.typography.titleLarge.tabular(),
                    color = colors.ink
                )
                GradeChip(grade = grade)
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = colors.outline,
                modifier = Modifier.padding(start = 64.dp)
            )
        }
    }
}

@Composable
private fun RoomAdviceGroup(advice: RoomNetworkAdvice, modifier: Modifier = Modifier) {
    val colors = KonekTheme.colors
    KonekGroup(modifier = modifier) {
        Text(
            text = advice.roomName,
            style = MaterialTheme.typography.titleSmall,
            color = colors.ink,
            modifier = Modifier.padding(start = KonekSpace.lg, end = KonekSpace.lg, top = KonekSpace.lg)
        )
        KonekListRow(
            title = "Wi-Fi",
            leadingIcon = Icons.Rounded.Wifi,
            showDivider = true
        ) { GradeChip(grade = advice.wifiGrade) }
        KonekListRow(
            title = "Mobile data",
            leadingIcon = Icons.Rounded.SignalCellularAlt,
            showDivider = true
        ) { GradeChip(grade = advice.mobileGrade) }
        Row(
            modifier = Modifier.padding(KonekSpace.lg),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(KonekSpace.sm))
            Text(
                text = advice.recommendationText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink
            )
        }
    }
}

private fun transportIcon(networkType: String) =
    if (networkType.contains("wi-fi", ignoreCase = true) || networkType.contains("wifi", ignoreCase = true)) {
        Icons.Rounded.Wifi
    } else {
        Icons.Rounded.SignalCellularAlt
    }

/**
 * Traffic-light grade pill ("Good" / "Fair" / "Poor"). Kept for callers outside this file;
 * delegates to the kit's [GradeChip] so it follows the theme in light and dark.
 */
@Composable
fun GradePill(
    grade: ConnectionGrade,
    modifier: Modifier = Modifier
) {
    GradeChip(grade = grade, modifier = modifier)
}
