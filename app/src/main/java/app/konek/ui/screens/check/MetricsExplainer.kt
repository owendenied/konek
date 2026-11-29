package app.konek.ui.screens.check

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.konek.domain.ActivityType
import app.konek.domain.CheckEvaluation
import app.konek.ui.theme.KonekShape
import app.konek.ui.theme.KonekSpace
import app.konek.ui.theme.KonekTheme
import app.konek.ui.theme.balanced
import app.konek.ui.theme.keepTogether
import app.konek.ui.theme.tabular
import java.util.Locale

/** Metrics the explainer sheet covers, in display order. */
internal enum class ExplainerTopic { LATENCY, JITTER, LOST, DATA, SIGNAL }

private data class ExplainerEntry(
    val topic: ExplainerTopic,
    val name: String,
    val value: String,
    val what: String,
    val how: String,
    val goodFor: String
)

/**
 * Plain-language "what do these numbers mean" content for the result metrics. Rendered inside
 * a ModalBottomSheet by the Result screen; the caller adds scrolling. Thresholds mirror
 * `ScoringEngine.gradeActivity` for the picked activity.
 */
@Composable
internal fun MetricsExplainerContent(
    evaluation: CheckEvaluation,
    modifier: Modifier = Modifier,
    highlight: ExplainerTopic? = null
) {
    val activity = evaluation.pickedActivity
    val entries = explainerEntries(evaluation)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = KonekSpace.gutter)
            .padding(bottom = KonekSpace.xxl)
    ) {
        Text(
            text = "What the numbers mean",
            style = MaterialTheme.typography.headlineSmall,
            color = KonekTheme.colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(KonekSpace.xs))
        Text(
            text = "Measured just now, and what counts as good for ${activity.forPhrase}.",
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = KonekTheme.colors.muted
        )
        Spacer(Modifier.height(KonekSpace.md))

        entries.forEachIndexed { index, entry ->
            val isHighlighted = entry.topic == highlight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(KonekShape.Tile)
                    .background(if (isHighlighted) KonekTheme.colors.surfaceHigh else KonekTheme.colors.surface)
                    .padding(horizontal = KonekSpace.md, vertical = KonekSpace.lg)
                    .semantics(mergeDescendants = true) { }
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = KonekTheme.colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(KonekSpace.sm))
                    Text(
                        text = entry.value,
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = KonekTheme.colors.ink
                    )
                }
                Spacer(Modifier.height(KonekSpace.xs))
                Text(
                    text = entry.what,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KonekTheme.colors.ink
                )
                Spacer(Modifier.height(KonekSpace.sm))
                ExplainerLine(label = "How Konek measures it", text = entry.how, emphasize = false)
                Spacer(Modifier.height(KonekSpace.sm))
                ExplainerLine(
                    label = "For ${activity.forPhrase}",
                    text = shortSentencesTogether(entry.goodFor),
                    emphasize = true
                )
            }
            if (index < entries.lastIndex) {
                HorizontalDivider(
                    color = KonekTheme.colors.outline,
                    modifier = Modifier.padding(horizontal = KonekSpace.md)
                )
            }
        }
    }
}

@Composable
private fun ExplainerLine(label: String, text: String, emphasize: Boolean) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = KonekTheme.colors.muted)
        Text(
            text = text,
            style = (if (emphasize) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium).tabular(),
            color = if (emphasize) KonekTheme.colors.ink else KonekTheme.colors.muted
        )
    }
}

/**
 * Keeps each short sentence on one line ("Good at 200 ms or less." / "Fair up to 380 ms.")
 * so the threshold line breaks between sentences, not inside "or less".
 */
private fun shortSentencesTogether(text: String): String =
    text.split(". ").joinToString(". ") { if (it.length <= 26) keepTogether(it) else it }

