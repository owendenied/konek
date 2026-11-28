package com.group5.konek

import com.group5.konek.data.Csv
import com.group5.konek.data.HistoryCsv
import com.group5.konek.data.TrialReportCsv
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.CheckOutcome
import com.group5.konek.domain.CheckRecordEntity
import com.group5.konek.domain.CheckRecords
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.HistorySummary
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.ScoringEngine
import com.group5.konek.domain.TrialMath
import com.group5.konek.domain.TrialRow
import com.group5.konek.domain.TrialSummary
import com.group5.konek.system.KonekTileText
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryAndTrialsTest {

    private val manila: ZoneId = ZoneId.of("Asia/Manila")

    private fun row(
        index: Int,
        durationMs: Long,
        kb: Double?,
        outcome: CheckOutcome = CheckOutcome.SUCCESS
    ) = TrialRow(
        index = index,
        durationMs = durationMs,
        dataUsedKb = kb,
        latencyMs = if (outcome == CheckOutcome.SUCCESS) 50 else null,
        jitterMs = if (outcome == CheckOutcome.SUCCESS) 8 else null,
        failedCount = if (outcome == CheckOutcome.SUCCESS) 0 else null,
        outcome = outcome
    )

    private fun record(
        id: Long,
        epochMs: Long,
        score: Int?,
        transport: String = "Wi-Fi",
        outcome: CheckOutcome = CheckOutcome.SUCCESS,
        detail: String? = "5 GHz",
        trialRunId: Long? = null
    ) = CheckRecordEntity(
        id = id,
        epochMs = epochMs,
        pickedActivity = ActivityType.ONLINE_QUIZ,
        overallScore = score,
        overallGrade = score?.let { ConnectionGrade.GOOD },
        pickedGrade = score?.let { ConnectionGrade.GOOD },
        latencyMs = score?.let { 48 },
        jitterMs = score?.let { 9 },
        failedCount = score?.let { 0 },
        totalRequests = 10,
        dataUsedKb = score?.let { 6.25 },
        durationMs = 3_400L,
        transport = transport,
        networkDetail = detail,
        signalDbm = -58,
        outcome = outcome,
        trialRunId = trialRunId
    )

    private fun snapshot(
        wifi: Boolean = true,
        mobile: Boolean = false,
        internet: Boolean = true,
        rssi: Int? = -58,
        mobileType: String? = "LTE"
    ) = NetworkSnapshot(
        transport = when {
            wifi -> "Wi-Fi"
            mobile -> "Mobile data"
            else -> "No connection"
        },
        isWifiInUse = wifi,
        wifiRssiDbm = if (wifi) rssi else null,
        wifiBand = if (wifi) "5 GHz" else null,
        linkSpeedMbps = null,
        wifiStandard = null,
        hasInternet = internet,
        wifiSsid = "",
        isMobileInUse = mobile,
        mobileNetworkType = mobileType,
        mobileRsrpDbm = -95,
        ipAddress = "10.0.0.2"
    )

    // --- TrialSummary math ---

    @Test
    fun trialSummaryCountsR1AndR2PassesAndExcludesFailedTrials() {
        val rows = listOf(
            row(1, 3_200, 6.1),
            row(2, 6_000, 20.0), // exactly on both limits: passes
            row(3, 6_001, 5.0), // too slow: fails R1 only
            row(4, 2_900, 20.5), // too much data: fails R2 only
            row(5, 900, null, CheckOutcome.NO_INTERNET), // fast but failed: passes neither
            row(6, 4_100, 7.4, CheckOutcome.INTERRUPTED) // failed rows never pass
        )
        val summary = TrialSummary(trialRunId = 1L, requestedCount = 6, rows = rows)

        assertEquals(3, summary.r1PassCount)
        assertEquals(3, summary.r2PassCount)
        assertEquals(4, summary.successCount)
        assertEquals(2, summary.failedTrialCount)
        assertEquals(900L, summary.minDurationMs)
        assertEquals(6_001L, summary.maxDurationMs)
        // sorted durations: 900, 2900, 3200, 4100, 6000, 6001 -> (3200 + 4100) / 2
        assertEquals(3_650L, summary.medianDurationMs)
        // KB average over rows that reported data: 6.1, 20.0, 5.0, 20.5, 7.4
        assertEquals((6.1 + 20.0 + 5.0 + 20.5 + 7.4) / 5, summary.averageDataKb!!, 1e-9)
        assertEquals(20.5, summary.maxDataKb!!, 1e-9)
        assertFalse(summary.allPassR1)
        assertFalse(summary.allPassR2)
    }

    @Test
    fun trialSummaryAllPassOnlyWhenEveryRequestedTrialRanAndPassed() {
        val rows = (1..10).map { row(it, 3_000L + it * 100L, 6.0) }
        val full = TrialSummary(trialRunId = 1L, requestedCount = 10, rows = rows)
        assertEquals(10, full.r1PassCount)
        assertTrue(full.allPassR1)
        assertTrue(full.allPassR2)
        assertEquals(3_550L, full.medianDurationMs)

        val stopped = TrialSummary(1L, requestedCount = 10, rows = rows.take(4), cancelled = true)
        assertEquals(4, stopped.r1PassCount)
        assertFalse(stopped.allPassR1)
        assertFalse(stopped.allPassR2)
    }

    @Test
    fun trialMathHandlesEmptyAndOddInputs() {
        assertNull(TrialMath.median(emptyList()))
        assertEquals(5L, TrialMath.median(listOf(9L, 1L, 5L)))
        assertEquals(4L, TrialMath.median(listOf(3L, 5L)))
        val empty = TrialSummary(1L, requestedCount = 10, rows = emptyList())
        assertNull(empty.medianDurationMs)
        assertNull(empty.minDurationMs)
        assertNull(empty.averageDataKb)
        assertEquals(0, empty.r1PassCount)
        assertFalse(empty.allPassR1)
    }

    // --- HistoryCsv ---

    @Test
    fun historyCsvHasHeaderAndOneRowPerRecord() {
        val records = listOf(
            record(1, 1_764_310_509_000L, 82),
            record(2, 1_764_310_600_000L, null, outcome = CheckOutcome.NO_INTERNET, detail = null)
        )
        val csv = HistoryCsv.format(records, manila)
        assertTrue(csv.endsWith("\r\n"))
        val lines = csv.removeSuffix("\r\n").split("\r\n")
        assertEquals(1 + records.size, lines.size)
        assertEquals(HistoryCsv.HEADER.joinToString(","), lines[0])
        assertEquals(HistoryCsv.HEADER.size, lines[1].split(",").size)
        // 1_764_310_509_000 ms = 2025-11-28T06:15:09Z = 14:15:09 in Manila (UTC+8)
        assertTrue(lines[1], lines[1].startsWith("1,2025-11-28T14:15:09+08:00,SUCCESS,Online quiz,82,Good,Good,48,9,0,10,6.25,3400,Wi-Fi,5 GHz,-58,"))
        // Failed checks leave the metric columns empty but keep every column.
        assertTrue(lines[2], lines[2].contains(",NO_INTERNET,Online quiz,,,,,,,10,,3400,Wi-Fi,,-58,"))
        assertEquals(HistoryCsv.HEADER.size, lines[2].split(",").size)
    }

    @Test
    fun historyCsvQuotesFieldsPerRfc4180() {
        val tricky = record(7, 1_764_310_509_000L, 70, transport = "Wi-Fi, \"Lab\"", detail = "line1\nline2")
        val csv = HistoryCsv.format(listOf(tricky), manila)
        assertTrue(csv, csv.contains(",\"Wi-Fi, \"\"Lab\"\"\",\"line1\nline2\","))
        assertEquals("", Csv.escape(null))
        assertEquals("plain", Csv.escape("plain"))
        assertEquals("\"a,b\"", Csv.escape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", Csv.escape("say \"hi\""))
        assertEquals("\"cr\rlf\"", Csv.escape("cr\rlf"))
    }

    @Test
    fun historyCsvWithNoRecordsIsJustTheHeader() {
        assertEquals(HistoryCsv.HEADER.joinToString(",") + "\r\n", HistoryCsv.format(emptyList(), manila))
    }

    @Test
    fun trialReportCsvListsRowsAndPassCounts() {
        val summary = TrialSummary(
            trialRunId = 1_764_310_509_000L,
            requestedCount = 3,
            rows = listOf(row(1, 3_000, 6.0), row(2, 7_000, 6.0), row(3, 800, null, CheckOutcome.ERROR))
        )
        val lines = TrialReportCsv.format(summary, manila).split("\r\n")
        assertEquals(TrialReportCsv.HEADER.joinToString(","), lines[0])
        assertEquals("1,SUCCESS,3000,6.00,50,8,0,yes,yes", lines[1])
        assertEquals("2,SUCCESS,7000,6.00,50,8,0,no,yes", lines[2])
        assertEquals("3,ERROR,800,,,,,no,no", lines[3])
        assertTrue(lines.contains("r1_pass (<= 6000 ms),1/3"))
        assertTrue(lines.contains("r2_pass (<= 20 KB),2/3"))
        assertTrue(lines.contains("median_duration_ms,3000"))
    }

    // --- History records & summary ---

    @Test
    fun checkRecordsCaptureEvaluationAndNetworkDetail() {
        val evaluation = ScoringEngine.evaluate(
            pickedActivity = ActivityType.VIDEO_CALL,
            metrics = ProbeMetrics(latencyMs = 48, jitterMs = 9, failedCount = 0, dataUsedKb = 6.5),
            networkSnapshot = snapshot(),
            timestampLabel = "today 2:15 PM"
        )
        val rec = CheckRecords.success(evaluation, epochMs = 10L, durationMs = 3_210L, trialRunId = 99L)
        assertEquals(CheckOutcome.SUCCESS, rec.outcome)
        assertEquals(evaluation.overallScore, rec.overallScore)
        assertEquals(ActivityType.VIDEO_CALL, rec.pickedActivity)
        assertEquals("Wi-Fi", rec.transport)
        assertEquals("5 GHz", rec.networkDetail)
        assertEquals(-58, rec.signalDbm)
        assertEquals(6.5, rec.dataUsedKb!!, 1e-9)
        assertEquals(99L, rec.trialRunId)

        val failed = CheckRecords.failure(
            pickedActivity = ActivityType.MESSAGING,
            snapshot = snapshot(wifi = false, mobile = true),
            outcome = CheckOutcome.INTERRUPTED,
            epochMs = 20L,
            durationMs = 1_500L
        )
        assertNull(failed.overallScore)
        assertNull(failed.dataUsedKb)
        assertEquals("Mobile data", failed.transport)
        assertEquals("LTE", failed.networkDetail)
        assertEquals(-95, failed.signalDbm)
    }

    @Test
    fun historySummaryAveragesSuccessfulChecksAndPicksBestTransport() {
        val now = 1_764_310_509_000L
        val records = listOf(
            record(1, now - 1_000, 80, transport = "Wi-Fi"),
            record(2, now - 2_000, 60, transport = "Wi-Fi"),
            record(3, now - 3_000, 75, transport = "Mobile data"),
            record(4, now - 4_000, null, outcome = CheckOutcome.ERROR),
            record(5, now - 3L * 24 * 60 * 60 * 1000, 90, transport = "Mobile data")
        )
        val summary = HistorySummary.from(records, nowMs = now)
        assertEquals(5, summary.count)
        assertEquals(4, summary.successCount)
        assertEquals((80 + 60 + 75 + 90) / 4.0, summary.averageScore!!, 1e-9)
        // Wi-Fi avg 70, Mobile avg 82.5
        assertEquals("Mobile data", summary.bestTransport)
        assertEquals(HistorySummary.EMPTY, HistorySummary.from(emptyList(), now))
    }

    @Test
    fun historySummaryLeavesOutTrialRows() {
        val now = 1_764_310_509_000L
        val trialRun = now - 60_000
        val records = listOf(
            record(1, now - 1_000, 80, transport = "Wi-Fi"),
            record(2, now - 2_000, 40, transport = "Mobile data"),
            record(3, now - 3_000, 95, transport = "Mobile data", trialRunId = trialRun),
            record(4, now - 4_000, 99, transport = "Mobile data", trialRunId = trialRun),
            record(5, now - 5_000, null, outcome = CheckOutcome.ERROR, trialRunId = trialRun),
            record(6, now - 3L * 24 * 60 * 60 * 1000, 70, transport = "Wi-Fi")
        )
        val summary = HistorySummary.from(records, nowMs = now)
        assertEquals(3, summary.count)
        assertEquals(3, summary.successCount)
        assertEquals((80 + 40 + 70) / 3.0, summary.averageScore!!, 1e-9)
        // Without the trial rows Mobile data averages 40, so Wi-Fi (75) is best.
        assertEquals("Wi-Fi", summary.bestTransport)
        assertEquals(2, summary.todayCount)

        val onlyTrials = records.filter { it.trialRunId != null }
        assertEquals(HistorySummary.EMPTY, HistorySummary.from(onlyTrials, now))
    }

    // --- Quick Settings tile text ---

    @Test
    fun tileSubtitleDescribesConnection() {
        assertEquals("Wi-Fi · -58 dBm", KonekTileText.subtitle(snapshot()))
        assertEquals("Wi-Fi · 5 GHz", KonekTileText.subtitle(snapshot(rssi = null)))
        assertEquals("Mobile · LTE", KonekTileText.subtitle(snapshot(wifi = false, mobile = true)))
        assertEquals("Wi-Fi · No internet", KonekTileText.subtitle(snapshot(internet = false)))
        assertEquals("Offline", KonekTileText.subtitle(snapshot(wifi = false, mobile = false, internet = false)))
        assertEquals("Offline", KonekTileText.subtitle(null))
        assertTrue(KonekTileText.isOnline(snapshot()))
        assertFalse(KonekTileText.isOnline(snapshot(internet = false)))
        assertFalse(KonekTileText.isOnline(null))
    }
}
