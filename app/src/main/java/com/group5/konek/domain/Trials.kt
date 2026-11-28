package com.group5.konek.domain

/**
 * Measurable targets from the project proposal that the trial runner produces evidence for.
 */
object Requirements {
    /** R1: a check must finish in at most 6 seconds. */
    const val R1_MAX_DURATION_MS = 6_000L

    /** R2: a check must use at most 20 KB of data. */
    const val R2_MAX_DATA_KB = 20.0
}

/**
 * One finished check inside a trial run.
 *
 * Metric fields are null when the probe did not finish ([outcome] is not SUCCESS).
 */
data class TrialRow(
    val index: Int,
    val durationMs: Long,
    val dataUsedKb: Double?,
    val latencyMs: Int?,
    val jitterMs: Int?,
    val failedCount: Int?,
    val outcome: CheckOutcome
) {
    /** True when the check finished with a result in <= 6000 ms. Failed checks never pass. */
    val passesR1: Boolean
        get() = TrialMath.passesR1(this)

    /** True when the check finished and used <= 20 KB. Failed checks never pass. */
    val passesR2: Boolean
        get() = TrialMath.passesR2(this)
}

/**
 * Result of a whole trial run. All derived numbers come from [TrialMath].
 *
 * @property trialRunId epoch ms the run started; the same id is stored on each history row.
 * @property requestedCount how many trials were asked for.
 * @property rows the trials that actually ran, in order.
 * @property cancelled true when the run was stopped before [requestedCount] trials ran.
 */
data class TrialSummary(
    val trialRunId: Long,
    val requestedCount: Int,
    val rows: List<TrialRow>,
    val cancelled: Boolean = false
) {
    val completedCount: Int get() = rows.size
    val successCount: Int get() = rows.count { it.outcome == CheckOutcome.SUCCESS }
    val failedTrialCount: Int get() = rows.size - successCount
    val r1PassCount: Int get() = rows.count { it.passesR1 }
    val r2PassCount: Int get() = rows.count { it.passesR2 }
    val medianDurationMs: Long? get() = TrialMath.medianDurationMs(rows)
    val minDurationMs: Long? get() = rows.minOfOrNull { it.durationMs }
    val maxDurationMs: Long? get() = rows.maxOfOrNull { it.durationMs }

    /** Mean KB over trials that reported a data figure (successful trials), or null. */
    val averageDataKb: Double? get() = TrialMath.averageDataKb(rows)

    /** Highest KB seen in any successful trial, or null. */
    val maxDataKb: Double? get() = rows.mapNotNull { it.dataUsedKb }.maxOrNull()

    /** True when every requested trial ran and passed R1. */
    val allPassR1: Boolean get() = !cancelled && rows.isNotEmpty() && r1PassCount == requestedCount

    /** True when every requested trial ran and passed R2. */
    val allPassR2: Boolean get() = !cancelled && rows.isNotEmpty() && r2PassCount == requestedCount
}

/**
 * Live state of the trial runner.
 */
sealed interface TrialState {
    data object Idle : TrialState

    /**
     * @property current 1-based number of the trial now running (or that just finished,
     *   during the gap before the next one).
     * @property completed rows for the trials already finished.
     */
    data class Running(
        val current: Int,
        val total: Int,
        val completed: List<TrialRow>,
        val trialRunId: Long
    ) : TrialState

    data class Done(val summary: TrialSummary) : TrialState
}

/**
 * Pure summary math for trial runs.
 */
object TrialMath {

    fun passesR1(row: TrialRow): Boolean =
        row.outcome == CheckOutcome.SUCCESS && row.durationMs <= Requirements.R1_MAX_DURATION_MS

    fun passesR2(row: TrialRow): Boolean {
        val kb = row.dataUsedKb ?: return false
        return row.outcome == CheckOutcome.SUCCESS && kb <= Requirements.R2_MAX_DATA_KB
    }

    /** Median of all trial durations (failed trials included), or null when there are none. */
    fun medianDurationMs(rows: List<TrialRow>): Long? = median(rows.map { it.durationMs })

    fun averageDataKb(rows: List<TrialRow>): Double? =
        rows.mapNotNull { it.dataUsedKb }.takeIf { it.isNotEmpty() }?.average()

    /** Median of [values]; for an even count, the mean of the two middle values (rounded down). */
    fun median(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[mid]
        } else {
            (sorted[mid - 1] + sorted[mid]) / 2
        }
    }
}
