package app.konek.ui.screens.check

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.konek.domain.NetworkSnapshot
import app.konek.domain.OfflineReason
import app.konek.ui.CheckState
import app.konek.ui.components.KonekGroup
import app.konek.ui.components.KonekTextButton
import app.konek.ui.components.KoniMood
import app.konek.ui.screens.formatGapSeconds
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.keepTogether
import app.konek.ui.theme.tabular

private const val NO_DATA_FOOTNOTE = "No test requests were sent, so 0 KB of data was used."

@Composable
internal fun CheckNoInternetContent(
    snapshot: NetworkSnapshot,
    transport: String,
    onOpenDetails: () -> Unit,
    onCheckAgain: () -> Unit
) {
    val context = LocalContext.current
    val isMobileTransport = transport.contains("Mobile", ignoreCase = true)

    CheckRecoveryTemplate(
        snapshot = snapshot,
        onOpenDetails = onOpenDetails,
        mood = KoniMood.NO_INTERNET,
        title = "Connected ka, pero walang internet",
        body = "Your phone is on $transport, but this network can’t reach the internet right now.",
        tips = if (isMobileTransport) {
            listOf(
                "Check if your prepaid load or mobile data promo is still active.",
                "Toggle Airplane mode on for 5 seconds to refresh signal, or switch to Wi-Fi."
            )
        } else {
            listOf(
                "Open Wi-Fi settings. Some campus and public networks need you to log in first.",
                "The router’s internet may be down. Switch to mobile data, then check again."
            )
        },
        footnote = NO_DATA_FOOTNOTE,
        primaryLabel = if (isMobileTransport) "Open internet settings" else "Open Wi-Fi settings",
        onPrimary = {
            openInternetConnectivityPanel(context = context, preferWifiSettings = !isMobileTransport)
        },
        secondaryLabel = "Check again",
        onSecondary = onCheckAgain
    )
}

@Composable
internal fun CheckNoConnectionContent(
    snapshot: NetworkSnapshot,
    reason: OfflineReason,
    onOpenDetails: () -> Unit,
    onCheckAgain: () -> Unit
) {
    val context = LocalContext.current

    data class Copy(
        val title: String,
        val body: String,
        val tips: List<String>,
        val action: String,
        val onAction: () -> Unit
    )

    val copy = when (reason) {
        OfflineReason.AIRPLANE_MODE -> Copy(
            title = "Naka-Airplane Mode ka",
            body = "Airplane mode disables Wi-Fi and mobile data, so Konek can’t test your connection.",
            tips = listOf(
                "Turn off Airplane mode to reconnect to Wi-Fi or mobile data.",
                "You can also turn Wi-Fi back on while keeping Airplane mode active."
            ),
            action = "Airplane mode settings",
            onAction = { openAirplaneModeSettings(context) }
        )

        OfflineReason.RADIOS_OFF -> Copy(
            title = "Naka-off ang Wi-Fi at mobile data",
            body = "Both Wi-Fi and mobile data are switched off right now.",
            tips = listOf(
                "Open the Internet panel and turn on Wi-Fi or mobile data.",
                "Wait a few seconds for a signal, then tap Check again."
            ),
            action = "Open Internet panel",
            onAction = { openInternetConnectivityPanel(context) }
        )

        else -> Copy(
            title = "Walang signal dito",
            body = "Wi-Fi or mobile data is turned on, but your phone can’t reach a router or cell tower right now.",
            tips = listOf(
                "Move closer to a router, doorway, or window where signal can reach.",
                "Open Internet settings to pick another Wi-Fi network or check mobile data."
            ),
            action = "Internet settings",
            onAction = { openInternetConnectivityPanel(context) }
        )
    }

    CheckRecoveryTemplate(
        snapshot = snapshot,
        onOpenDetails = onOpenDetails,
        mood = KoniMood.NO_INTERNET,
        title = copy.title,
        body = copy.body,
        tips = copy.tips,
        footnote = NO_DATA_FOOTNOTE,
        primaryLabel = copy.action,
        onPrimary = copy.onAction,
        secondaryLabel = "Check again",
        onSecondary = onCheckAgain
    )
}

