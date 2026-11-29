package app.konek.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.konek.data.buildTrialReportShareIntent
import app.konek.domain.CheckOutcome
import app.konek.domain.ConnectionGrade
import app.konek.domain.TrialRow
import app.konek.domain.TrialState
import app.konek.domain.TrialSummary
import app.konek.ui.components.KonekConfirmDialog
import app.konek.ui.components.KonekEaseOut
import app.konek.ui.components.KonekGroup
import app.konek.ui.components.KonekListRow
import app.konek.ui.components.KonekMetricTile
import app.konek.ui.components.KonekPrimaryButton
import app.konek.ui.components.KonekSecondaryButton
import app.konek.ui.components.KonekSectionTitle
import app.konek.ui.components.KonekTopBar
import app.konek.ui.components.field
import app.konek.ui.components.onField
import app.konek.ui.components.tone
import app.konek.ui.theme.KonekShape
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.tabular
import java.util.Locale

/** Run counts offered on the Test lab idle screen. */
private val TrialCountOptions = listOf(5, 10, 20)

/** Rough data cost of one trial (10 small HTTPS requests), shown before starting. */
private const val APPROX_KB_PER_TRIAL = 10

/**
 * Test lab: repeats the connection check N times to produce evidence for R1 (result in <= 6 s)
 * and R2 (<= 20 KB per check). Sub-screen opened from the Network tab.
 *
 * While a run is in progress, Back (system or top bar) asks before stopping; the run is never
 * cancelled silently.
 *
 * @param trialState from `KonekViewModel.trialState`.
 * @param onStartTrials `KonekViewModel.startTrials(count)`; false when the run was refused (the
 *   ViewModel shows the reason in a snackbar).
 * @param onCancelTrials `KonekViewModel.cancelTrials()`.
 * @param onBack closes the screen.
 */
@Composable
fun TrialsScreen(
    trialState: TrialState,
    onStartTrials: (Int) -> Boolean,
    onCancelTrials: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KonekTheme.colors
    var showStopConfirm by remember { mutableStateOf(false) }
    val isRunning = trialState is TrialState.Running

    val requestBack = {
        if (isRunning) showStopConfirm = true else onBack()
    }
    BackHandler(enabled = isRunning) { showStopConfirm = true }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        KonekTopBar(
            title = "Test lab",
            subtitle = "Repeat checks for R1 and R2",
            onBack = requestBack
        )

        AnimatedContent(
            targetState = trialState,
            contentKey = { it::class },
            transitionSpec = { fadeIn(tween(200, easing = KonekEaseOut)) togetherWith fadeOut(tween(120)) },
            label = "trialStage"
        ) { state ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = KonekSpace.gutter)
                    .padding(bottom = KonekSpace.xl)
            ) {
                when (state) {
                    TrialState.Idle -> TrialsIdle(onStart = onStartTrials)
                    is TrialState.Running -> TrialsRunning(state, onStop = onCancelTrials)
                    is TrialState.Done -> TrialsDone(
                        summary = state.summary,
                        onRunAgain = { onStartTrials(state.summary.requestedCount) }
                    )
                }
            }
        }
    }

    if (showStopConfirm) {
        KonekConfirmDialog(
            title = "Stop the trial run?",
            body = "Trials that already finished stay in History. The rest won't run.",
            confirmText = "Stop and leave",
            dismissText = "Keep running",
            onConfirm = {
                showStopConfirm = false
                onCancelTrials()
                onBack()
            },
            destructive = true,
            onDismiss = { showStopConfirm = false }
        )
    }
}

// ---------- Idle ----------

