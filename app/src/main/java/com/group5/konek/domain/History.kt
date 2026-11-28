package com.group5.konek.domain

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * How a recorded check ended.
 *
 * Only checks where the HTTPS probe actually ran are recorded. A check refused up front by the
 * offline pre-check (0 KB sent) and a check the user cancelled are not stored.
 */
enum class CheckOutcome(val label: String) {
    /** Probe finished and the connection was scored. */
    SUCCESS("Finished"),

    /** A Wi-Fi <-> Mobile data handoff happened mid-probe, so the result was discarded. */
    INTERRUPTED("Network switched"),

    /** The probe found no working internet (offline, captive portal, or lost mid-check). */
    NO_INTERNET("No internet"),

    /** The probe server could not be reached for another reason. */
    ERROR("Error")
}

/**
 * One row of the on-device check history (table `check_history`, added in database version 3).
 *
 * Scoring and metric columns are null when [outcome] is not [CheckOutcome.SUCCESS], because a
 * probe that did not finish has no trustworthy latency, jitter, loss, or data figure.
 *
 * @property epochMs wall-clock time the check finished (System.currentTimeMillis()).
 * @property durationMs elapsed time from the moment the check started to the moment its outcome
 *   was known (monotonic clock). This is the R1 measurement (target <= 6000 ms).
 * @property dataUsedKb app UID Rx+Tx bytes measured by the probe, in KB. This is the R2
 *   measurement (target <= 20 KB). Null when the probe did not finish.
 * @property transport "Wi-Fi", "Mobile data", or "No connection" (from NetworkSnapshot.transport).
 * @property networkDetail Wi-Fi band such as "5 GHz", or the cellular type such as "LTE".
 * @property signalDbm Wi-Fi RSSI or cellular RSRP of the transport in use, when readable.
 * @property trialRunId epoch ms the trial run started, shared by every check of one trial run.
 *   Null for normal checks started by the user.
 */
@Entity(tableName = "check_history")
data class CheckRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochMs: Long,
    val pickedActivity: ActivityType,
    val overallScore: Int?,
    val overallGrade: ConnectionGrade?,
    val pickedGrade: ConnectionGrade?,
    val latencyMs: Int?,
    val jitterMs: Int?,
    val failedCount: Int?,
    val totalRequests: Int,
    val dataUsedKb: Double?,
    val durationMs: Long,
    val transport: String,
    val networkDetail: String?,
    val signalDbm: Int?,
    val outcome: CheckOutcome,
    val trialRunId: Long?
) {
    val isSuccess: Boolean
        get() = outcome == CheckOutcome.SUCCESS

    val isTrial: Boolean
        get() = trialRunId != null
}

/**
 * Builders that turn a probe result into a [CheckRecordEntity]. Pure, so they are unit-testable.
 */
object CheckRecords {

    /** Record for a check that finished and was scored. */
    fun success(
        evaluation: CheckEvaluation,
        epochMs: Long,
        durationMs: Long,
        trialRunId: Long? = null
    ): CheckRecordEntity {
        val snapshot = evaluation.networkSnapshot
        return CheckRecordEntity(
            epochMs = epochMs,
            pickedActivity = evaluation.pickedActivity,
            overallScore = evaluation.overallScore,
            overallGrade = evaluation.overallGrade,
            pickedGrade = evaluation.pickedGrade,
            latencyMs = evaluation.metrics.latencyMs,
            jitterMs = evaluation.metrics.jitterMs,
            failedCount = evaluation.metrics.failedCount,
            totalRequests = evaluation.metrics.totalRequests,
            dataUsedKb = evaluation.metrics.dataUsedKb,
            durationMs = durationMs,
            transport = snapshot.transport,
            networkDetail = networkDetailOf(snapshot),
            signalDbm = snapshot.activeSignalDbm,
            outcome = CheckOutcome.SUCCESS,
            trialRunId = trialRunId
        )
    }

    /** Record for a probe that ran but did not produce a score. */
    fun failure(
        pickedActivity: ActivityType,
        snapshot: NetworkSnapshot,
        outcome: CheckOutcome,
        epochMs: Long,
        durationMs: Long,
        totalRequests: Int = 10,
        trialRunId: Long? = null
    ): CheckRecordEntity = CheckRecordEntity(
        epochMs = epochMs,
        pickedActivity = pickedActivity,
        overallScore = null,
        overallGrade = null,
        pickedGrade = null,
        latencyMs = null,
        jitterMs = null,
        failedCount = null,
        totalRequests = totalRequests,
        dataUsedKb = null,
        durationMs = durationMs,
        transport = snapshot.transport,
        networkDetail = networkDetailOf(snapshot),
        signalDbm = snapshot.activeSignalDbm,
        outcome = outcome,
        trialRunId = trialRunId
    )

    /** "5 GHz" on Wi-Fi, "LTE" on mobile data, otherwise null. */
    fun networkDetailOf(snapshot: NetworkSnapshot): String? = when {
        snapshot.isWifiInUse -> snapshot.wifiBand?.takeIf { it.isNotBlank() }
        snapshot.isMobileInUse -> snapshot.mobileNetworkType?.takeIf { it.isNotBlank() }
        else -> null
    }
}

/**
 * Small roll-up of the check history for a header card. Trial rows ([CheckRecordEntity.isTrial])
 * are left out, the same as the list's "All" filter; they are summarised on the Trials screen.
 *
 * @property count recorded checks, trials excluded.
 * @property averageScore mean overallScore of successful checks, or null when there are none.
 * @property successCount checks with [CheckOutcome.SUCCESS].
 * @property bestTransport transport ("Wi-Fi" / "Mobile data") with the highest average score
 *   among successful checks, or null when there are none.
 * @property todayCount checks recorded since local midnight.
 */
data class HistorySummary(
    val count: Int,
    val averageScore: Double?,
    val successCount: Int,
    val bestTransport: String?,
    val todayCount: Int
) {
    companion object {
        val EMPTY = HistorySummary(
            count = 0,
            averageScore = null,
            successCount = 0,
            bestTransport = null,
            todayCount = 0
        )

        fun from(
            records: List<CheckRecordEntity>,
            nowMs: Long = System.currentTimeMillis()
        ): HistorySummary {
            val checks = records.filterNot { it.isTrial }
            if (checks.isEmpty()) return EMPTY
            val scored = checks.filter { it.isSuccess && it.overallScore != null }
            val todayStart = startOfTodayEpochMs(nowMs)
            val bestTransport = scored
                .groupBy { it.transport }
                .mapValues { (_, rows) -> rows.mapNotNull { it.overallScore }.average() }
                .maxByOrNull { it.value }
                ?.key
            return HistorySummary(
                count = checks.size,
                averageScore = scored.mapNotNull { it.overallScore }
                    .takeIf { it.isNotEmpty() }
                    ?.average(),
                successCount = checks.count { it.isSuccess },
                bestTransport = bestTransport,
                todayCount = checks.count { it.epochMs >= todayStart }
            )
        }
    }
}
