package com.group5.konek.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Evaluates probe metrics and radio signal strength against activity-specific thresholds
 * and computes an overall 0..100 connection quality score with Taglish guidance banners.
 */
object ScoringEngine {

    /**
     * Evaluates a single [activity] given [metrics] and optional active radio [signalDbm].
     */
    fun gradeActivity(
        activity: ActivityType,
        metrics: ProbeMetrics,
        signalDbm: Int?
    ): ConnectionGrade {
        if (metrics.totalRequests <= 0 || metrics.failedCount >= metrics.totalRequests) {
            return ConnectionGrade.POOR
        }

        val latency = metrics.latencyMs
        val jitter = metrics.jitterMs
        val failed = metrics.failedCount

        return when (activity) {
            ActivityType.MESSAGING -> when {
                latency <= 250 && jitter <= 80 && failed <= 1 -> ConnectionGrade.GOOD
                latency <= 500 && failed <= 3 -> ConnectionGrade.FAIR
                else -> ConnectionGrade.POOR
            }

            ActivityType.ONLINE_QUIZ -> when {
                latency <= 180 && jitter <= 50 && failed == 0 -> ConnectionGrade.GOOD
                latency <= 350 && jitter <= 100 && failed <= 1 -> ConnectionGrade.FAIR
                else -> ConnectionGrade.POOR
            }

            ActivityType.VIDEO_CALL -> when {
                latency <= 150 && jitter <= 40 && failed == 0 -> ConnectionGrade.GOOD
                latency <= 250 && jitter <= 70 && failed <= 1 -> ConnectionGrade.FAIR
                else -> ConnectionGrade.POOR
            }

            ActivityType.MOBILE_GAMES -> when {
                latency <= 60 && jitter <= 15 && failed == 0 -> ConnectionGrade.GOOD
                latency <= 120 && jitter <= 30 && failed == 0 -> ConnectionGrade.FAIR
                else -> ConnectionGrade.POOR
            }

            ActivityType.SUBMIT_FILE -> when {
                latency <= 200 && failed == 0 && (signalDbm == null || signalDbm >= -70) ->
                    ConnectionGrade.GOOD
                latency <= 380 && failed <= 1 -> ConnectionGrade.FAIR
                else -> ConnectionGrade.POOR
            }
        }
    }

    /**
     * Grades all five supported activities for the given [metrics] and [signalDbm].
     */
    fun gradeAllActivities(
        metrics: ProbeMetrics,
        signalDbm: Int?
    ): Map<ActivityType, ConnectionGrade> =
        ActivityType.entries.associateWith { activity ->
            gradeActivity(activity, metrics, signalDbm)
        }

    /**
     * Calculates a 0..100 quality score calibrated so:
     * - Good sample (48 ms, 9 ms jitter, 0/10 failed, -58 dBm) = 82
     * - Poor sample (420 ms, 160 ms jitter, 2/10 failed, -82 dBm) = 34
     */
    fun calculateScore(
        metrics: ProbeMetrics,
        signalDbm: Int?
    ): Int {
        val total = metrics.totalRequests.coerceAtLeast(1)
        val failed = metrics.failedCount.coerceIn(0, total)
        if (failed >= total) return 0

        val latencyPenalty = (sqrt(metrics.latencyMs.coerceAtLeast(0).toDouble()) * 1.35)
            .coerceAtMost(42.0)
        val jitterPenalty = (sqrt(metrics.jitterMs.coerceAtLeast(0).toDouble()) * 0.95)
            .coerceAtMost(20.0)
        val failurePenalty = ((failed.toDouble() / total.toDouble()) * 65.0)
            .coerceAtMost(45.0)
        val effectiveDbm = signalDbm ?: -70
        val signalPenalty = ((-40 - effectiveDbm) * 0.32).coerceIn(0.0, 25.0)

        val rawScore = 100.0 - latencyPenalty - jitterPenalty - failurePenalty - signalPenalty
        return rawScore.roundToInt().coerceIn(0, 100)
    }

    /**
     * Maps an overall 0..100 score to a summary [ConnectionGrade].
     */
    fun overallGradeForScore(score: Int): ConnectionGrade = when {
        score >= 75 -> ConnectionGrade.GOOD
        score >= 50 -> ConnectionGrade.FAIR
        else -> ConnectionGrade.POOR
    }

    /**
     * Builds the Taglish status banner shown below Koni on the Result screen.
     */
    fun bannerFor(
        pickedActivity: ActivityType,
        pickedGrade: ConnectionGrade
    ): String = when (pickedGrade) {
        ConnectionGrade.GOOD -> "Ayos dito! Good for your ${pickedActivity.label.lowercase()}."
        ConnectionGrade.FAIR ->
            "Pwede na, pero bantayan ang signal para sa ${pickedActivity.label.lowercase()}."
        ConnectionGrade.POOR -> "Medyo mahina dito. Lipat tayo?"
    }

    /**
     * Produces a full [CheckEvaluation] combining score, per-activity grades, and Taglish banner.
     */
    fun evaluate(
        pickedActivity: ActivityType,
        metrics: ProbeMetrics,
        networkSnapshot: NetworkSnapshot,
        timestampLabel: String = defaultTimestampLabel()
    ): CheckEvaluation {
        val signalDbm = networkSnapshot.activeSignalDbm
        val overallScore = calculateScore(metrics, signalDbm)
        val overallGrade = overallGradeForScore(overallScore)
        val activityGrades = gradeAllActivities(metrics, signalDbm)
        val pickedGrade = activityGrades[pickedActivity] ?: ConnectionGrade.POOR
        val bannerMessage = bannerFor(pickedActivity, pickedGrade)

        return CheckEvaluation(
            overallScore = overallScore,
            overallGrade = overallGrade,
            pickedActivity = pickedActivity,
            pickedGrade = pickedGrade,
            bannerMessage = bannerMessage,
            activityGrades = activityGrades,
            metrics = metrics,
            networkSnapshot = networkSnapshot,
            timestampLabel = timestampLabel
        )
    }

    /** Formats the current local clock into the UI label style (e.g. "today 9:42 AM"). */
    fun defaultTimestampLabel(epochMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("h:mm a", Locale.US)
        return "today ${formatter.format(Date(epochMs))}"
    }
}