@Composable
private fun TrialsIdle(onStart: (Int) -> Boolean) {
    val colors = KonekTheme.colors
    var count by rememberSaveable { mutableIntStateOf(10) }

    Text(
        text = "A trial run repeats the connection check several times in a row and times each one. " +
            "Each check uses about $APPROX_KB_PER_TRIAL\u00A0KB. Keep this screen open until it finishes.",
        style = MaterialTheme.typography.bodyLarge,
        color = colors.ink,
        modifier = Modifier.padding(top = KonekSpace.sm)
    )

    KonekSectionTitle(text = "Targets")
    KonekGroup {
        KonekListRow(
            title = "R1 · Result in 6 s or less",
            supporting = "How long one check takes",
            leadingIcon = Icons.Rounded.Timer,
            showDivider = true
        )
        KonekListRow(
            title = "R2 · Uses 20 KB or less",
            supporting = "Data one check sends and receives",
            leadingIcon = Icons.Rounded.DataUsage
        )
    }

    KonekSectionTitle(text = "How many trials")
    KonekChoicePills(
        options = TrialCountOptions,
        selected = count,
        label = { "$it trials" },
        onSelect = { count = it },
        contentPadding = PaddingValues(0.dp)
    )
    Text(
        text = "About ${count * APPROX_KB_PER_TRIAL}\u00A0KB of data, ${estimateMinutes(count)} in total.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.muted,
        modifier = Modifier.padding(top = KonekSpace.xs)
    )

    Spacer(Modifier.height(KonekSpace.xl))
    KonekPrimaryButton(
        text = "Start $count trials",
        onClick = { onStart(count) },
        strongHaptic = true,
        modifier = Modifier.fillMaxWidth()
    )
}

/** About 5 s per trial plus a 1.5 s gap, rounded up to whole minutes. */
private fun estimateMinutes(count: Int): String {
    val seconds = count * 6.5
    val minutes = kotlin.math.ceil(seconds / 60.0).toInt().coerceAtLeast(1)
    return if (minutes == 1) "under a minute" else "$minutes\u00A0minutes"
}

// ---------- Running ----------

@Composable
private fun TrialsRunning(state: TrialState.Running, onStop: () -> Unit) {
    val colors = KonekTheme.colors
    val target = state.completed.size.toFloat() / state.total.coerceAtLeast(1)
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(320, easing = KonekEaseOut),
        label = "trialProgress"
    )

    Spacer(Modifier.height(KonekSpace.lg))
    Text(
        text = "Trial ${state.current} of ${state.total}",
        style = MaterialTheme.typography.headlineMedium.tabular(),
        color = colors.ink
    )
    Text(
        text = "${state.completed.size} finished · keep this screen open",
        style = MaterialTheme.typography.bodyMedium.tabular(),
        color = colors.muted
    )
    Spacer(Modifier.height(KonekSpace.lg))
    LinearProgressIndicator(
        progress = { progress },
        color = colors.primary,
        trackColor = colors.surfaceHigh,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
    )

    KonekSectionTitle(text = "Results so far")
    TrialTable(
        rows = state.completed,
        pendingIndex = state.current.takeIf { it > state.completed.size }
    )

    Spacer(Modifier.height(KonekSpace.xl))
    KonekSecondaryButton(
        text = "Stop",
        onClick = onStop,
        modifier = Modifier.fillMaxWidth()
    )
}

// ---------- Done ----------