@Composable
internal fun CheckSwitchedContent(
    snapshot: NetworkSnapshot,
    state: CheckState.Switched,
    onOpenDetails: () -> Unit,
    onCheckAgain: () -> Unit,
    onViewSwitchLog: () -> Unit
) {
    CheckRecoveryTemplate(
        snapshot = snapshot,
        onOpenDetails = onOpenDetails,
        mood = KoniMood.SWITCHED,
        title = "Nag-switch ang network mo",
        body = "Your phone moved from ${state.fromNet} to ${state.toNet.lowercase()} during the check, " +
            "so we stopped it to keep the result accurate.",
        tips = listOf(
            "Stand still while checking so your phone stays on one network.",
            "If your Wi-Fi is steady, turn off mobile data for the check, or the other way around."
        ),
        primaryLabel = "Check again",
        onPrimary = onCheckAgain,
        primaryStrongHaptic = true,
        secondaryLabel = null,
        onSecondary = {},
        tertiary = {
            KonekTextButton(
                text = "View switch log",
                onClick = onViewSwitchLog,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        },
        extra = {
            KonekGroup {
                SwitchEndpoints(state)
                HorizontalDivider(color = KonekTheme.colors.outline, modifier = Modifier.padding(horizontal = KonekSpace.lg))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KonekSpace.lg, vertical = KonekSpace.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gap",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KonekTheme.colors.muted
                    )
                    Spacer(Modifier.size(KonekSpace.sm))
                    // "View switch log" below already says where this was saved.
                    Text(
                        text = keepTogether(formatGapSeconds(state.gapSec)),
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        color = KonekTheme.colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    )
}

/**
 * From -> To side by side when both IP addresses fit half the width; otherwise stacked, so an
 * address like "192.168.100.254" is never split across two lines.
 */
@Composable
private fun SwitchEndpoints(state: CheckState.Switched) {
    val ipStyle = MaterialTheme.typography.bodySmall.tabular()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val widestIp = remember(state.fromIp, state.toIp, ipStyle, density) {
        with(density) {
            maxOf(
                measurer.measure(state.fromIp, ipStyle, softWrap = false, maxLines = 1).size.width,
                measurer.measure(state.toIp, ipStyle, softWrap = false, maxLines = 1).size.width
            ).toDp()
        }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(KonekSpace.lg)
    ) {
        val arrow = 20.dp
        val sideBySide = widestIp <= (maxWidth - arrow - KonekSpace.md * 2) / 2
        if (sideBySide) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KonekSpace.md)
            ) {
                SwitchEndpoint(label = "From", network = state.fromNet, ip = state.fromIp, modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "switched to",
                    tint = KonekTheme.colors.muted,
                    modifier = Modifier.size(arrow)
                )
                SwitchEndpoint(label = "To", network = state.toNet, ip = state.toIp, modifier = Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(KonekSpace.md)) {
                SwitchEndpoint(label = "From", network = state.fromNet, ip = state.fromIp)
                SwitchEndpoint(label = "To", network = state.toNet, ip = state.toIp)
            }
        }
    }
}

@Composable
private fun SwitchEndpoint(label: String, network: String, ip: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = KonekTheme.colors.muted)
        Spacer(Modifier.height(2.dp))
        Text(
            text = network,
            style = MaterialTheme.typography.titleSmall,
            color = KonekTheme.colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        // An IP is the evidence here: never ellipsized (SwitchEndpoints stacks rather than squeeze it).
        Text(
            text = ip,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = KonekTheme.colors.muted,
            maxLines = 2
        )
    }
}

@Composable
internal fun CheckErrorContent(
    snapshot: NetworkSnapshot,
    message: String,
    onOpenDetails: () -> Unit,
    onCheckAgain: () -> Unit,
    onBack: () -> Unit
) {
    CheckRecoveryTemplate(
        snapshot = snapshot,
        onOpenDetails = onOpenDetails,
        mood = KoniMood.NO_INTERNET,
        title = "Hindi matapos ang check",
        body = message,
        tips = listOf(
            "Make sure Wi-Fi or mobile data is on and has internet.",
            "Wait a few seconds, then check again."
        ),
        primaryLabel = "Check again",
        onPrimary = onCheckAgain,
        primaryStrongHaptic = true,
        secondaryLabel = "Back",
        onSecondary = onBack
    )
}
