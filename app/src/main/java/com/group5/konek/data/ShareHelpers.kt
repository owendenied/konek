package com.group5.konek.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.group5.konek.domain.CheckEvaluation
import com.group5.konek.domain.CheckRecordEntity
import com.group5.konek.domain.CheckRecords
import com.group5.konek.domain.Requirements
import com.group5.konek.domain.TrialSummary
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Export and share helpers for the Android share sheet.
 *
 * The CSV/text builders (HistoryCsv, TrialReportCsv, TrialReportText, ResultShareText) are pure
 * Kotlin and unit-tested. The build*Intent functions write files under cacheDir/exports/ and
 * return a ready chooser Intent; launch it from an Activity context:
 *
 *     context.startActivity(buildHistoryCsvShareIntent(context, records))
 *
 * File writes are small (a few KB) and synchronous; call from Dispatchers.IO if the history is
 * very large.
 */

private const val EXPORT_DIR = "exports"
private const val CSV_MIME = "text/csv"
private const val TEXT_MIME = "text/plain"
private const val STALE_EXPORT_AGE_MS = 24L * 60L * 60L * 1000L

private val ISO_LOCAL_WITH_OFFSET: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)

private val FILE_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.US)

private val HUMAN_TIME: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.US)

/** RFC 4180 CSV helpers shared by the exporters. */
object Csv {
    const val LINE_END = "\r\n"

    /** Quotes [value] when it contains a comma, quote, CR, or LF; doubles embedded quotes. */
    fun escape(value: String?): String {
        if (value == null) return ""
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    fun row(fields: List<String?>): String = fields.joinToString(",") { escape(it) }

    /** Plain decimal with a dot separator, never locale-dependent. */
    fun decimal(value: Double?, digits: Int = 2): String =
        value?.let { String.format(Locale.US, "%.${digits}f", it) } ?: ""
}

/** CSV export of the check history. */
object HistoryCsv {

    val HEADER: List<String> = listOf(
        "id",
        "time",
        "outcome",
        "activity",
        "overall_score",
        "overall_grade",
        "activity_grade",
        "latency_ms",
        "jitter_ms",
        "failed_requests",
        "total_requests",
        "data_used_kb",
        "duration_ms",
        "transport",
        "network_detail",
        "signal_dbm",
        "trial_run_id"
    )

    /**
     * One header row plus one row per record, CRLF line endings, RFC 4180 quoting.
     * `time` is ISO-8601 local time with offset, e.g. 2026-11-28T14:05:09+08:00.
     */
    fun format(records: List<CheckRecordEntity>, zone: ZoneId = ZoneId.systemDefault()): String {
        val builder = StringBuilder()
        builder.append(Csv.row(HEADER)).append(Csv.LINE_END)
        records.forEach { record ->
            builder.append(
                Csv.row(
                    listOf(
                        record.id.toString(),
                        isoLocal(record.epochMs, zone),
                        record.outcome.name,
                        record.pickedActivity.label,
                        record.overallScore?.toString(),
                        record.overallGrade?.label,
                        record.pickedGrade?.label,
                        record.latencyMs?.toString(),
                        record.jitterMs?.toString(),
                        record.failedCount?.toString(),
                        record.totalRequests.toString(),
                        Csv.decimal(record.dataUsedKb),
                        record.durationMs.toString(),
                        record.transport,
                        record.networkDetail,
                        record.signalDbm?.toString(),
                        record.trialRunId?.toString()
                    )
                )
            ).append(Csv.LINE_END)
        }
        return builder.toString()
    }

    fun isoLocal(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        ISO_LOCAL_WITH_OFFSET.format(Instant.ofEpochMilli(epochMs).atZone(zone))
}

/** CSV export of one trial run: per-trial table followed by the R1/R2 summary block. */
object TrialReportCsv {

    val HEADER: List<String> = listOf(
        "trial",
        "outcome",
        "duration_ms",
        "data_used_kb",
        "latency_ms",
        "jitter_ms",
        "failed_requests",
        "r1_pass",
        "r2_pass"
    )

