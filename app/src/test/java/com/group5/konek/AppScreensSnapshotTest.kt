package com.group5.konek

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.core.app.ActivityOptionsCompat
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.CheckOutcome
import com.group5.konek.domain.CheckRecordEntity
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.HistorySummary
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.TrialRow
import com.group5.konek.domain.TrialState
import com.group5.konek.domain.TrialSummary
import com.group5.konek.domain.startOfTodayEpochMs
import com.group5.konek.ui.screens.DetailsScreen
import com.group5.konek.ui.screens.HistoryScreen
import com.group5.konek.ui.screens.TrialsScreen
import com.group5.konek.ui.theme.KonekTheme
import org.junit.Rule
import org.junit.Test

/**
 * Paparazzi renders of the navigation shell, History, Test lab (Trials) and Network screens in
 * light and dark. Run: `gradlew recordPaparazziDebug`; PNGs land in `app/src/test/snapshots/images/`.
 */
class AppScreensSnapshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(softButtons = false),
        maxPercentDifference = 0.1
    )

    private val registryOwner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?
            ) = Unit
        }
    }

    private fun shot(dark: Boolean = false, content: @Composable () -> Unit) = paparazzi.snapshot {
        CompositionLocalProvider(
            LocalActivityResultRegistryOwner provides registryOwner,
            LocalInspectionMode provides true
        ) {
            KonekTheme(darkTheme = dark) { content() }
        }
    }

    // ---------- Sample data ----------

    private val todayStart = startOfTodayEpochMs()
    private val now = todayStart + hours(18.0)
    private val yesterday = todayStart - hours(24.0)

    private fun hours(h: Double) = (h * 3_600_000).toLong()

    private var nextId = 1L

    private fun ok(
        at: Long,
        score: Int,
        grade: ConnectionGrade,
        activity: ActivityType = ActivityType.ONLINE_QUIZ,
        transport: String = "Wi-Fi",
        detail: String = if (transport == "Wi-Fi") "5 GHz" else "LTE",
        latency: Int = 48,
        kb: Double = 6.4,
        durationMs: Long = 3_100,
        trialRunId: Long? = null
    ) = CheckRecordEntity(
        id = nextId++, epochMs = at, pickedActivity = activity, overallScore = score,
        overallGrade = grade, pickedGrade = grade, latencyMs = latency, jitterMs = 9,
        failedCount = 0, totalRequests = 10, dataUsedKb = kb, durationMs = durationMs,
        transport = transport, networkDetail = detail, signalDbm = -58,
        outcome = CheckOutcome.SUCCESS, trialRunId = trialRunId
    )

    private fun failed(at: Long, outcome: CheckOutcome, transport: String = "Wi-Fi") = CheckRecordEntity(
        id = nextId++, epochMs = at, pickedActivity = ActivityType.VIDEO_CALL, overallScore = null,
        overallGrade = null, pickedGrade = null, latencyMs = null, jitterMs = null,
        failedCount = null, totalRequests = 10, dataUsedKb = null, durationMs = 4_200,
        transport = transport, networkDetail = "5 GHz", signalDbm = -81,
        outcome = outcome, trialRunId = null
    )

    private val records: List<CheckRecordEntity> by lazy {
        val trialRun = todayStart + hours(16.0)
        listOf(
            // Today (newest first)
            ok(todayStart + hours(17.5), 82, ConnectionGrade.GOOD),
            ok(todayStart + hours(16.4), 88, ConnectionGrade.GOOD, durationMs = 3_400, trialRunId = trialRun),
            ok(todayStart + hours(16.2), 85, ConnectionGrade.GOOD, durationMs = 3_000, trialRunId = trialRun),
            ok(todayStart + hours(16.0), 84, ConnectionGrade.GOOD, durationMs = 4_600, trialRunId = trialRun),
            failed(todayStart + hours(14.25), CheckOutcome.NO_INTERNET),
            ok(todayStart + hours(13.0), 61, ConnectionGrade.FAIR, ActivityType.VIDEO_CALL, "Mobile data", latency = 96, kb = 7.0, durationMs = 4_000),
            ok(todayStart + hours(11.0), 74, ConnectionGrade.GOOD, ActivityType.MESSAGING),
            ok(todayStart + hours(9.0), 38, ConnectionGrade.POOR, ActivityType.MOBILE_GAMES, latency = 310, kb = 7.4, durationMs = 5_200),
            // Yesterday
            ok(yesterday + hours(20.0), 66, ConnectionGrade.FAIR, ActivityType.VIDEO_CALL, "Mobile data", latency = 88, kb = 6.9),
            failed(yesterday + hours(18.5), CheckOutcome.INTERRUPTED),
            ok(yesterday + hours(15.0), 91, ConnectionGrade.GOOD, latency = 31, kb = 6.1, durationMs = 2_800),
            ok(yesterday + hours(10.0), 55, ConnectionGrade.FAIR, ActivityType.SUBMIT_FILE, "Mobile data", latency = 140, kb = 7.2),
            ok(yesterday + hours(8.5), 79, ConnectionGrade.GOOD, ActivityType.MESSAGING)
        )
    }

    @Composable
    private fun HistorySample() = HistoryScreen(
        records = records,
        summary = HistorySummary.from(records, now),
        onRunCheck = {}, onDeleteRecord = {}, onClearHistory = {},
        nowMs = now
    )

    private fun trialRows(n: Int, mixed: Boolean): List<TrialRow> = (1..n).map { i ->
        val slowFirst = if (i == 1) 1_900L else 0L
        when {
            mixed && i == 4 -> TrialRow(i, 6_000L + 1_800, null, null, null, null, CheckOutcome.NO_INTERNET)
            mixed && i == 7 -> TrialRow(i, 6_400, 6.6, 410, 120, 1, CheckOutcome.SUCCESS)
            else -> TrialRow(
                index = i,
                durationMs = 2_900L + (i * 137L % 600L) + slowFirst,
                dataUsedKb = 6.0 + (i % 4) * 0.2,
                latencyMs = 44 + (i * 7 % 20),
                jitterMs = 8,
                failedCount = 0,
                outcome = CheckOutcome.SUCCESS
            )
        }
    }

    private val wifi = NetworkSnapshot(
        transport = "Wi-Fi", isWifiInUse = true, wifiRssiDbm = -58, wifiBand = "5 GHz",
        linkSpeedMbps = 433, wifiStandard = "Wi-Fi 5", hasInternet = true,
        wifiSsid = "HomeNet-5G", isMobileInUse = false, mobileNetworkType = "LTE",
        mobileRsrpDbm = -94, ipAddress = "192.168.1.23", isWifiEnabled = true,
        isMobileDataEnabled = true
    )

    @Composable
    private fun NetworkSample(hasPhone: Boolean = false) = DetailsScreen(
        snapshot = wifi, hasLocationPermission = true, hasPhonePermission = hasPhone,
        lastMetrics = ProbeMetrics(latencyMs = 48, jitterMs = 9, failedCount = 0, dataUsedKb = 6.4),
        lastCheckLabel = "today 2:15 PM", todaySwitchCount = 2,
        onPermissionsUpdated = {}, onRunCheck = {}, onOpenSwitchLog = {},
        onReplayOnboarding = {}, onClearAllSpots = {}, onClearAllSwitchLogs = {},
        onOpenTrials = {}, onClearHistory = {}
    )

    /** History inside the real Scaffold + NavigationBar shell. */
    @Composable
    private fun Shell(tab: MainTab, content: @Composable () -> Unit) {
        Scaffold(
            containerColor = KonekTheme.colors.background,
            bottomBar = { KonekNavigationBar(selectedTab = tab, onSelectTab = {}) }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) { content() }
        }
    }

    // ---------- History ----------

    @Test fun history() = shot { Shell(MainTab.HISTORY) { HistorySample() } }

    @Test fun history_dark() = shot(dark = true) { Shell(MainTab.HISTORY) { HistorySample() } }

    @Test fun history_empty() = shot {
        Shell(MainTab.HISTORY) {
            HistoryScreen(
                records = emptyList(), summary = HistorySummary.EMPTY,
                onRunCheck = {}, onDeleteRecord = {}, onClearHistory = {}, nowMs = now
            )
        }
    }

    // ---------- Test lab ----------

    @Composable
    private fun Trials(state: TrialState) =
        TrialsScreen(trialState = state, onStartTrials = { true }, onCancelTrials = {}, onBack = {})

    private val runningState = TrialState.Running(current = 4, total = 10, completed = trialRows(3, false), trialRunId = 1L)
    private val doneAllPass = TrialState.Done(TrialSummary(1L, 10, trialRows(10, false)))
    private val doneMixed = TrialState.Done(TrialSummary(1L, 10, trialRows(10, true)))

    @Test fun trials_idle() = shot { Trials(TrialState.Idle) }

    @Test fun trials_running() = shot { Trials(runningState) }

    @Test fun trials_done_pass() = shot { Trials(doneAllPass) }

    @Test fun trials_done_mixed() = shot { Trials(doneMixed) }

    @Test fun trials_done_cancelled_dark() = shot(dark = true) {
        Trials(TrialState.Done(TrialSummary(1L, 10, trialRows(5, false), cancelled = true)))
    }

    /** Tall render so the whole report (table, note, actions) is visible in one PNG. */
    @Test fun trials_done_mixed_full() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_6.copy(softButtons = false, screenHeight = 5000))
        shot { Trials(doneMixed) }
    }

    @Test fun history_full_dark() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_6.copy(softButtons = false, screenHeight = 5200))
        shot(dark = true) { HistorySample() }
    }

    @Test fun network_full() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.PIXEL_6.copy(softButtons = false, screenHeight = 4200))
        shot { NetworkSample() }
    }

    @Test fun trials_idle_dark() = shot(dark = true) { Trials(TrialState.Idle) }

    @Test fun trials_running_dark() = shot(dark = true) { Trials(runningState) }

    // ---------- Network ----------

    @Test fun network() = shot { Shell(MainTab.NETWORK) { NetworkSample() } }

    @Test fun network_dark() = shot(dark = true) { Shell(MainTab.NETWORK) { NetworkSample(hasPhone = true) } }

    // ---------- Navigation bar ----------

    @Test fun nav_bar() = paparazzi.snapshot {
        KonekTheme(darkTheme = false) { KonekNavigationBar(selectedTab = MainTab.CHECK, onSelectTab = {}) }
    }

    @Test fun nav_bar_dark() = paparazzi.snapshot {
        KonekTheme(darkTheme = true) { KonekNavigationBar(selectedTab = MainTab.HISTORY, onSelectTab = {}) }
    }
}
