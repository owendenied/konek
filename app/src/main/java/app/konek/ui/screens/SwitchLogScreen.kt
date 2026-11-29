package app.konek.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.konek.domain.SwitchLogEntity
import app.konek.domain.formatDayGroup
import app.konek.ui.components.KonekEmptyState
import app.konek.ui.components.KonekGroup
import app.konek.ui.components.KonekListRow
import app.konek.ui.components.KonekPill
import app.konek.ui.components.KonekSectionTitle
import app.konek.ui.components.KonekStaggeredItem
import app.konek.ui.components.KonekTopBar
import app.konek.ui.components.KoniMood
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.keepTogether
import app.konek.ui.theme.tabular
import java.util.Locale

/**
 * Vertical handoff history: every Wi-Fi <-> mobile data switch with its IP change, gap time,
 * and status, grouped by day, plus a short note on why the IP changes (Mobile IP).
 */
@Composable
fun SwitchLogScreen(
    logs: List<SwitchLogEntity>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KonekTheme.colors
    val nowMs = remember(logs) { System.currentTimeMillis() }
    val groupedLogs = remember(logs, nowMs) {
        logs.groupBy { formatDayGroup(it.epochMs, nowMs) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        KonekTopBar(
            title = "Switch log",
            subtitle = "Wi-Fi ↔ mobile data handoffs",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = KonekSpace.gutter,
                end = KonekSpace.gutter,
                bottom = KonekSpace.xl
            )
        ) {
            if (logs.isEmpty()) {
                item(key = "empty") {
                    KonekEmptyState(
                        title = "No network switches yet",
                        body = "When your phone moves between Wi-Fi and mobile data, Konek writes down the old and new IP addresses and how long the gap was.",
                        mood = KoniMood.SWITCHED
                    )
                }
            } else {
                var sectionIndex = 0
                groupedLogs.forEach { (dayGroup, entries) ->
                    val index = sectionIndex++
                    item(key = "day_$dayGroup") {
                        KonekStaggeredItem(index = index) {
                            Column {
                                KonekSectionTitle(text = dayLabel(dayGroup))
                                KonekGroup {
                                    entries.forEachIndexed { i, log ->
                                        SwitchLogRow(log = log, showDivider = i < entries.lastIndex)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "why_ip") {
                Column {
                    KonekSectionTitle(text = "Why does the IP change?")
                    KonekGroup {
                        Text(
                            text = "Each network gives your phone a different address. Connections using the old address break, which is the problem Mobile IP was made to solve.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                            modifier = Modifier.padding(KonekSpace.lg)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchLogRow(log: SwitchLogEntity, showDivider: Boolean) {
    val colors = KonekTheme.colors
    val toMobile = !log.toNetwork.contains("wi", ignoreCase = true)
    val badge = log.statusBadge?.takeIf { it.isNotBlank() }
    // The arrow stays glued to the first address, so a wrapped line starts with the new IP.
    // The status chip sits under the text: in the trailing slot it squeezed the title and IPs
    // into "Wi-…" and "192.16" on a 360dp phone.
    KonekListRow(
        title = "${log.fromNetwork} → ${log.toNetwork}",
        supporting = "${log.fromIp}\u00A0→ ${log.toIp}\n${log.timeLabel}",
        leadingIcon = if (toMobile) Icons.Rounded.SignalCellularAlt else Icons.Rounded.Wifi,
        showDivider = showDivider,
        supportingMaxLines = 3,
        below = badge?.let { { StatusChip(it) } }
    ) {
        Text(
            text = keepTogether(formatGapShort(log.gapSeconds)),
            style = MaterialTheme.typography.titleSmall.tabular(),
            color = colors.ink
        )
    }
}

@Composable
private fun StatusChip(badge: String) {
    val colors = KonekTheme.colors
    val (container, content) = when {
        badge.contains("seamless", ignoreCase = true) -> colors.goodField to colors.onGoodField
        badge.contains("interrupt", ignoreCase = true) -> colors.fairField to colors.onFairField
        else -> colors.surfaceHigh to colors.ink
    }
    KonekPill(
        text = badge,
        container = container,
        content = content,
        compact = true
    )
}

/** "TODAY" -> "Today", "NOV 18" -> "Nov 18". */
private fun dayLabel(group: String): String =
    group.lowercase(Locale.US).split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { it.titlecase(Locale.US) }
    }

/** Compact gap for the list ("1.4 s"). */
private fun formatGapShort(gapSeconds: Double): String =
    if (gapSeconds <= 0.0) "0 s" else String.format(Locale.US, "%.1f s", gapSeconds)

fun formatGapSeconds(gapSeconds: Double): String {
    return if (gapSeconds <= 0.0) {
        "0 seconds"
    } else {
        String.format(Locale.US, "%.1f seconds", gapSeconds)
    }
}
