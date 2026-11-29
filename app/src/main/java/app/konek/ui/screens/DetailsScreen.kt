package app.konek.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.konek.domain.ConnectionGrade
import app.konek.domain.NetworkSnapshot
import app.konek.domain.ProbeMetrics
import app.konek.ui.components.GradeChip
import app.konek.ui.components.KonekConfirmDialog
import app.konek.ui.components.KonekGroup
import app.konek.ui.components.KonekListRow
import app.konek.ui.components.KonekMetricTile
import app.konek.ui.components.KonekPill
import app.konek.ui.components.KonekSecondaryButton
import app.konek.ui.components.KonekSectionTitle
import app.konek.ui.components.KonekStaggeredItem
import app.konek.ui.components.KonekTopBar
import app.konek.ui.theme.KonekShape
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.tabular
import java.util.Locale

/**
 * Network tab: live Wi-Fi and mobile data readings (zero data), one-tap permission chips, the
 * last check's metrics, the IP address, links to the Switch log and the Test lab, and the
 * App & data utilities.
 *
 * @param testLabStatus optional live status for the Test lab row (e.g. "Running · trial 4 of 10").
 */
@Composable
fun DetailsScreen(
    snapshot: NetworkSnapshot,
    hasLocationPermission: Boolean,
    hasPhonePermission: Boolean,
    lastMetrics: ProbeMetrics?,
    lastCheckLabel: String?,
    todaySwitchCount: Int,
    onPermissionsUpdated: () -> Unit,
    onRunCheck: () -> Unit,
    onOpenSwitchLog: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onClearAllSpots: () -> Unit,
    onClearAllSwitchLogs: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenTrials: () -> Unit = {},
    onClearHistory: () -> Unit = {},
    testLabStatus: String? = null
) {
    val colors = KonekTheme.colors
    val haptics = LocalHapticFeedback.current
    var showClearSpotsConfirm by remember { mutableStateOf(false) }
    var showClearLogsConfirm by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onPermissionsUpdated()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        KonekTopBar(
            title = "Network",
            subtitle = "Last check: ${lastCheckLabel ?: "none yet"}"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KonekSpace.gutter)
                .padding(bottom = KonekSpace.xl)
        ) {
            // Wi-Fi
            KonekStaggeredItem(index = 0) {
                KonekGroup(modifier = Modifier.padding(top = KonekSpace.sm)) {
                    TransportHeader(icon = Icons.Rounded.Wifi, title = "Wi-Fi", isInUse = snapshot.isWifiInUse)
                    SignalRow(label = "Signal (RSSI)", dbm = snapshot.wifiRssiDbm, isCellular = false)
                    InfoRow(label = "Band", value = snapshot.wifiBand ?: "N/A", tabular = true)
                    InfoRow(
                        label = "Link speed",
                        value = snapshot.linkSpeedMbps?.let { "$it Mbps" } ?: "N/A",
                        tabular = true
                    )
                    InfoRow(label = "Wi-Fi standard", value = snapshot.wifiStandard ?: "N/A")
                    InfoRow(
                        label = "Internet access",
                        value = if (snapshot.isWifiInUse && snapshot.hasInternet) "Yes" else "No"
                    )
                    PermissionRow(
                        label = "Wi-Fi name",
                        value = wrappableName(snapshot.wifiSsid).ifBlank { "Hidden (needs Location)" },
                        needsPermission = !hasLocationPermission,
                        showDivider = false,
                        onGrantClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
                        }
                    )
                }
            }

            // Mobile data
            KonekStaggeredItem(index = 1) {
                KonekGroup(modifier = Modifier.padding(top = KonekSpace.md)) {
                    TransportHeader(
                        icon = Icons.Rounded.SignalCellularAlt,
                        title = "Mobile data",
                        isInUse = snapshot.isMobileInUse
                    )
                    PermissionRow(
                        label = "Network type",
                        value = snapshot.mobileNetworkType
                            ?: if (!hasPhonePermission) "Needs Phone permission" else "N/A",
                        needsPermission = !hasPhonePermission,
                        onGrantClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            permissionLauncher.launch(arrayOf(Manifest.permission.READ_PHONE_STATE))
                        }
                    )
                    SignalRow(
                        label = "Signal (RSRP)",
                        dbm = snapshot.mobileRsrpDbm,
                        isCellular = true,
                        showDivider = false
                    )
                }
            }

            // Last check
            KonekStaggeredItem(index = 2) {
                Column {
                    KonekSectionTitle(text = "Last check")
                    if (lastMetrics != null) {
                        // 2 x 2 so "202 ms" and "18.4 KB" keep their units on a 360dp phone.
                        Column(verticalArrangement = Arrangement.spacedBy(KonekSpace.sm)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)) {
                                KonekMetricTile("Latency", "${lastMetrics.latencyMs}", unit = "ms", modifier = Modifier.weight(1f))
                                KonekMetricTile("Jitter", "${lastMetrics.jitterMs}", unit = "ms", modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)) {
                                KonekMetricTile(
                                    "Lost",
                                    "${lastMetrics.failedCount}/${lastMetrics.totalRequests}",
                                    modifier = Modifier.weight(1f)
                                )
                                KonekMetricTile(
                                    "Data used",
                                    String.format(Locale.US, "%.1f", lastMetrics.dataUsedKb),
                                    unit = "KB",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        KonekGroup {
                            Column(Modifier.padding(KonekSpace.lg)) {
                                Text(
                                    text = "No checks yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                Text(
                                    text = "A check takes about 5 seconds and measures latency, jitter, lost requests and data used.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.muted
                                )
                                Spacer(Modifier.height(KonekSpace.md))
                                KonekSecondaryButton(text = "Run a check", onClick = onRunCheck)
                            }
                        }
                    }
                }
            }

            // IP, Switch log, Test lab
            KonekStaggeredItem(index = 3) {
                KonekGroup(modifier = Modifier.padding(top = KonekSpace.xl)) {
                    KonekListRow(
                        title = "IP address",
                        supporting = snapshot.ipAddress.ifBlank { "Unavailable" },
                        leadingIcon = Icons.Rounded.Lan,
                        showDivider = true
                    )
                    KonekListRow(
                        title = "Switch log",
                        supporting = "$todaySwitchCount ${if (todaySwitchCount == 1) "switch" else "switches"} today",
                        leadingIcon = Icons.Rounded.SwapHoriz,
                        showDivider = true,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenSwitchLog()
                        }
                    ) { Chevron() }
                    KonekListRow(
                        title = "Test lab",
                        supporting = testLabStatus ?: "Run 10 trials for R1/R2 evidence",
                        leadingIcon = Icons.Rounded.Science,
                        leadingTint = colors.onPrimaryField,
                        leadingContainer = colors.primaryField,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenTrials()
                        }
                    ) { Chevron() }
                }
            }

            // App & data
            KonekStaggeredItem(index = 4) {
                Column {
                    KonekSectionTitle(text = "App & data")
                    KonekGroup {
                        val bothGranted = hasLocationPermission && hasPhonePermission
                        KonekListRow(
                            title = "Optional permissions",
                            supporting = if (bothGranted) "Phone & Location granted"
                            else "Allow Wi-Fi name and LTE/5G detection",
                            leadingIcon = Icons.Rounded.Security,
                            showDivider = true,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_PHONE_STATE,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            }
                        ) { Chevron() }
                        KonekListRow(
                            title = "Replay onboarding",
                            supporting = "Meet Koni and review how Konek works",
                            leadingIcon = Icons.Rounded.RestartAlt,
                            showDivider = true,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onReplayOnboarding()
                            }
                        ) { Chevron() }
                        DestructiveRow(
                            title = "Clear saved spots",
                            supporting = "Remove every saved building spot",
                            showDivider = true,
                            onClick = { showClearSpotsConfirm = true }
                        )
                        DestructiveRow(
                            title = "Clear switch log",
                            supporting = "Delete recorded Wi-Fi and mobile handoffs",
                            showDivider = true,
                            onClick = { showClearLogsConfirm = true }
                        )
                        DestructiveRow(
                            title = "Clear check history",
                            supporting = "Delete every recorded check and trial run",
                            showDivider = false,
                            onClick = { showClearHistoryConfirm = true }
                        )
                    }
                }
            }

            Text(
                text = "Konek v1.0 · Everything stays on your phone",
                style = MaterialTheme.typography.labelMedium,
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = KonekSpace.xl)
            )
        }
    }

    if (showClearSpotsConfirm) {
        KonekConfirmDialog(
            title = "Clear all saved spots?",
            body = "This removes every saved spot and building comparison stored on your phone.",
            confirmText = "Clear spots",
            onConfirm = {
                showClearSpotsConfirm = false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClearAllSpots()
            },
            destructive = true,
            onDismiss = { showClearSpotsConfirm = false }
        )
    }

    if (showClearLogsConfirm) {
        KonekConfirmDialog(
            title = "Clear switch log?",
            body = "This deletes all recorded Wi-Fi and mobile data switch events from your phone.",
            confirmText = "Clear log",
            onConfirm = {
                showClearLogsConfirm = false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClearAllSwitchLogs()
            },
            destructive = true,
            onDismiss = { showClearLogsConfirm = false }
        )
    }

    if (showClearHistoryConfirm) {
        KonekConfirmDialog(
            title = "Clear check history?",
            body = "This deletes every recorded check, trial runs included. Saved spots and the switch log stay.",
            confirmText = "Clear history",
            onConfirm = {
                showClearHistoryConfirm = false
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClearHistory()
            },
            destructive = true,
            onDismiss = { showClearHistoryConfirm = false }
        )
    }
}