    fun format(summary: TrialSummary, zone: ZoneId = ZoneId.systemDefault()): String {
        val builder = StringBuilder()
        builder.append(Csv.row(HEADER)).append(Csv.LINE_END)
        summary.rows.forEach { row ->
            builder.append(
                Csv.row(
                    listOf(
                        row.index.toString(),
                        row.outcome.name,
                        row.durationMs.toString(),
                        Csv.decimal(row.dataUsedKb),
                        row.latencyMs?.toString(),
                        row.jitterMs?.toString(),
                        row.failedCount?.toString(),
                        if (row.passesR1) "yes" else "no",
                        if (row.passesR2) "yes" else "no"
                    )
                )
            ).append(Csv.LINE_END)
        }
        builder.append(Csv.LINE_END)
        val summaryRows = listOf(
            listOf("trial_run_started", HistoryCsv.isoLocal(summary.trialRunId, zone)),
            listOf("trials_requested", summary.requestedCount.toString()),
            listOf("trials_completed", summary.completedCount.toString()),
            listOf("cancelled", if (summary.cancelled) "yes" else "no"),
            listOf("successful_checks", summary.successCount.toString()),
            listOf(
                "r1_pass (<= ${Requirements.R1_MAX_DURATION_MS} ms)",
                "${summary.r1PassCount}/${summary.requestedCount}"
            ),
            listOf(
                "r2_pass (<= ${Csv.decimal(Requirements.R2_MAX_DATA_KB, 0)} KB)",
                "${summary.r2PassCount}/${summary.requestedCount}"
            ),
            listOf("median_duration_ms", summary.medianDurationMs?.toString()),
            listOf("min_duration_ms", summary.minDurationMs?.toString()),
            listOf("max_duration_ms", summary.maxDurationMs?.toString()),
            listOf("average_data_kb", Csv.decimal(summary.averageDataKb)),
            listOf("max_data_kb", Csv.decimal(summary.maxDataKb))
        )
        summaryRows.forEach { builder.append(Csv.row(it)).append(Csv.LINE_END) }
        return builder.toString()
    }
}

/** Short plain-text summary of a trial run for the share sheet's message body. */
object TrialReportText {
    fun format(summary: TrialSummary, zone: ZoneId = ZoneId.systemDefault()): String {
        val started = HUMAN_TIME.format(Instant.ofEpochMilli(summary.trialRunId).atZone(zone))
        val lines = mutableListOf(
            "Konek trial run, $started",
            "Trials: ${summary.completedCount}/${summary.requestedCount}" +
                if (summary.cancelled) " (stopped early)" else "",
            "R1 (check done in <= 6 s): ${summary.r1PassCount}/${summary.requestedCount} passed",
            "R2 (data used <= 20 KB): ${summary.r2PassCount}/${summary.requestedCount} passed"
        )
        val median = summary.medianDurationMs
        val min = summary.minDurationMs
        val max = summary.maxDurationMs
        if (median != null && min != null && max != null) {
            lines += "Duration: median $median ms (min $min, max $max)"
        }
        summary.averageDataKb?.let { avg ->
            lines += "Data used: average ${Csv.decimal(avg, 1)} KB" +
                (summary.maxDataKb?.let { ", max ${Csv.decimal(it, 1)} KB" } ?: "")
        }
        return lines.joinToString("\n")
    }
}

/** Plain-text summary of a single check result for the share sheet. */
object ResultShareText {
    fun format(
        evaluation: CheckEvaluation,
        epochMs: Long? = null,
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val metrics = evaluation.metrics
        val snapshot = evaluation.networkSnapshot
        val lossPercent = if (metrics.totalRequests > 0) {
            metrics.failedCount * 100 / metrics.totalRequests
        } else {
            0
        }
        val detail = CheckRecords.networkDetailOf(snapshot)
        val network = listOfNotNull(
            snapshot.transport,
            detail,
            snapshot.activeSignalDbm?.let { "$it dBm" }
        ).joinToString(", ")
        val time = epochMs?.let { HUMAN_TIME.format(Instant.ofEpochMilli(it).atZone(zone)) }
            ?: evaluation.timestampLabel
        val estimateNote = if (evaluation.pickedActivity.isEstimate) " (estimate)" else ""
        return listOf(
            "Konek check: ${evaluation.pickedGrade.label} for ${evaluation.pickedActivity.label.lowercase(Locale.US)}$estimateNote",
            "Score: ${evaluation.overallScore}/100 (${evaluation.overallGrade.label})",
            "Latency ${metrics.latencyMs} ms, jitter ${metrics.jitterMs} ms, " +
                "loss ${metrics.failedCount}/${metrics.totalRequests} ($lossPercent%)",
            "Data used: ${Csv.decimal(metrics.dataUsedKb, 1)} KB",
            "Network: $network",
            "Checked: $time"
        ).joinToString("\n")
    }
}

/**
 * Writes the history CSV to cacheDir/exports/konek_history_<yyyyMMdd_HHmm>.csv and returns an
 * ACTION_SEND chooser that shares it through the app's FileProvider with read permission granted.
 */
fun buildHistoryCsvShareIntent(context: Context, records: List<CheckRecordEntity>): Intent {
    val file = writeExport(context, "konek_history", HistoryCsv.format(records))
    val uri = exportUri(context, file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = CSV_MIME
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Konek check history")
        putExtra(Intent.EXTRA_TEXT, "Konek check history (${records.size} checks)")
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, "Export check history")
}

/**
 * Writes the trial table as CSV (konek_trials_<yyyyMMdd_HHmm>.csv) and returns an ACTION_SEND
 * chooser with the file attached and the R1/R2 pass counts as the message text.
 */
fun buildTrialReportShareIntent(context: Context, summary: TrialSummary): Intent {
    val file = writeExport(context, "konek_trials", TrialReportCsv.format(summary))
    val uri = exportUri(context, file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = CSV_MIME
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Konek trial report")
        putExtra(Intent.EXTRA_TEXT, TrialReportText.format(summary))
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, "Share trial report")
}

/**
 * Plain-text share of one check result (verdict for the picked activity, score, latency, jitter,
 * loss, data used, network, time). Pass [epochMs] (e.g. KonekViewModel.lastCheckEpochMs) for an
 * absolute time; otherwise the evaluation's relative label ("today 2:15 PM") is used.
 */
fun buildResultShareIntent(evaluation: CheckEvaluation, epochMs: Long? = null): Intent {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = TEXT_MIME
        putExtra(Intent.EXTRA_SUBJECT, "Konek connection check")
        putExtra(Intent.EXTRA_TEXT, ResultShareText.format(evaluation, epochMs))
    }
    return Intent.createChooser(send, "Share result")
}

private fun writeExport(context: Context, prefix: String, content: String): File {
    val dir = File(context.cacheDir, EXPORT_DIR).apply { mkdirs() }
    val now = System.currentTimeMillis()
    dir.listFiles()?.forEach { old ->
        if (now - old.lastModified() > STALE_EXPORT_AGE_MS) old.delete()
    }
    val stamp = FILE_STAMP.format(Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()))
    val file = File(dir, "${prefix}_$stamp.csv")
    file.writeText(content, Charsets.UTF_8)
    return file
}

private fun exportUri(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
