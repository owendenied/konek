package com.group5.konek.ui.screens.check

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SignalCellularOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.CheckEvaluation
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.OfflineReason
import com.group5.konek.ui.components.KonekGroup
import com.group5.konek.ui.components.KonekPill
import com.group5.konek.ui.components.KonekPrimaryButton
import com.group5.konek.ui.components.KonekSecondaryButton
import com.group5.konek.ui.components.KonekSectionTitle
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMiniBadge
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.theme.KonekSpace
import com.group5.konek.ui.theme.KonekTheme
import com.group5.konek.ui.theme.tabular

// ---------- Copy helpers ----------

/** Short label that fits a 58dp activity tile at 360dp screen width. */
internal val ActivityType.shortLabel: String
    get() = when (this) {
        ActivityType.MESSAGING -> "Chat"
        ActivityType.ONLINE_QUIZ -> "Quiz"
        ActivityType.VIDEO_CALL -> "Video"
        ActivityType.MOBILE_GAMES -> "Games"
        ActivityType.SUBMIT_FILE -> "Upload"
    }

/** Activity phrased for "Checking for ..." and "Good for ..." ("your online quiz", "video calls"). */
internal val ActivityType.forPhrase: String
    get() = when (this) {
        ActivityType.MESSAGING -> "messaging"
        ActivityType.ONLINE_QUIZ -> "your online quiz"
        ActivityType.VIDEO_CALL -> "video calls"
        ActivityType.MOBILE_GAMES -> "mobile games"
        ActivityType.SUBMIT_FILE -> "submitting a file"
    }

/** Verdict sentence for the picked activity, led by the grade ("Good for your online quiz"). */
internal fun verdictSentence(activity: ActivityType, grade: ConnectionGrade): String = when (grade) {
    ConnectionGrade.GOOD -> "Good for ${activity.forPhrase}"
    ConnectionGrade.FAIR -> when (activity) {
        ActivityType.MESSAGING -> "Fair for messaging, replies may lag"
        ActivityType.SUBMIT_FILE -> "Fair for uploads, expect it to be slow"
        else -> "Fair for ${activity.forPhrase}, expect some lag"
    }
    ConnectionGrade.POOR -> "Poor for ${activity.forPhrase}"
}

/** "Wi-Fi 5 GHz" / "Mobile data LTE" transport label for a finished check. */
internal fun NetworkSnapshot.transportLabel(): String = when {
    isWifiInUse && !wifiBand.isNullOrBlank() -> "Wi-Fi $wifiBand"
    isWifiInUse -> "Wi-Fi"
    isMobileInUse && !mobileNetworkType.isNullOrBlank() -> "Mobile data $mobileNetworkType"
    isMobileInUse -> "Mobile data"
    else -> transport
}

/** Header status icon for the current network state. */
internal fun NetworkSnapshot.statusIcon(): ImageVector = when {
    offlineReason == OfflineReason.AIRPLANE_MODE -> Icons.Rounded.AirplanemodeActive
    offlineReason == OfflineReason.NO_SIGNAL -> Icons.Rounded.SignalCellularOff
    !isConnected || !hasInternet || offlineReason != OfflineReason.NONE -> Icons.Rounded.WifiOff
    isMobileInUse -> Icons.Rounded.SignalCellularAlt
    else -> Icons.Rounded.Wifi
}

/** Offline reason the Idle screen should explain, deriving one when the system reports none. */
internal fun NetworkSnapshot.effectiveOfflineReason(): OfflineReason = when {
    offlineReason != OfflineReason.NONE -> offlineReason
    !isConnected -> OfflineReason.NO_SIGNAL
    !hasInternet -> OfflineReason.CAPTIVE_OR_NO_INTERNET
    else -> OfflineReason.NONE
}

/** Probe bar thresholds (ms) shared by the live bars: <=120 good, <=250 fair, else poor. */
internal fun rttGrade(rttMs: Int): ConnectionGrade = when {
    rttMs <= 120 -> ConnectionGrade.GOOD
    rttMs <= 250 -> ConnectionGrade.FAIR
    else -> ConnectionGrade.POOR
}

/** Balanced line breaking for multi-line headlines (no one-word orphans). */
internal fun TextStyle.balanced(): TextStyle = copy(lineBreak = LineBreak.Heading)