@Composable
private fun TransportHeader(icon: ImageVector, title: String, isInUse: Boolean) {
    val colors = KonekTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = KonekSpace.lg, vertical = KonekSpace.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(KonekSpace.sm))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            KonekPill(
                text = if (isInUse) "In use" else "Standby",
                container = if (isInUse) colors.goodField else colors.surfaceHigh,
                content = if (isInUse) colors.onGoodField else colors.muted
            )
        }
        RowDivider()
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = KonekTheme.colors.outline, modifier = Modifier.padding(start = KonekSpace.lg))
}

/**
 * Label left, value (or custom trailing content) right. 52dp min height. When the two cannot
 * share one line (a long Wi-Fi name, a large font) the value moves under the label instead of
 * being cut off.
 */
@Composable
private fun InfoRow(
    label: String,
    value: String? = null,
    tabular: Boolean = false,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = KonekTheme.colors
    Column {
        LabelValueLayout(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = KonekSpace.lg, vertical = KonekSpace.sm),
            label = {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            },
            value = {
                if (trailing != null) {
                    trailing()
                } else if (value != null) {
                    val style = MaterialTheme.typography.titleSmall
                    Text(
                        text = value,
                        style = if (tabular) style.tabular() else style,
                        color = colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        )
        if (showDivider) RowDivider()
    }
}

/**
 * Places [label] and [value] side by side (value right-aligned) when both fit on one line at
 * their natural width; otherwise stacks the value under the label, both start-aligned.
 */
@Composable
private fun LabelValueLayout(
    label: @Composable () -> Unit,
    value: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(contents = listOf(label, value), modifier = modifier) { (labelMeasurables, valueMeasurables), constraints ->
        val width = constraints.maxWidth
        val gap = KonekSpace.md.roundToPx()
        val labelM = labelMeasurables.first()
        val valueM = valueMeasurables.firstOrNull()
        val labelWidth = labelM.maxIntrinsicWidth(Constraints.Infinity)
        val valueWidth = valueM?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        val loose = Constraints(maxWidth = width)
        if (valueM == null || labelWidth + gap + valueWidth <= width) {
            val valueP = valueM?.measure(loose)
            val labelP = labelM.measure(Constraints(maxWidth = width - (valueP?.width ?: 0)))
            val height = maxOf(labelP.height, valueP?.height ?: 0, constraints.minHeight)
            layout(width, height) {
                labelP.place(0, (height - labelP.height) / 2)
                valueP?.place(width - valueP.width, (height - valueP.height) / 2)
            }
        } else {
            val labelP = labelM.measure(loose)
            val valueP = valueM.measure(loose)
            val spacing = KonekSpace.xs.roundToPx()
            val content = labelP.height + spacing + valueP.height
            val height = maxOf(content, constraints.minHeight)
            val top = (height - content) / 2
            layout(width, height) {
                labelP.place(0, top)
                valueP.place(0, top + labelP.height + spacing)
            }
        }
    }
}

@Composable
private fun SignalRow(label: String, dbm: Int?, isCellular: Boolean, showDivider: Boolean = true) {
    InfoRow(label = label, showDivider = showDivider) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KonekSpace.sm)
        ) {
            if (dbm != null) {
                val (quality, grade) = signalQuality(dbm, isCellular)
                GradeChip(grade = grade, label = quality)
            }
            Text(
                text = dbm?.let { "$it dBm" } ?: "N/A",
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = KonekTheme.colors.ink,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Lets a long network name like "PLDTHOMEFIBR_5G_A1B2C3D4" wrap after its underscores (via a
 * zero-width space) instead of being cut off with an ellipsis.
 */
private fun wrappableName(name: String): String = name.replace("_", "_\u200B")

private fun signalQuality(dbm: Int, isCellular: Boolean): Pair<String, ConnectionGrade> =
    if (!isCellular) {
        when {
            dbm >= -60 -> "Excellent" to ConnectionGrade.GOOD
            dbm >= -67 -> "Good" to ConnectionGrade.GOOD
            dbm >= -78 -> "Fair" to ConnectionGrade.FAIR
            else -> "Weak" to ConnectionGrade.POOR
        }
    } else {
        when {
            dbm >= -80 -> "Excellent" to ConnectionGrade.GOOD
            dbm >= -90 -> "Good" to ConnectionGrade.GOOD
            dbm >= -102 -> "Fair" to ConnectionGrade.FAIR
            else -> "Weak" to ConnectionGrade.POOR
        }
    }

@Composable
private fun PermissionRow(
    label: String,
    value: String,
    needsPermission: Boolean,
    onGrantClick: () -> Unit,
    showDivider: Boolean = true
) {
    val colors = KonekTheme.colors
    InfoRow(label = label, showDivider = showDivider) {
        if (needsPermission) {
            // 48dp touch target around a 36dp pill.
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(KonekShape.Pill)
                    .clickable(onClickLabel = "Grant permission", onClick = onGrantClick),
                contentAlignment = Alignment.Center
            ) {
                KonekPill(
                    text = "Grant permission",
                    container = colors.primaryField,
                    content = colors.onPrimaryField
                )
            }
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DestructiveRow(
    title: String,
    supporting: String,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val colors = KonekTheme.colors
    val haptics = LocalHapticFeedback.current
    KonekListRow(
        title = title,
        supporting = supporting,
        leadingIcon = Icons.Rounded.DeleteOutline,
        leadingTint = colors.poor,
        leadingContainer = colors.poorField,
        showDivider = showDivider,
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    ) { Chevron() }
}

@Composable
private fun Chevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = KonekTheme.colors.muted,
        modifier = Modifier.size(22.dp)
    )
}
