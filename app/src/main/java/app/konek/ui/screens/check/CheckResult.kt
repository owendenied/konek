package app.konek.ui.screens.check

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.konek.data.buildResultShareIntent
import app.konek.domain.ActivityType
import app.konek.domain.CheckEvaluation
import app.konek.domain.ConnectionGrade
import app.konek.ui.components.GradeChip
import app.konek.ui.components.KonekEaseOut
import app.konek.ui.components.KonekGroup
import app.konek.ui.components.KonekIconButton
import app.konek.ui.components.KonekMetricTile
import app.konek.ui.components.KonekPrimaryButton
import app.konek.ui.components.KonekSecondaryButton
import app.konek.ui.components.KonekSectionTitle
import app.konek.ui.components.KonekTextButton
import app.konek.ui.components.KonekTopBar
import app.konek.ui.components.KoniAvatar
import app.konek.ui.components.KoniMood
import app.konek.ui.components.field
import app.konek.ui.components.isReducedMotionEnabled
import app.konek.ui.components.onField
import app.konek.ui.screens.icon
import app.konek.ui.theme.KonekShape
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.balanced
import app.konek.ui.theme.keepTogether
import app.konek.ui.theme.metaLine
import app.konek.ui.theme.tabular
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CheckResultContent(
    evaluation: CheckEvaluation,
    lastCheckEpochMs: Long?,
    signalLevel: Float,
    onBack: () -> Unit,
    onOpenSaveSheet: () -> Unit,
    onOpenHotAndCold: () -> Unit,
    onCheckAgain: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(evaluation.overallScore, evaluation.timestampLabel) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    var explainerTopic by rememberSaveable { mutableStateOf<ExplainerTopic?>(null) }
    val isPoor = evaluation.overallGrade == ConnectionGrade.POOR
    val metrics = evaluation.metrics

    Column(Modifier.fillMaxSize()) {
        KonekTopBar(
            title = "Result",
            onBack = onBack,
            actions = {
                KonekIconButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "Share result",
                    onClick = {
                        runCatching {
                            context.startActivity(buildResultShareIntent(evaluation, lastCheckEpochMs))
                        }
                    }
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KonekSpace.gutter)
        ) {
            Spacer(Modifier.height(KonekSpace.xs))
            VerdictField(evaluation = evaluation, signalLevel = signalLevel)

            KonekSectionTitle("Every activity")
            KonekGroup {
                ActivityType.entries.forEachIndexed { index, activity ->
                    ActivityGradeRow(
                        activity = activity,
                        grade = evaluation.activityGrades[activity] ?: ConnectionGrade.POOR,
                        isPicked = activity == evaluation.pickedActivity,
                        showDivider = index < ActivityType.entries.lastIndex
                    )
                }
            }

            KonekSectionTitle("The numbers")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)
            ) {
                KonekMetricTile(
                    label = "Latency",
                    value = metrics.latencyMs.toString(),
                    unit = "ms",
                    onClick = { explainerTopic = ExplainerTopic.LATENCY },
                    modifier = Modifier.weight(1f)
                )
                KonekMetricTile(
                    label = "Jitter",
                    value = metrics.jitterMs.toString(),
                    unit = "ms",
                    onClick = { explainerTopic = ExplainerTopic.JITTER },
                    modifier = Modifier.weight(1f)
                )
                KonekMetricTile(
                    label = "Lost",
                    value = "${metrics.failedCount}/${metrics.totalRequests}",
                    onClick = { explainerTopic = ExplainerTopic.LOST },
                    modifier = Modifier.weight(1f)
                )
            }
            KonekTextButton(
                text = "What do these numbers mean?",
                onClick = { explainerTopic = ExplainerTopic.LATENCY },
                modifier = Modifier.padding(top = KonekSpace.xs)
            )
            Text(
                text = metaLine(
                    String.format(Locale.US, "Data used %.1f KB", metrics.dataUsedKb),
                    "Checked ${evaluation.timestampLabel}"
                ),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = KonekTheme.colors.muted,
                modifier = Modifier.padding(horizontal = KonekSpace.md)
            )

            Spacer(Modifier.height(KonekSpace.xl))
            if (!isPoor) {
                KonekPrimaryButton(
                    text = "Save this spot",
                    onClick = onOpenSaveSheet,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(KonekSpace.sm))
                KonekSecondaryButton(
                    text = "Find a better spot",
                    onClick = onOpenHotAndCold,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                KonekPrimaryButton(
                    text = "Find a better spot",
                    onClick = onOpenHotAndCold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(KonekSpace.sm))
                KonekSecondaryButton(
                    text = "Check again",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCheckAgain()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(KonekSpace.xl))
        }
    }

    val topic = explainerTopic
    if (topic != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { explainerTopic = null },
            sheetState = sheetState,
            containerColor = KonekTheme.colors.surface,
            contentColor = KonekTheme.colors.ink,
            scrimColor = KonekTheme.colors.scrim,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = { BottomSheetDefaults.DragHandle(color = KonekTheme.colors.outline) }
        ) {
            MetricsExplainerContent(
                evaluation = evaluation,
                highlight = topic,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        }
    }
}