// ---------- Settings intents (unchanged behavior) ----------

internal fun openInternetConnectivityPanel(context: Context, preferWifiSettings: Boolean = false) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(panelIntent) }.isSuccess) return
    }
    val fallbackAction = if (preferWifiSettings) {
        Settings.ACTION_WIFI_SETTINGS
    } else {
        Settings.ACTION_WIRELESS_SETTINGS
    }
    val fallbackIntent = Intent(fallbackAction).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(fallbackIntent) }
        .onFailure {
            val wifiIntent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(wifiIntent) }
        }
}

internal fun openAirplaneModeSettings(context: Context) {
    val airplaneIntent = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(airplaneIntent) }
        .onFailure { openInternetConnectivityPanel(context) }
}

internal fun openWifiSettings(context: Context) {
    val wifiIntent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(wifiIntent) }
        .onFailure { openInternetConnectivityPanel(context, preferWifiSettings = true) }
}

// ---------- Shared layout ----------

/**
 * Full-height layout: [top] at the top, [bottom] pinned in the thumb zone, and [middle]
 * vertically centered in the space between (scrolling when the screen is too short).
 */
@Composable
internal fun CheckFillColumn(
    top: @Composable () -> Unit,
    middle: @Composable ColumnScope.() -> Unit,
    bottom: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        top()
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val minHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minHeight)
                    .padding(horizontal = KonekSpace.gutter, vertical = KonekSpace.sm),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                content = middle
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KonekSpace.gutter)
                .padding(top = KonekSpace.sm, bottom = KonekSpace.lg),
            content = bottom
        )
    }
}

/** Brand row: Koni badge + "Konek" wordmark, and the tappable network status pill. */
@Composable
internal fun CheckTopRow(
    snapshot: NetworkSnapshot,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = KonekSpace.gutter, end = KonekSpace.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KoniMiniBadge(size = 32.dp)
        Spacer(Modifier.width(KonekSpace.sm))
        Text(
            text = "Konek",
            style = MaterialTheme.typography.headlineSmall,
            color = KonekTheme.colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.weight(1f))
        KonekPill(
            text = snapshot.statusPillText(),
            icon = snapshot.statusIcon(),
            onClick = onOpenDetails,
            modifier = Modifier.minimumInteractiveComponentSize()
        )
    }
}

/** One numbered "Things to try" row. */
@Composable
private fun TipRow(number: Int, text: String, showDivider: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = KonekSpace.lg, vertical = KonekSpace.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(KonekTheme.colors.surfaceHigh, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = KonekTheme.colors.ink
                )
            }
            Spacer(Modifier.width(KonekSpace.md))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = KonekTheme.colors.ink,
                modifier = Modifier.weight(1f)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = KonekTheme.colors.outline,
                modifier = Modifier.padding(start = 60.dp)
            )
        }
    }
}

/**
 * Shared template for NoInternet / NoConnection / Switched / Error: brand row, one Koni,
 * headline + muted explanation, optional [extra] block, numbered tips, then one primary
 * and one secondary action (plus an optional tertiary text action).
 */
@Composable
internal fun CheckRecoveryTemplate(
    snapshot: NetworkSnapshot,
    onOpenDetails: () -> Unit,
    mood: KoniMood,
    title: String,
    body: String,
    tips: List<String>,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String?,
    onSecondary: () -> Unit,
    footnote: String? = null,
    primaryStrongHaptic: Boolean = false,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
    tertiary: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(Modifier.fillMaxSize()) {
        CheckTopRow(snapshot = snapshot, onOpenDetails = onOpenDetails)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KonekSpace.gutter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(KonekSpace.sm))
            KoniAvatar(mood = mood, size = 148.dp, signalLevel = 0f)
            Spacer(Modifier.height(KonekSpace.lg))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.balanced(),
                color = KonekTheme.colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(Modifier.height(KonekSpace.sm))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = KonekTheme.colors.muted,
                textAlign = TextAlign.Center
            )
            if (extra != null) {
                Spacer(Modifier.height(KonekSpace.xl))
                extra()
            }
            if (tips.isNotEmpty()) {
                KonekSectionTitle("Things to try")
                KonekGroup {
                    tips.forEachIndexed { index, tip ->
                        TipRow(number = index + 1, text = tip, showDivider = index < tips.lastIndex)
                    }
                }
            }
            if (footnote != null) {
                Spacer(Modifier.height(KonekSpace.md))
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = KonekTheme.colors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(KonekSpace.xl))
            KonekPrimaryButton(
                text = primaryLabel,
                onClick = onPrimary,
                strongHaptic = primaryStrongHaptic,
                modifier = Modifier.fillMaxWidth()
            )
            if (secondaryLabel != null) {
                Spacer(Modifier.height(KonekSpace.sm))
                KonekSecondaryButton(
                    text = secondaryLabel,
                    onClick = onSecondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (tertiary != null) {
                Spacer(Modifier.height(KonekSpace.xs))
                tertiary()
            }
            Spacer(Modifier.height(KonekSpace.xl))
        }
    }
}