private fun explainerEntries(evaluation: CheckEvaluation): List<ExplainerEntry> {
    val m = evaluation.metrics
    val activity = evaluation.pickedActivity
    val snapshot = evaluation.networkSnapshot
    val dbm = snapshot.activeSignalDbm

    val latencyGood = when (activity) {
        ActivityType.MESSAGING -> "Good at 250\u00A0ms or less. Fair up to 500\u00A0ms."
        ActivityType.ONLINE_QUIZ -> "Good at 180\u00A0ms or less. Fair up to 350\u00A0ms."
        ActivityType.VIDEO_CALL -> "Good at 150\u00A0ms or less. Fair up to 250\u00A0ms."
        ActivityType.MOBILE_GAMES -> "Good at 60\u00A0ms or less. Fair up to 120\u00A0ms."
        ActivityType.SUBMIT_FILE -> "Good at 200\u00A0ms or less. Fair up to 380\u00A0ms."
    }
    val jitterGood = when (activity) {
        ActivityType.MESSAGING -> "Good at 80\u00A0ms or less. Fair has no jitter limit."
        ActivityType.ONLINE_QUIZ -> "Good at 50\u00A0ms or less. Fair up to 100\u00A0ms."
        ActivityType.VIDEO_CALL -> "Good at 40\u00A0ms or less. Fair up to 70\u00A0ms."
        ActivityType.MOBILE_GAMES -> "Good at 15\u00A0ms or less. Fair up to 30\u00A0ms."
        ActivityType.SUBMIT_FILE -> "Not used for uploads. Steady speed matters less than finishing."
    }
    val lostGood = when (activity) {
        ActivityType.MESSAGING -> "Good with 1 lost or fewer. Fair up to 3."
        ActivityType.ONLINE_QUIZ -> "Good only with 0 lost. Fair with 1."
        ActivityType.VIDEO_CALL -> "Good only with 0 lost. Fair with 1."
        ActivityType.MOBILE_GAMES -> "Good and Fair both need 0 lost. One drop can cost a match."
        ActivityType.SUBMIT_FILE -> "Good only with 0 lost. Fair with 1."
    }
    val signalGood = when (activity) {
        ActivityType.SUBMIT_FILE -> "Good needs -70\u00A0dBm or stronger. It also counts toward the overall score."
        else -> "Not part of this grade, but weaker signal lowers the overall score."
    }

    return listOf(
        ExplainerEntry(
            topic = ExplainerTopic.LATENCY,
            name = "Latency",
            value = "${m.latencyMs}\u00A0ms",
            what = "How long one request takes to reach Google and come back. Lower is faster.",
            how = "10 HTTPS requests to Google's generate_204 page. The first only warms up the " +
                "connection and is left out; latency is the median of the rest.",
            goodFor = latencyGood
        ),
        ExplainerEntry(
            topic = ExplainerTopic.JITTER,
            name = "Jitter",
            value = "${m.jitterMs}\u00A0ms",
            what = "How much that time jumps around. High jitter makes calls choppy and games stutter.",
            how = "The average difference between back-to-back response times.",
            goodFor = jitterGood
        ),
        ExplainerEntry(
            topic = ExplainerTopic.LOST,
            name = "Lost requests",
            value = "${m.failedCount}\u00A0of\u00A0${m.totalRequests}",
            what = "Requests that never got an answer. Each one is a moment your app would freeze.",
            how = "Counted out of the 10 requests, within the 6-second check.",
            goodFor = lostGood
        ),
        ExplainerEntry(
            topic = ExplainerTopic.DATA,
            name = "Data used",
            value = String.format(Locale.US, "%.1f KB", m.dataUsedKb),
            what = "How much of your load or Wi-Fi this check used.",
            how = "Android's TrafficStats counter for Konek only, read before and after the check.",
            goodFor = "No grade. A check always stays under 20\u00A0KB."
        ),
        ExplainerEntry(
            topic = ExplainerTopic.SIGNAL,
            name = "Signal (dBm)",
            value = dbm?.let { "$it dBm" } ?: "Not available",
            what = "How strong the radio signal is where you are. Closer to 0 is stronger: -55 beats -80.",
            how = "Read from your phone's radio: RSSI for Wi-Fi, RSRP for LTE mobile data. Uses no data.",
            goodFor = signalGood
        )
    )
}
