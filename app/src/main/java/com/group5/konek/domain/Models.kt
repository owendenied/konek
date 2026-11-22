package com.group5.konek.domain

import androidx.room.Entity
import androidx.room.PrimaryKey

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
    val ipAddress: String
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

    /** Concise status pill string matching the Check header UI (e.g. "Wi-Fi, 5 GHz"). */
    fun statusPillText(): String = when {
        !isConnected -> "No connection"
        !hasInternet -> "$transport, no internet"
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
 * Live state emitted by HotColdTracker as the student walks to find stronger signal.
 */
data class HotColdState(
    val currentDbm: Int,
    val strongestDbm: Int,
    val segmentsFilled: Int,
    val thermalLevel: ThermalLevel,
    val headline: String,
    val isGoodToSave: Boolean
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
