package app.konek.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.konek.data.buildHistoryCsvShareIntent
import app.konek.domain.ActivityType
import app.konek.domain.CheckOutcome
import app.konek.domain.CheckRecordEntity
import app.konek.domain.ConnectionGrade
import app.konek.domain.HistorySummary
import app.konek.domain.formatDayGroup
import app.konek.domain.startOfTodayEpochMs
import app.konek.ui.components.GradeChip
import app.konek.ui.components.KonekConfirmDialog
import app.konek.ui.components.KonekEaseOut
import app.konek.ui.components.KonekEmptyState
import app.konek.ui.components.KonekGroup
import app.konek.ui.components.KonekIconButton
import app.konek.ui.components.KonekListRow
import app.konek.ui.components.KonekMetricTile
import app.konek.ui.components.KonekPill
import app.konek.ui.components.KonekSectionTitle
import app.konek.ui.components.KonekStaggeredItem
import app.konek.ui.components.KonekTextButton
import app.konek.ui.components.KonekTopBar
import app.konek.ui.components.KoniMood
import app.konek.ui.components.isReducedMotionEnabled
import app.konek.ui.components.konekPressScale
import app.konek.ui.components.tone
import app.konek.ui.theme.KonekShape
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.balanced
import app.konek.ui.theme.glueNumbers
import app.konek.ui.theme.metaLine
import app.konek.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** List filter on the History tab. Every filter except [TRIALS] hides trial-run rows. */
private enum class HistoryFilter(val label: String) {
    ALL("All"),
    WIFI("Wi-Fi"),
    MOBILE("Mobile data"),
    TRIALS("Trials");

    fun matches(record: CheckRecordEntity): Boolean = when (this) {
        ALL -> !record.isTrial
        WIFI -> !record.isTrial && record.isWifi()
        MOBILE -> !record.isTrial && record.isMobile()
        TRIALS -> record.isTrial
    }
}

private fun CheckRecordEntity.isWifi() = transport.contains("wi-fi", ignoreCase = true)
private fun CheckRecordEntity.isMobile() = transport.contains("mobile", ignoreCase = true)

/** Bars shown in the score trend chart. */
private const val TREND_BAR_COUNT = 14

/**
 * History tab: every check recorded on this phone, a score trend chart, and per-day lists.
 *
 * @param records every recorded check, newest first (from `KonekViewModel.history`).
 * @param summary roll-up from `KonekViewModel.historySummary`.
 * @param onRunCheck switches to the Check tab and starts a check (empty state action).
 * @param onDeleteRecord deletes one history row by id.
 * @param onClearHistory deletes every history row (asked first with a dialog here).
 * @param nowMs "now" used for the Today/Yesterday grouping (overridable for snapshots).
 */
