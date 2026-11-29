package app.konek.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.konek.domain.ConnectionGrade
import app.konek.ui.theme.KonekShape
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.balanced
import app.konek.ui.theme.tabular

/*
 * Konek "Signal field" component kit. Screens compose these instead of hand-rolling
 * Surfaces. Rules (see DESIGN.md): tonal layers instead of borders, one primary button
 * per screen, Material type roles only, 48dp minimum touch targets, press scale 0.96.
 */

// ---------- Grade color helpers ----------

/** Strong hue for marks, icons, arcs. */
@Composable
fun ConnectionGrade.tone(): Color = when (this) {
    ConnectionGrade.GOOD -> KonekTheme.colors.good
    ConnectionGrade.FAIR -> KonekTheme.colors.fair
    ConnectionGrade.POOR -> KonekTheme.colors.poor
}

/** Full-bleed field color for verdict panels and chips. */
@Composable
fun ConnectionGrade.field(): Color = when (this) {
    ConnectionGrade.GOOD -> KonekTheme.colors.goodField
    ConnectionGrade.FAIR -> KonekTheme.colors.fairField
    ConnectionGrade.POOR -> KonekTheme.colors.poorField
}

/** Text/icon color placed on [field]. */
@Composable
fun ConnectionGrade.onField(): Color = when (this) {
    ConnectionGrade.GOOD -> KonekTheme.colors.onGoodField
    ConnectionGrade.FAIR -> KonekTheme.colors.onFairField
    ConnectionGrade.POOR -> KonekTheme.colors.onPoorField
}

// ---------- Buttons ----------

/** The single primary action of a screen: full-width 56dp pill in Koni orange. */
@Composable
fun KonekPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    strongHaptic: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    Button(
        onClick = {
            haptics.performHapticFeedback(
                if (strongHaptic) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
            onClick()
        },
        enabled = enabled,
        shape = KonekShape.Pill,
        interactionSource = source,
        colors = ButtonDefaults.buttonColors(
            containerColor = KonekTheme.colors.primary,
            contentColor = KonekTheme.colors.onPrimary,
            disabledContainerColor = KonekTheme.colors.surfaceHigh,
            disabledContentColor = KonekTheme.colors.muted
        ),
        contentPadding = PaddingValues(horizontal = KonekSpace.xl),
        modifier = modifier
            .heightIn(min = 56.dp)
            .konekPressScale(0.96f, source)
    ) {
        ButtonContent(text, icon)
    }
}

/** Secondary action: tonal pill on surfaceHigh. */
@Composable
fun KonekSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = KonekTheme.colors.surfaceHigh,
    contentColor: Color = KonekTheme.colors.ink
) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    FilledTonalButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        shape = KonekShape.Pill,
        interactionSource = source,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = KonekSpace.xl),
        modifier = modifier
            .heightIn(min = 56.dp)
            .konekPressScale(0.96f, source)
    ) {
        ButtonContent(text, icon)
    }
}

/** Low-emphasis inline action (e.g. "Change", "See all"). */
@Composable
fun KonekTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = KonekTheme.colors.primaryText
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = color)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun RowScope.ButtonContent(text: String, icon: ImageVector?) {
    if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(KonekSpace.sm))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** 48dp circular icon button on a tonal disc (back, close, share, info). */
@Composable
fun KonekIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = KonekTheme.colors.surfaceHigh,
    tint: Color = KonekTheme.colors.ink
) {
    val haptics = LocalHapticFeedback.current
    IconButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(containerColor)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

// ---------- Structure ----------

/**
 * Screen header. Title in headlineMedium, optional back button and trailing actions.
 * Top-level tab screens pass no [onBack].
 */
@Composable
fun KonekTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = KonekSpace.gutter, vertical = KonekSpace.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            KonekIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            Spacer(Modifier.width(KonekSpace.md))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = if (onBack != null) MaterialTheme.typography.titleLarge
                else MaterialTheme.typography.headlineMedium,
                color = KonekTheme.colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.balanced(),
                    color = KonekTheme.colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm),
            verticalAlignment = Alignment.CenterVertically,
            content = actions
        )
    }
}

/** Section heading: titleMedium, more space above than below. */
@Composable
fun KonekSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = KonekSpace.xl, bottom = KonekSpace.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = KonekTheme.colors.ink,
            modifier = Modifier.weight(1f)
        )
        trailing()
    }
}

/**
 * Tonal grouped surface for lists of rows. No border: separation comes from the
 * surface/background tone step. Place [KonekListRow]s inside; dividers are drawn by
 * [KonekListRow] when `showDivider = true`.
 */
