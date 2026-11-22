package com.group5.konek.domain

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Student activities evaluated by Konek against network latency, jitter, packet loss, and signal.
 */
enum class ActivityType(
    val label: String,
    val buttonSubtext: String,
    val isEstimate: Boolean = false
) {
    MESSAGING("Messaging", "for messaging"),
    ONLINE_QUIZ("Online quiz", "for online quiz"),
    VIDEO_CALL("Video call", "for video call"),
    MOBILE_GAMES("Mobile games", "for mobile games"),
    SUBMIT_FILE("Submit a file", "for submitting a file", isEstimate = true)
}

/**
 * Traffic-light suitability grade for an activity or overall connection check.
 */
enum class ConnectionGrade(val label: String) {
    GOOD("Good"),
    FAIR("Fair"),
    POOR("Poor");

    /** Numeric ordering where higher values indicate a better connection grade. */
    val rankWeight: Int
        get() = when (this) {
            GOOD -> 3
            FAIR -> 2
            POOR -> 1
        }
}

/**
 * Aggregated metrics produced by a single HTTPS probe run (up to 10 requests).
 */
data class ProbeMetrics(
    val latencyMs: Int,
    val jitterMs: Int,
    val failedCount: Int,
    val totalRequests: Int = 10,
    val dataUsedKb: Double
)

/**
 * Classification of why a device currently cannot reach the internet.
 */
enum class OfflineReason {
    NONE,
    AIRPLANE_MODE,
    RADIOS_OFF,
    NO_SIGNAL,
    CAPTIVE_OR_NO_INTERNET
}

/**
 * Zero-data snapshot of the active and standby network interfaces read from Android system services.
 */
data class NetworkSnapshot(
    val transport: String,
    val isWifiInUse: Boolean,
    val wifiRssiDbm: Int?,
    val wifiBand: String?,
    val linkSpeedMbps: Int?,
    val wifiStandard: String?,
    val hasInternet: Boolean,
    val wifiSsid: String,
    val isMobileInUse: Boolean,
    val mobileNetworkType: String?,
    val mobileRsrpDbm: Int?,
    val ipAddress: String,
    val isWifiEnabled: Boolean = false,
    val isMobileDataEnabled: Boolean = false,
    val isAirplaneModeOn: Boolean = false,
    val offlineReason: OfflineReason = OfflineReason.NONE
) {
    /** Active radio signal strength in dBm, prioritizing whichever transport is currently in use. */
    val activeSignalDbm: Int?
        get() = when {
            isWifiInUse -> wifiRssiDbm
            isMobileInUse -> mobileRsrpDbm
            else -> wifiRssiDbm ?: mobileRsrpDbm
        }

    /** True when either Wi-Fi or mobile data is connected to an access point or cell tower. */
    val isConnected: Boolean
        get() = isWifiInUse || isMobileInUse || !transport.equals("No connection", ignoreCase = true)

    /** Concise status pill string matching the Check header UI (e.g. "Wi-Fi, 5 GHz", "Airplane mode"). */
    fun statusPillText(): String = when {
        offlineReason == OfflineReason.AIRPLANE_MODE -> "Airplane mode"
        offlineReason == OfflineReason.RADIOS_OFF -> "Wi-Fi & data off"
        offlineReason == OfflineReason.NO_SIGNAL -> "No signal"
        !isConnected -> "No connection"
        !hasInternet || offlineReason == OfflineReason.CAPTIVE_OR_NO_INTERNET -> "$transport, no internet"
        isWifiInUse && !wifiBand.isNullOrBlank() -> "Wi-Fi, $wifiBand"
        isMobileInUse && !mobileNetworkType.isNullOrBlank() -> "Mobile data, $mobileNetworkType"
        else -> transport
    }
}

/**
 * Complete evaluated result shown on the Result screen and optionally saved to My Spots.
 */
data class CheckEvaluation(
    val overallScore: Int,
    val overallGrade: ConnectionGrade,
    val pickedActivity: ActivityType,
    val pickedGrade: ConnectionGrade,
    val bannerMessage: String,
    val activityGrades: Map<ActivityType, ConnectionGrade>,
    val metrics: ProbeMetrics,
    val networkSnapshot: NetworkSnapshot,
    val timestampLabel: String
)

/**
 * Thermal band for the zero-data Hot and Cold signal meter.
 */