@Composable
private fun TrialsDone(summary: TrialSummary, onRunAgain: () -> Unit) {
    val colors = KonekTheme.colors
    val context = LocalContext.current

    Spacer(Modifier.height(KonekSpace.sm))
    Text(
        text = doneHeadline(summary),
        style = MaterialTheme.typography.headlineSmall,
        color = colors.ink
    )
    if (summary.cancelled) {
        Text(
            text = "Stopped after ${summary.completedCount} of ${summary.requestedCount} trials.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted
        )
    }
    Spacer(Modifier.height(KonekSpace.lg))
    Row(horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)) {
        VerdictField(
            label = "R1",
            passed = summary.r1PassCount,
            total = summary.completedCount,
            caption = "under 6 s",
            modifier = Modifier.weight(1f)
        )
        VerdictField(
            label = "R2",
            passed = summary.r2PassCount,
            total = summary.completedCount,
            caption = "under 20 KB",
            modifier = Modifier.weight(1f)
        )
    }
    if (summary.failedTrialCount > 0) {
        Text(
            text = "${summary.failedTrialCount} ${if (summary.failedTrialCount == 1) "trial" else "trials"} " +
                "got no result and count as a fail.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            modifier = Modifier.padding(top = KonekSpace.sm)
        )
    }

    KonekSectionTitle(text = "Time per check")
    Row(horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)) {
        KonekMetricTile("Median", seconds(summary.medianDurationMs), unit = "s", modifier = Modifier.weight(1f))
        KonekMetricTile("Fastest", seconds(summary.minDurationMs), unit = "s", modifier = Modifier.weight(1f))
        KonekMetricTile("Slowest", seconds(summary.maxDurationMs), unit = "s", modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(KonekSpace.sm))
    Row(horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)) {
        KonekMetricTile("Average data", kb(summary.averageDataKb), unit = "KB", modifier = Modifier.weight(1f))
        KonekMetricTile("Most data", kb(summary.maxDataKb), unit = "KB", modifier = Modifier.weight(1f))
    }

    KonekSectionTitle(text = "Every trial")
    TrialTable(rows = summary.rows, pendingIndex = null)
    Text(
        text = "Trial 1 also sets up the secure (HTTPS) connection, so it is usually the slowest.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.muted,
        modifier = Modifier.padding(top = KonekSpace.sm)
    )

    Spacer(Modifier.height(KonekSpace.xl))
    KonekPrimaryButton(
        text = "Share report",
        icon = Icons.Rounded.IosShare,
        onClick = {
            runCatching { context.startActivity(buildTrialReportShareIntent(context, summary)) }
        },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(KonekSpace.sm))
    KonekSecondaryButton(
        text = "Run again",
        icon = Icons.Rounded.Replay,
        onClick = onRunAgain,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Verdict-first sentence above the R1/R2 fields. */
private fun doneHeadline(summary: TrialSummary): String {
    val n = summary.completedCount
    return when {
        n == 0 -> "No trials finished."
        summary.r1PassCount == n && summary.r2PassCount == n ->
            if (n == 1) "The trial met both targets." else "All $n trials met both targets."
        else -> "R1 met in ${summary.r1PassCount}\u00A0of\u00A0$n, R2 in ${summary.r2PassCount}\u00A0of\u00A0$n."
    }
}

/** Verdict field: good when every trial passed, fair at >= 80 %, poor below. */
@Composable
private fun VerdictField(
    label: String,
    passed: Int,
    total: Int,
    caption: String,
    modifier: Modifier = Modifier
) {
    val grade = when {
        total > 0 && passed == total -> ConnectionGrade.GOOD
        total > 0 && passed * 10 >= total * 8 -> ConnectionGrade.FAIR
        else -> ConnectionGrade.POOR
    }
    val verdict = when (grade) {
        ConnectionGrade.GOOD -> "Pass"
        ConnectionGrade.FAIR -> "Mostly"
        ConnectionGrade.POOR -> "Fail"
    }
    Column(
        modifier = modifier
            .background(grade.field(), KonekShape.Field)
            .padding(horizontal = KonekSpace.lg, vertical = KonekSpace.lg)
            .semantics(mergeDescendants = true) {
                contentDescription = "$label: $passed of $total $caption. $verdict."
            }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = grade.onField(),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = verdict,
                style = MaterialTheme.typography.labelMedium,
                color = grade.onField()
            )
        }
        Spacer(Modifier.height(KonekSpace.sm))
        Text(
            text = "$passed/$total",
            style = MaterialTheme.typography.displaySmall,
            color = grade.onField(),
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.titleSmall,
            color = grade.onField()
        )
    }
}

// ---------- Shared table ----------

private val IndexColumn = 36.dp
private val MarkColumn = 40.dp

/**
 * Columnar table: # · Time · Data · Latency · R1 · R2, tabular numerals throughout. Units live
 * in the header ("Latency" over "ms") so cells hold bare numbers and never ellipsize, even at
 * 360dp with a large font.
 */