@Composable
fun KonekGroup(
    modifier: Modifier = Modifier,
    color: Color = KonekTheme.colors.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = KonekShape.Group,
        color = color,
        contentColor = KonekTheme.colors.ink,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * A 56dp+ list row: optional leading icon disc, title/supporting text, trailing slot.
 * Titles wrap to [titleMaxLines] rather than truncating; [below] sits under the supporting
 * text (e.g. a status chip that would crowd the trailing slot on a narrow phone).
 */
@Composable
fun KonekListRow(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = KonekTheme.colors.ink,
    leadingContainer: Color = KonekTheme.colors.surfaceHigh,
    showDivider: Boolean = false,
    titleMaxLines: Int = 2,
    supportingMaxLines: Int = 2,
    onClick: (() -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .heightIn(min = 56.dp)
                .padding(horizontal = KonekSpace.lg, vertical = KonekSpace.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(leadingContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(leadingIcon, contentDescription = null, tint = leadingTint, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(KonekSpace.md))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = KonekTheme.colors.ink,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall.balanced(),
                        color = KonekTheme.colors.muted,
                        maxLines = supportingMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (below != null) {
                    Spacer(Modifier.height(KonekSpace.xs))
                    below()
                }
            }
            Spacer(Modifier.width(KonekSpace.md))
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
        if (showDivider) {
            HorizontalDivider(
                color = KonekTheme.colors.outline,
                modifier = Modifier.padding(start = if (leadingIcon != null) 68.dp else KonekSpace.lg)
            )
        }
    }
}

// ---------- Small parts ----------

/** Grade label on its field color (e.g. "Good"). */
@Composable
fun GradeChip(grade: ConnectionGrade, modifier: Modifier = Modifier, label: String = grade.label) {
    Box(
        modifier = modifier
            .clip(KonekShape.Pill)
            .background(grade.field())
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = grade.onField(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Neutral pill label (status, network, "Uses no data"). */
@Composable
fun KonekPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    container: Color = KonekTheme.colors.surfaceHigh,
    content: Color = KonekTheme.colors.ink,
    selected: Boolean = false,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val bg = if (selected) KonekTheme.colors.inverse else container
    val fg = if (selected) KonekTheme.colors.onInverse else content
    Row(
        modifier = modifier
            .clip(KonekShape.Pill)
            .background(bg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = if (compact) 24.dp else 36.dp)
            .padding(horizontal = if (compact) KonekSpace.sm else KonekSpace.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium)
                .copy(fontFeatureSettings = "tnum"),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Metric tile: label over a tabular value with unit. Optional tap (e.g. open explainer).
 * Value and unit are one line that never wraps apart ("1240 ms"); when a long value meets a
 * narrow tile and a large font, the line scales down to fit (no lower than 70 %) instead of
 * clipping or breaking the unit onto two lines.
 */
@Composable
fun KonekMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    valueColor: Color = KonekTheme.colors.ink,
    container: Color = KonekTheme.colors.surface,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(KonekShape.Tile)
            .background(container)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = KonekSpace.md, vertical = KonekSpace.md)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = KonekTheme.colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        MetricValueLine(value = value, unit = unit, valueColor = valueColor)
    }
}

/** "1240 ms" on one line, shrunk only as far as needed to fit the tile width. */
@Composable
private fun MetricValueLine(value: String, unit: String?, valueColor: Color) {
    val valueStyle = MaterialTheme.typography.headlineSmall.tabular()
    val unitStyle = MaterialTheme.typography.labelMedium
    val unitColor = KonekTheme.colors.muted
    val measurer = rememberTextMeasurer()

    fun line(scale: Float): AnnotatedString = buildAnnotatedString {
        withStyle(SpanStyle(fontSize = valueStyle.fontSize * scale)) { append(value) }
        if (unit != null) {
            withStyle(SpanStyle(fontSize = unitStyle.fontSize * scale, fontWeight = unitStyle.fontWeight, color = unitColor)) {
                append("\u00A0")
                append(unit)
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val maxWidth = constraints.maxWidth
        val scale = remember(value, unit, maxWidth, valueStyle, unitStyle) {
            var s = 1f
            while (s > MinMetricScale &&
                measurer.measure(line(s), valueStyle, softWrap = false, maxLines = 1).size.width > maxWidth
            ) {
                s -= 0.05f
            }
            s.coerceAtLeast(MinMetricScale)
        }
        Text(
            text = line(scale),
            style = valueStyle,
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private const val MinMetricScale = 0.7f

/** Empty state: Koni + title + body + optional action. Used on every list screen. */
@Composable
fun KonekEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    mood: KoniMood = KoniMood.WAVE,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = KonekSpace.xl, vertical = KonekSpace.xxl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KoniAvatar(mood = mood, size = 132.dp, interactive = false)
        Spacer(Modifier.height(KonekSpace.lg))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = KonekTheme.colors.ink,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(KonekSpace.xs))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = KonekTheme.colors.muted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(KonekSpace.xl))
            KonekSecondaryButton(text = actionText, onClick = onAction)
        }
    }
}

/**
 * Themed Material 3 confirm dialog. [destructive] colors the confirm action with the poor tone.
 */
@Composable
fun KonekConfirmDialog(
    title: String,
    body: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    dismissText: String = "Cancel"
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = KonekTheme.colors.surface,
        titleContentColor = KonekTheme.colors.ink,
        textContentColor = KonekTheme.colors.muted,
        shape = KonekShape.Group,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            KonekTextButton(
                text = confirmText,
                onClick = onConfirm,
                color = if (destructive) KonekTheme.colors.poor else KonekTheme.colors.primaryText
            )
        },
        dismissButton = {
            KonekTextButton(text = dismissText, onClick = onDismiss, color = KonekTheme.colors.ink)
        }
    )
}