enum class ThermalLevel {
    COLD,
    WARM,
    HOT
}

/**
 * Directional movement trend between consecutive Hot and Cold dBm readings.
 */
enum class SignalTrend {
    STRONGER,
    WEAKER,
    STEADY
}

/**
 * Live state emitted by HotColdTracker as the student walks to find stronger signal.
 */
data class HotColdState(
    val currentDbm: Int,
    val strongestDbm: Int,
    val segmentsFilled: Int,
    val thermalLevel: ThermalLevel,
    val headline: String,
    val isGoodToSave: Boolean,
    val trend: SignalTrend = SignalTrend.STEADY,
    val isNewPeak: Boolean = false,
    val normalizedSignalLevel: Float = 50f
)

/**
 * Persisted connection spot measurement grouped by campus/boarding building.
 */
@Entity(tableName = "saved_spots")
data class SavedSpotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val buildingName: String,
    val spotName: String,
    val score: Int,
    val networkType: String,
    val timestampLabel: String,
    val epochMs: Long,
    val latencyMs: Int,
    val jitterMs: Int,
    val failedCount: Int,
    val gradeMessaging: ConnectionGrade,
    val gradeQuiz: ConnectionGrade,
    val gradeVideo: ConnectionGrade,
    val gradeGames: ConnectionGrade,
    val gradeSubmit: ConnectionGrade
) {
    /** Returns the stored grade corresponding to the given [activity]. */
    fun gradeFor(activity: ActivityType): ConnectionGrade = when (activity) {
        ActivityType.MESSAGING -> gradeMessaging
        ActivityType.ONLINE_QUIZ -> gradeQuiz
        ActivityType.VIDEO_CALL -> gradeVideo
        ActivityType.MOBILE_GAMES -> gradeGames
        ActivityType.SUBMIT_FILE -> gradeSubmit
    }
}

/**
 * Recorded vertical handoff between Wi-Fi and Mobile data with IP address transition and gap timing.
 */
@Entity(tableName = "switch_logs")
data class SwitchLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fromNetwork: String,
    val toNetwork: String,
    val fromIp: String,
    val toIp: String,
    val gapSeconds: Double,
    val timeLabel: String,
    val dayGroup: String,
    val statusBadge: String?,
    val epochMs: Long
)

/**
 * Dynamic Wi-Fi vs Mobile data comparison card for spots tested on both transports.
 */
data class RoomNetworkAdvice(
    val roomName: String,
    val wifiGrade: ConnectionGrade,
    val mobileGrade: ConnectionGrade,
    val recommendationText: String
)

/**
 * Returns local midnight (00:00:00.000) epoch milliseconds for the day containing [nowMs].
 */
fun startOfTodayEpochMs(nowMs: Long = System.currentTimeMillis()): Long {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = nowMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return calendar.timeInMillis
}

/**
 * Formats [epochMs] relative to [nowMs] as "today 2:15 PM", "yesterday 6:10 PM", or "Nov 18, 9:30 AM".
 */
fun formatRelativeTimestamp(
    epochMs: Long,
    nowMs: Long = System.currentTimeMillis()
): String {
    val todayStart = startOfTodayEpochMs(nowMs)
    val yesterdayStart = Calendar.getInstance().apply {
        timeInMillis = todayStart
        add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis

    val date = Date(epochMs)
    val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
    return when {
        epochMs >= todayStart -> "today ${timeFormat.format(date)}"
        epochMs >= yesterdayStart -> "yesterday ${timeFormat.format(date)}"
        else -> SimpleDateFormat("MMM d, h:mm a", Locale.US).format(date)
    }
}

/**
 * Formats [epochMs] relative to [nowMs] as section header "TODAY", "YESTERDAY", or "NOV 18".
 */
fun formatDayGroup(
    epochMs: Long,
    nowMs: Long = System.currentTimeMillis()
): String {
    val todayStart = startOfTodayEpochMs(nowMs)
    val yesterdayStart = Calendar.getInstance().apply {
        timeInMillis = todayStart
        add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis

    return when {
        epochMs >= todayStart -> "TODAY"
        epochMs >= yesterdayStart -> "YESTERDAY"
        else -> SimpleDateFormat("MMM d", Locale.US).format(Date(epochMs)).uppercase(Locale.US)
    }
}