@Composable
fun HistoryScreen(
    records: List<CheckRecordEntity>,
    summary: HistorySummary,
    onRunCheck: () -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
    nowMs: Long = System.currentTimeMillis()
) {
    val colors = KonekTheme.colors
    val context = LocalContext.current
    var filter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = remember(records, filter) { records.filter(filter::matches) }
    val trendBars = remember(filtered) {
        filtered.filter { it.isSuccess && it.overallScore != null }
            .take(TREND_BAR_COUNT)
            .reversed()
    }
    val dayGroups = remember(filtered, nowMs) {
        filtered.groupBy { formatDayGroup(it.epochMs, nowMs) }.toList()
    }
    val hasTrialRows = remember(records) { records.any { it.isTrial } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        KonekTopBar(
            title = "History",
            subtitle = if (records.isEmpty()) "Checks stay on this phone"
            else "${summary.count} ${plural(summary.count, "check", "checks")} · ${summary.todayCount} today",
            actions = {
                if (records.isNotEmpty()) {
                    KonekIconButton(
                        icon = Icons.Rounded.IosShare,
                        contentDescription = "Export history as CSV",
                        onClick = {
                            runCatching {
                                context.startActivity(buildHistoryCsvShareIntent(context, records))
                            }
                        }
                    )
                }
            }
        )

        if (records.isEmpty()) {
            KonekEmptyState(
                title = "No checks yet",
                body = "Every check you run is saved here with its score, speed and data used, so you can see which spot and network work best.",
                mood = KoniMood.WAVE,
                actionText = "Run a check",
                onAction = onRunCheck,
                modifier = Modifier.padding(top = KonekSpace.xxl)
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = KonekSpace.xl)
        ) {
            item(key = "summary") {
                KonekStaggeredItem(index = 0) {
                    SummaryTiles(summary, Modifier.padding(horizontal = KonekSpace.gutter))
                }
            }

            item(key = "filters") {
                Column(Modifier.padding(top = KonekSpace.lg)) {
                    FilterPills(selected = filter, onSelect = { filter = it })
                    if (hasTrialRows && filter != HistoryFilter.TRIALS) {
                        Text(
                            text = "Trial runs only show under Trials.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                            modifier = Modifier.padding(horizontal = KonekSpace.gutter)
                        )
                    }
                }
            }

            item(key = "trend_$filter") {
                KonekStaggeredItem(index = 1) {
                    ScoreTrendCard(
                        bars = trendBars,
                        modifier = Modifier.padding(
                            start = KonekSpace.gutter,
                            end = KonekSpace.gutter,
                            top = KonekSpace.md
                        )
                    )
                }
            }

            if (dayGroups.isEmpty()) {
                item(key = "filter_empty") {
                    Text(
                        text = when (filter) {
                            HistoryFilter.WIFI -> "No Wi-Fi checks yet."
                            HistoryFilter.MOBILE -> "No mobile data checks yet."
                            HistoryFilter.TRIALS -> "No trial runs yet. Open Network, then Test lab."
                            HistoryFilter.ALL -> "Only trial runs so far. Tap Trials to see them."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = KonekSpace.gutter, vertical = KonekSpace.xl)
                    )
                }
            }

            dayGroups.forEachIndexed { groupIndex, (dayGroup, entries) ->
                item(key = "day_${filter}_$dayGroup") {
                    KonekStaggeredItem(index = groupIndex + 2) {
                        Column(Modifier.padding(horizontal = KonekSpace.gutter)) {
                            KonekSectionTitle(text = dayTitle(dayGroup)) {
                                Text(
                                    text = "${entries.size} ${plural(entries.size, "check", "checks")}",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = colors.muted
                                )
                            }
                            KonekGroup {
                                entries.forEachIndexed { i, record ->
                                    HistoryRow(
                                        record = record,
                                        showDivider = i < entries.lastIndex,
                                        onDelete = { onDeleteRecord(record.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "clear") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = KonekSpace.lg),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Tap a check to delete it. Everything stays on your phone.",
                        style = MaterialTheme.typography.bodySmall.balanced(),
                        color = colors.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = KonekSpace.gutter)
                    )
                    KonekTextButton(
                        text = "Clear history",
                        onClick = { showClearConfirm = true },
                        color = colors.poor
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        KonekConfirmDialog(
            title = "Clear check history?",
            body = "This deletes all ${records.size} recorded checks, trial runs included. Saved spots and the switch log stay.",
            confirmText = "Clear history",
            onConfirm = {
                showClearConfirm = false
                onClearHistory()
            },
            destructive = true,
            onDismiss = { showClearConfirm = false }
        )
    }
}

/** Two summary tiles; the check count already sits in the screen subtitle. */
@Composable
private fun SummaryTiles(summary: HistorySummary, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)
    ) {
        KonekMetricTile(
            label = "Avg score",
            value = summary.averageScore?.roundToInt()?.toString() ?: "–",
            modifier = Modifier.weight(1f)
        )
        KonekMetricTile(
            label = "Best network",
            value = when {
                summary.bestTransport == null -> "–"
                summary.bestTransport.contains("mobile", ignoreCase = true) -> "Mobile"
                else -> summary.bestTransport
            },
            modifier = Modifier.weight(1f)
        )
    }
}

/** Selectable pill row with 48dp touch targets. Used by History filters and Test lab run count. */
@Composable
internal fun <T> KonekChoicePills(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = KonekSpace.gutter)
) {
    val haptics = LocalHapticFeedback.current
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)
    ) {
        items(options) { option ->
            val isSelected = option == selected
            val source = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .konekPressScale(0.96f, source)
                    .selectable(
                        selected = isSelected,
                        interactionSource = source,
                        indication = null,
                        role = Role.RadioButton
                    ) {
                        if (!isSelected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(option)
                    },
                contentAlignment = Alignment.Center
            ) {
                KonekPill(
                    text = label(option),
                    selected = isSelected,
                    modifier = Modifier.heightIn(min = 40.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterPills(selected: HistoryFilter, onSelect: (HistoryFilter) -> Unit) {
    KonekChoicePills(
        options = HistoryFilter.entries,
        selected = selected,
        label = { it.label },
        onSelect = onSelect
    )
}

// ---------- Score trend chart ----------

@Composable
private fun ScoreTrendCard(bars: List<CheckRecordEntity>, modifier: Modifier = Modifier) {
    val colors = KonekTheme.colors
    KonekGroup(modifier = modifier) {
        Column(Modifier.padding(KonekSpace.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Score trend",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                    modifier = Modifier.weight(1f)
                )
                if (bars.isNotEmpty()) {
                    Text(
                        text = "Last ${bars.size} scored",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = colors.muted
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = glueNumbers(trendTakeaway(bars)),
                style = MaterialTheme.typography.bodyMedium.balanced(),
                color = colors.muted
            )
            if (bars.isNotEmpty()) {
                Spacer(Modifier.height(KonekSpace.lg))
                ScoreBarChart(bars = bars)
                Spacer(Modifier.height(KonekSpace.md))
                ChartLegend()
            }
        }
    }
}

/** One-line reading of the chart, e.g. "Wi-Fi averaged 78, mobile data 61." */
private fun trendTakeaway(bars: List<CheckRecordEntity>): String {
    if (bars.isEmpty()) return "No scored checks here yet. Scores appear after a check finishes."
    val wifi = bars.filter { it.isWifi() }.mapNotNull { it.overallScore }
    val mobile = bars.filter { it.isMobile() }.mapNotNull { it.overallScore }
    val wifiAvg = wifi.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
    val mobileAvg = mobile.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
    return when {
        wifiAvg != null && mobileAvg != null -> "Wi-Fi averaged $wifiAvg, mobile data $mobileAvg."
        wifiAvg != null -> "Wi-Fi averaged $wifiAvg across ${wifi.size} ${plural(wifi.size, "check", "checks")}."
        mobileAvg != null -> "Mobile data averaged $mobileAvg across ${mobile.size} ${plural(mobile.size, "check", "checks")}."
        else -> {
            val avg = bars.mapNotNull { it.overallScore }.average().roundToInt()
            "Averaged $avg across ${bars.size} ${plural(bars.size, "check", "checks")}."
        }
    }
}

@Composable
private fun ScoreBarChart(bars: List<CheckRecordEntity>) {
    val colors = KonekTheme.colors
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.tabular().copy(color = colors.muted)

    // One authored moment: bars rise in. Reduced motion and snapshots show them at full height.
    val progress = remember(bars) { Animatable(if (inspection || reducedMotion) 1f else 0f) }
    LaunchedEffect(bars) {
        if (progress.value < 1f) progress.animateTo(1f, tween(520, easing = KonekEaseOut))
    }

    val barColors = bars.map { (it.overallGrade ?: ConnectionGrade.POOR).tone() }
    val gridColor = colors.outline
    val baselineColor = colors.muted.copy(alpha = 0.45f)
    val firstLabel = remember(bars) { axisDateLabel(bars.first().epochMs, bars.last().epochMs, first = true) }
    val lastLabel = remember(bars) { axisDateLabel(bars.first().epochMs, bars.last().epochMs, first = false) }
    val latest = bars.last().overallScore ?: 0
    val description = "Score trend chart of ${bars.size} checks from $firstLabel to $lastLabel. " +
        "Latest score $latest. ${trendTakeaway(bars)}"

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(156.dp)
            .semantics { contentDescription = description }
    ) {
        val yLabels = listOf(100, 50, 0)
        val axisLabelWidth = yLabels.maxOf { textMeasurer.measure(it.toString(), labelStyle).size.width }
        val axisWidth = axisLabelWidth + 8.dp.toPx()
        val xLabelHeight = textMeasurer.measure(firstLabel, labelStyle).size.height
        val plotTop = xLabelHeight / 2f
        val plotBottom = size.height - xLabelHeight - 8.dp.toPx()
        val plotLeft = axisWidth
        val plotRight = size.width
        val plotHeight = plotBottom - plotTop
        val plotWidth = plotRight - plotLeft

        // Gridlines and y labels at 0 / 50 / 100.
        yLabels.forEach { value ->
            val y = plotBottom - plotHeight * value / 100f
            drawLine(
                color = if (value == 0) baselineColor else gridColor,
                start = Offset(plotLeft, y),
                end = Offset(plotRight, y),
                strokeWidth = 1.dp.toPx()
            )
            val layout = textMeasurer.measure(value.toString(), labelStyle)
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(axisLabelWidth - layout.size.width.toFloat(), y - layout.size.height / 2f)
            )
        }

        // Bars, oldest left. Fixed slot count keeps bar width steady as history grows.
        val slots = maxOf(bars.size, 7)
        val slot = plotWidth / slots
        val barWidth = minOf(slot * 0.62f, 22.dp.toPx())
        val radius = minOf(barWidth / 2f, 6.dp.toPx())
        val minBar = 3.dp.toPx()
        val centers = bars.indices.map { plotLeft + slot * it + slot / 2f }
        bars.forEachIndexed { i, record ->
            val score = (record.overallScore ?: 0).coerceIn(0, 100)
            val h = maxOf(plotHeight * score / 100f, minBar) * progress.value
            if (h <= 0f) return@forEachIndexed
            val left = centers[i] - barWidth / 2f
            val top = plotBottom - h
            drawRoundRect(
                color = barColors[i],
                topLeft = Offset(left, top),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(radius, radius)
            )
            // Square off the bottom corners so bars stand on the baseline.
            val squareH = minOf(radius, h)
            drawRect(
                color = barColors[i],
                topLeft = Offset(left, plotBottom - squareH),
                size = Size(barWidth, squareH)
            )
        }

        // X labels: first and last check.
        val labelY = plotBottom + 6.dp.toPx()
        val firstLayout = textMeasurer.measure(firstLabel, labelStyle)
        val firstX = (centers.first() - firstLayout.size.width / 2f).coerceAtLeast(plotLeft)
        drawText(firstLayout, topLeft = Offset(firstX, labelY))
        if (bars.size > 1) {
            val lastLayout = textMeasurer.measure(lastLabel, labelStyle)
            val lastX = (centers.last() - lastLayout.size.width / 2f)
                .coerceAtMost(plotRight - lastLayout.size.width)
                .coerceAtLeast(firstX + firstLayout.size.width + 8.dp.toPx())
            drawText(lastLayout, topLeft = Offset(lastX, labelY))
        }
    }
}

/** Same day: times ("9:02 AM"); otherwise dates ("Nov 27"). */
private fun axisDateLabel(firstMs: Long, lastMs: Long, first: Boolean): String {
    val sameDay = startOfTodayEpochMs(firstMs) == startOfTodayEpochMs(lastMs)
    val pattern = if (sameDay) "h:mm a" else "MMM d"
    return SimpleDateFormat(pattern, Locale.US).format(Date(if (first) firstMs else lastMs))
}

@Composable
private fun ChartLegend() {
    Row(horizontalArrangement = Arrangement.spacedBy(KonekSpace.lg)) {
        ConnectionGrade.entries.forEach { grade ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(grade.tone())
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = grade.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = KonekTheme.colors.muted
                )
            }
        }
    }
}

// ---------- Rows ----------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRow(
    record: CheckRecordEntity,
    showDivider: Boolean,
    onDelete: () -> Unit
) {
    val colors = KonekTheme.colors
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val network = listOfNotNull(record.transport, record.networkDetail).joinToString(" ")
    val hasScore = record.isSuccess && record.overallScore != null

    Box {
        KonekListRow(
            // Breaks only at the " · " ("Submit a file ·" / "Mobile data 5G NSA"), never mid-name.
            title = metaLine(record.pickedActivity.label, network),
            supporting = rowSupporting(record),
            leadingIcon = if (record.isTrial) Icons.Rounded.Science else record.pickedActivity.historyIcon(),
            showDivider = showDivider,
            // A check without a result shows its outcome under the text, so a wide chip like
            // "Network switched" never squeezes the title on a narrow phone.
            below = if (hasScore) null else {
                {
                    GradeChip(
                        grade = if (record.outcome == CheckOutcome.INTERRUPTED) ConnectionGrade.FAIR else ConnectionGrade.POOR,
                        label = record.outcome.label
                    )
                }
            },
            modifier = Modifier.combinedClickable(
                onClickLabel = "Options",
                onLongClickLabel = "Options",
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                },
                onClick = { menuOpen = true }
            )
        ) {
            if (hasScore) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = record.overallScore.toString(),
                        style = MaterialTheme.typography.titleLarge.tabular(),
                        color = colors.ink
                    )
                    val grade = record.pickedGrade ?: record.overallGrade
                    if (grade != null) GradeChip(grade = grade)
                }
            }
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            shape = KonekShape.Tile,
            containerColor = colors.surface
        ) {
            DropdownMenuItem(
                text = { Text("Delete this check", style = MaterialTheme.typography.labelLarge) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                colors = MenuDefaults.itemColors(
                    textColor = colors.poor,
                    leadingIconColor = colors.poor
                ),
                onClick = {
                    menuOpen = false
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDelete()
                }
            )
        }
    }
}

/** "2:15 PM · 48 ms · 6.4 KB · 3.1 s"; a check without a result shows time and duration only. */
private fun rowSupporting(record: CheckRecordEntity): String {
    val parts = mutableListOf(SimpleDateFormat("h:mm a", Locale.US).format(Date(record.epochMs)))
    if (record.isSuccess) {
        record.latencyMs?.let { parts += "$it ms" }
        record.dataUsedKb?.let { parts += String.format(Locale.US, "%.1f KB", it) }
    }
    parts += String.format(Locale.US, "%.1f s", record.durationMs / 1000.0)
    return metaLine(*parts.toTypedArray())
}

private fun ActivityType.historyIcon(): ImageVector = when (this) {
    ActivityType.MESSAGING -> Icons.Rounded.ChatBubbleOutline
    ActivityType.ONLINE_QUIZ -> Icons.AutoMirrored.Rounded.Assignment
    ActivityType.VIDEO_CALL -> Icons.Rounded.Videocam
    ActivityType.MOBILE_GAMES -> Icons.Rounded.SportsEsports
    ActivityType.SUBMIT_FILE -> Icons.Rounded.UploadFile
}

/** "TODAY" -> "Today", "NOV 18" -> "Nov 18". */
private fun dayTitle(group: String): String =
    group.lowercase(Locale.US).split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { it.titlecase(Locale.US) }
    }

private fun plural(n: Int, one: String, many: String) = if (n == 1) one else many