/** Gap between the five activity tiles (5 x 59dp tiles fit a 360dp screen with 20dp gutters). */
internal val TileGap = Arrangement.spacedBy(6.dp)

// ---------- Verdict reason line ----------

/** "Good" limits for one activity, mirroring ScoringEngine.gradeActivity (jitter null = not graded). */
private data class GoodLimits(val latencyMs: Int, val jitterMs: Int?, val failed: Int, val minSignalDbm: Int? = null)

private fun ActivityType.goodLimits(): GoodLimits = when (this) {
    ActivityType.MESSAGING -> GoodLimits(latencyMs = 250, jitterMs = 80, failed = 1)
    ActivityType.ONLINE_QUIZ -> GoodLimits(latencyMs = 180, jitterMs = 50, failed = 0)
    ActivityType.VIDEO_CALL -> GoodLimits(latencyMs = 150, jitterMs = 40, failed = 0)
    ActivityType.MOBILE_GAMES -> GoodLimits(latencyMs = 60, jitterMs = 15, failed = 0)
    ActivityType.SUBMIT_FILE -> GoodLimits(latencyMs = 200, jitterMs = null, failed = 0, minSignalDbm = -70)
}

/**
 * Koni's Taglish reaction plus the reason behind the picked grade, built from the metrics so it
 * adds information under the verdict headline. Fair/Poor name the dominant weakness: lost
 * requests first, then whichever of latency, jitter, or (uploads only) signal is furthest past
 * the activity's "good" limit.
 */
internal fun verdictReasonLine(evaluation: CheckEvaluation): String {
    val m = evaluation.metrics
    val limits = evaluation.pickedActivity.goodLimits()
    val signal = evaluation.networkSnapshot.activeSignalDbm

    if (evaluation.pickedGrade == ConnectionGrade.GOOD) {
        val drops = when (m.failedCount) {
            0 -> "nothing dropped"
            1 -> "only 1 request dropped"
            else -> "only ${m.failedCount} requests dropped"
        }
        return "Ayos dito! Fast replies (${m.latencyMs} ms) and $drops."
    }

    val allFailed = m.totalRequests > 0 && m.failedCount >= m.totalRequests
    val latencyOver = m.latencyMs.toFloat() / limits.latencyMs
    val jitterOver = limits.jitterMs?.let { m.jitterMs.toFloat() / it } ?: 0f
    val signalWeak = limits.minSignalDbm != null && signal != null && signal < limits.minSignalDbm
    val isFair = evaluation.pickedGrade == ConnectionGrade.FAIR
    val lost = "${m.failedCount} of ${m.totalRequests} requests failed."

    return when {
        allFailed -> "Hirap dito. No request got through."
        m.failedCount > limits.failed ->
            if (isFair) "Pwede na, pero may konting hiccup: $lost" else "Hirap dito. ${lost.replaceFirstChar { it.uppercase() }}"
        latencyOver <= 1f && jitterOver <= 1f && signalWeak ->
            if (isFair) "Pwede na, pero mahina ang signal ($signal dBm)." else "Hirap dito. The signal is weak ($signal dBm)."
        jitterOver > latencyOver ->
            if (isFair) "Pwede na, pero may konting lag: replies vary by ${m.jitterMs} ms."
            else "Hirap dito. Replies jump around by ${m.jitterMs} ms."
        else ->
            if (isFair) "Pwede na, pero may konting lag: replies take ${m.latencyMs} ms."
            else "Hirap dito. Replies take ${m.latencyMs} ms."
    }
}