/**
 * The verdict field: the picked activity's grade fills the panel. Rises in once
 * (12dp + fade, 240ms ease-out); reduced motion fades only; inspection shows the end state.
 */
@Composable
private fun VerdictField(evaluation: CheckEvaluation, signalLevel: Float) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val inspection = LocalInspectionMode.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val progress = remember { Animatable(if (inspection) 1f else 0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = if (reducedMotion) 160 else 240, easing = KonekEaseOut))
    }
    val risePx = with(density) { 12.dp.toPx() }

    val grade = evaluation.pickedGrade
    val onField = grade.onField()
    val koniMood = when (grade) {
        ConnectionGrade.GOOD -> KoniMood.GOOD
        ConnectionGrade.FAIR -> KoniMood.FAIR
        ConnectionGrade.POOR -> KoniMood.POOR
    }
    val snapshot = evaluation.networkSnapshot

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = progress.value
                translationY = if (reducedMotion) 0f else (1f - progress.value) * risePx
            }
            .clip(KonekShape.Field)
            .background(grade.field())
            .padding(start = KonekSpace.xl, end = KonekSpace.lg, top = KonekSpace.xl, bottom = KonekSpace.lg)
    ) {
        Text(
            text = verdictSentence(evaluation.pickedActivity, grade),
            style = MaterialTheme.typography.headlineLarge.balanced(),
            color = onField,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(KonekSpace.sm))
        Text(
            text = verdictReasonLine(evaluation),
            style = MaterialTheme.typography.bodyLarge.tabular().balanced(),
            color = onField
        )
        Spacer(Modifier.height(KonekSpace.lg))
        // Score with its "/100 overall" caption stacked beside it, Koni at the end. The stack
        // is two short lines by design so it never wraps unpredictably on a narrow phone.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = evaluation.overallScore.toString(),
                style = MaterialTheme.typography.displayLarge.tabular(),
                color = onField,
                maxLines = 1,
                modifier = Modifier.semantics {
                    contentDescription = "Overall score ${evaluation.overallScore} out of 100"
                }
            )
            Spacer(Modifier.width(KonekSpace.sm))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics { }
            ) {
                Text(
                    text = "/100",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = onField,
                    maxLines = 1
                )
                Text(
                    text = "overall",
                    style = MaterialTheme.typography.labelLarge,
                    color = onField,
                    maxLines = 1
                )
            }
            KoniAvatar(
                mood = koniMood,
                size = 88.dp,
                signalLevel = signalLevel,
                probeProgress = 100f
            )
        }
        Spacer(Modifier.height(KonekSpace.xs))
        Row(
            modifier = Modifier
                .clip(KonekShape.Pill)
                .background(onField.copy(alpha = 0.1f))
                .heightIn(min = 32.dp)
                .padding(horizontal = KonekSpace.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (snapshot.isMobileInUse && !snapshot.isWifiInUse) {
                    Icons.Rounded.SignalCellularAlt
                } else {
                    Icons.Rounded.Wifi
                },
                contentDescription = null,
                tint = onField,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = snapshot.transportLabel(),
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = onField,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActivityGradeRow(
    activity: ActivityType,
    grade: ConnectionGrade,
    isPicked: Boolean,
    showDivider: Boolean
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = KonekSpace.lg, vertical = KonekSpace.md)
                .semantics(mergeDescendants = true) { },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isPicked) KonekTheme.colors.primaryField else KonekTheme.colors.surfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = activity.icon(),
                    contentDescription = null,
                    tint = if (isPicked) KonekTheme.colors.onPrimaryField else KonekTheme.colors.ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(KonekSpace.md))
            Column(Modifier.weight(1f)) {
                // One text so "(estimate)" wraps under the name instead of being clipped.
                val muted = KonekTheme.colors.muted
                val bodySmall = MaterialTheme.typography.bodySmall
                Text(
                    text = buildAnnotatedString {
                        append(keepTogether(activity.label))
                        if (activity.isEstimate) {
                            withStyle(
                                SpanStyle(
                                    color = muted,
                                    fontSize = bodySmall.fontSize,
                                    fontWeight = bodySmall.fontWeight
                                )
                            ) { append(" (estimate)") }
                        }
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = KonekTheme.colors.ink,
                    maxLines = 2
                )
                if (isPicked) {
                    Text(
                        text = "Your pick",
                        style = MaterialTheme.typography.labelMedium,
                        color = KonekTheme.colors.primaryText
                    )
                }
            }
            Spacer(Modifier.width(KonekSpace.md))
            GradeChip(grade = grade)
        }
        if (showDivider) {
            HorizontalDivider(color = KonekTheme.colors.outline, modifier = Modifier.padding(start = 68.dp))
        }
    }
}