@Composable
private fun TrialTable(rows: List<TrialRow>, pendingIndex: Int?) {
    val colors = KonekTheme.colors
    KonekGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KonekSpace.lg)
                .padding(top = KonekSpace.md, bottom = KonekSpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderCell("#", Modifier.width(IndexColumn))
            HeaderCell("Time", Modifier.weight(1f), unit = "s")
            HeaderCell("Data", Modifier.weight(1f), unit = "KB")
            HeaderCell("Latency", Modifier.weight(1f), unit = "ms")
            HeaderCell("R1", Modifier.width(MarkColumn), align = TextAlign.Center)
            HeaderCell("R2", Modifier.width(MarkColumn), align = TextAlign.Center)
        }
        HorizontalDivider(color = colors.outline)
        if (rows.isEmpty() && pendingIndex == null) {
            Text(
                text = "No trials yet",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
                modifier = Modifier.padding(KonekSpace.lg)
            )
        }
        rows.forEachIndexed { i, row ->
            TrialTableRow(row)
            if (i < rows.lastIndex || pendingIndex != null) {
                HorizontalDivider(color = colors.outline, modifier = Modifier.padding(horizontal = KonekSpace.lg))
            }
        }
        if (pendingIndex != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = KonekSpace.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BodyCell("$pendingIndex", Modifier.width(IndexColumn), color = colors.muted)
                BodyCell("Checking…", Modifier.weight(1f), color = colors.muted)
            }
        }
        Spacer(Modifier.height(KonekSpace.xs))
    }
}

@Composable
private fun TrialTableRow(row: TrialRow) {
    val colors = KonekTheme.colors
    val ok = row.outcome == CheckOutcome.SUCCESS
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = KonekSpace.lg)
            .semantics(mergeDescendants = true) {
                contentDescription = "Trial ${row.index}: ${trialSpoken(row)}. " +
                    "R1 ${if (row.passesR1) "pass" else "fail"}, R2 ${if (row.passesR2) "pass" else "fail"}."
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        BodyCell("${row.index}", Modifier.width(IndexColumn), color = colors.muted)
        BodyCell(String.format(Locale.US, "%.1f", row.durationMs / 1000.0), Modifier.weight(1f))
        if (ok) {
            BodyCell(row.dataUsedKb?.let { String.format(Locale.US, "%.1f", it) } ?: "–", Modifier.weight(1f))
            BodyCell(row.latencyMs?.toString() ?: "–", Modifier.weight(1f))
        } else {
            BodyCell(row.outcome.label, Modifier.weight(2f), color = colors.poor)
        }
        Box(Modifier.width(MarkColumn), contentAlignment = Alignment.Center) { PassMark(row.passesR1) }
        Box(Modifier.width(MarkColumn), contentAlignment = Alignment.Center) { PassMark(row.passesR2) }
    }
}

/** Column name with its unit on a second line, so every header has the same two-line shape. */
@Composable
private fun HeaderCell(
    text: String,
    modifier: Modifier,
    unit: String? = null,
    align: TextAlign = TextAlign.Start
) {
    Text(
        text = if (unit != null) "$text\n$unit" else text,
        style = MaterialTheme.typography.labelSmall,
        color = KonekTheme.colors.muted,
        textAlign = align,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun BodyCell(text: String, modifier: Modifier, color: Color = KonekTheme.colors.ink) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.tabular(),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** "3.2 seconds, 6.1 KB, 52 ms latency" or "7.8 seconds, No internet" for screen readers. */
private fun trialSpoken(row: TrialRow): String {
    val parts = mutableListOf(String.format(Locale.US, "%.1f seconds", row.durationMs / 1000.0))
    if (row.outcome == CheckOutcome.SUCCESS) {
        row.dataUsedKb?.let { parts += String.format(Locale.US, "%.1f KB", it) }
        row.latencyMs?.let { parts += "$it ms latency" }
    } else {
        parts += row.outcome.label
    }
    return parts.joinToString(", ")
}

/** Check in the good tone or cross in the poor tone, on its field disc. */
@Composable
private fun PassMark(passed: Boolean) {
    val colors = KonekTheme.colors
    Box(
        modifier = Modifier
            .size(24.dp)
            .background(if (passed) colors.goodField else colors.poorField, KonekShape.Pill),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (passed) Icons.Rounded.Check else Icons.Rounded.Close,
            contentDescription = null,
            tint = if (passed) colors.good else colors.poor,
            modifier = Modifier.size(16.dp)
        )
    }
}

private fun seconds(ms: Long?): String =
    ms?.let { String.format(Locale.US, "%.1f", it / 1000.0) } ?: "–"

private fun kb(value: Double?): String =
    value?.let { String.format(Locale.US, "%.1f", it) } ?: "–"
