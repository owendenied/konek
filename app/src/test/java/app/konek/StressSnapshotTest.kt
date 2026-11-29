package app.konek

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import app.cash.paparazzi.DeviceConfig
import com.android.resources.Density
import app.cash.paparazzi.Paparazzi
import app.konek.domain.ActivityType
import app.konek.domain.CheckOutcome
import app.konek.domain.CheckRecordEntity
import app.konek.domain.ConnectionGrade
import app.konek.domain.HistorySummary
import app.konek.domain.HotColdTracker
import app.konek.domain.NetworkSnapshot
import app.konek.domain.OfflineReason
import app.konek.domain.ProbeMetrics
import app.konek.domain.RoomNetworkAdvice
import app.konek.domain.SavedSpotEntity
import app.konek.domain.ScoringEngine
import app.konek.domain.SwitchLogEntity
import app.konek.domain.TrialRow
import app.konek.domain.TrialState
import app.konek.domain.TrialSummary
import app.konek.domain.startOfTodayEpochMs
import app.konek.ui.CheckState
import app.konek.ui.screens.CheckScreen
import app.konek.ui.screens.DetailsScreen
import app.konek.ui.screens.HistoryScreen
import app.konek.ui.screens.HotAndColdScreen
import app.konek.ui.screens.MySpotsScreen
import app.konek.ui.screens.OnboardingScreen
import app.konek.ui.screens.SwitchLogScreen
import app.konek.ui.screens.TrialsScreen
import app.konek.ui.screens.check.ExplainerTopic
import app.konek.ui.screens.check.MetricsExplainerContent
import app.konek.ui.screens.check.SaveSpotSheetContent
import app.konek.ui.theme.KonekTheme
import org.junit.Rule
import org.junit.Test

/**
 * Layout stress renders: every main screen on a small phone (Nexus 5, 360dp wide) at the default
 * font size and at 130 % font scale, filled with long real-world content (long Wi-Fi and spot
 * names, carrier strings, 4-digit latencies, Fair/Poor verdict sentences). Each test writes
 * `<test>_small.png` and `<test>_large.png` at device resolution (xhdpi, 720px wide).
 */
class StressSnapshotTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = SMALL, maxPercentDifference = 0.1, useDeviceResolution = true)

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

    /**
     * Renders [content] at 360dp wide, once at font scale 1.0 ("small") and once at 1.3
     * ("large"). [heightDp] makes the canvas taller so a whole scrolling screen fits.
     */
    private fun stress(heightDp: Int = 640, dark: Boolean = false, content: @Composable () -> Unit) {
        listOf("small" to 1f, "large" to 1.3f).forEach { (name, scale) ->
            paparazzi.unsafeUpdateConfig(
                deviceConfig = SMALL.copy(screenHeight = heightDp * 2, fontScale = scale)
            )
            paparazzi.snapshot(name = name) {
                CompositionLocalProvider(
                    LocalActivityResultRegistryOwner provides registryOwner,
                    LocalInspectionMode provides true
                ) {
                    KonekTheme(darkTheme = dark) { content() }
                }
            }
        }
    }

    // ---------- Long real-world sample data ----------

    private val wifi = NetworkSnapshot(
        transport = "Wi-Fi", isWifiInUse = true, wifiRssiDbm = -71, wifiBand = "2.4 GHz",
        linkSpeedMbps = 1201, wifiStandard = "Wi-Fi 6 (802.11ax)", hasInternet = true,
        wifiSsid = "PLDTHOMEFIBR_5G_A1B2C3D4", isMobileInUse = false, mobileNetworkType = "5G NSA",
        mobileRsrpDbm = -113, ipAddress = "192.168.100.254", isWifiEnabled = true,
        isMobileDataEnabled = true
    )
    private val mobile = wifi.copy(
        transport = "Mobile data", isWifiInUse = false, isMobileInUse = true,
        wifiRssiDbm = null, wifiBand = null, linkSpeedMbps = null, wifiStandard = null,
        wifiSsid = "", ipAddress = "100.112.205.231"
    )
    private val mobileNoInternet = mobile.copy(
        hasInternet = false, offlineReason = OfflineReason.CAPTIVE_OR_NO_INTERNET
    )

    private val goodMetrics = ProbeMetrics(latencyMs = 128, jitterMs = 34, failedCount = 0, dataUsedKb = 12.8)
    private val fairMetrics = ProbeMetrics(latencyMs = 310, jitterMs = 96, failedCount = 0, dataUsedKb = 14.6)
    private val poorMetrics = ProbeMetrics(latencyMs = 1240, jitterMs = 310, failedCount = 3, dataUsedKb = 18.4)

    private fun eval(metrics: ProbeMetrics, activity: ActivityType, snapshot: NetworkSnapshot = mobile) =
        ScoringEngine.evaluate(
            pickedActivity = activity,
            metrics = metrics,
            networkSnapshot = snapshot,
            timestampLabel = "yesterday 11:58 PM"
        )

    @Composable
    private fun Check(
        state: CheckState,
        snapshot: NetworkSnapshot = mobile,
        activity: ActivityType = ActivityType.SUBMIT_FILE
    ) = CheckScreen(
        checkState = state,
        snapshot = snapshot,
        selectedActivity = activity,
        isSaveSheetVisible = false,
        existingBuildings = listOf("College of Engineering Annex"),
        defaultBuilding = "College of Engineering Annex",
        onSelectActivity = {}, onStartCheck = {}, onCancelCheck = {}, onBackToIdle = {},
        onOpenSaveSheet = {}, onDismissSaveSheet = {}, onSaveSpot = { _, _ -> },
        onOpenHotAndCold = {}, onOpenDetails = {}, onViewSwitchLog = {}
    )

    // ---------- Check ----------

    @Test fun idle() = stress { Check(CheckState.Idle) }

    @Test fun idle_dark() = stress(dark = true) { Check(CheckState.Idle, wifi, ActivityType.MOBILE_GAMES) }

    @Test fun idle_no_internet() = stress { Check(CheckState.Idle, mobileNoInternet) }

    @Test fun checking() = stress {
        Check(
            CheckState.Checking(completedRequests = 7, lastRttMs = 1240, rttHistory = listOf(980, 1240, 410, 1105, 1240, 870)),
            activity = ActivityType.VIDEO_CALL
        )
    }

    @Test fun result_good() = stress(heightDp = 1500) {
        Check(CheckState.Result(eval(goodMetrics, ActivityType.SUBMIT_FILE, wifi)))
    }

    @Test fun result_fair() = stress(heightDp = 1500) {
        Check(CheckState.Result(eval(fairMetrics, ActivityType.ONLINE_QUIZ)))
    }

    @Test fun result_poor() = stress(heightDp = 1500) {
        Check(CheckState.Result(eval(poorMetrics, ActivityType.MOBILE_GAMES)))
    }

    @Test fun explainer() = stress(heightDp = 1700) {
        Box(Modifier.fillMaxSize().background(KonekTheme.colors.surface).padding(top = 24.dp)) {
            MetricsExplainerContent(
                evaluation = eval(poorMetrics, ActivityType.SUBMIT_FILE),
                highlight = ExplainerTopic.LATENCY
            )
        }
    }

    @Test fun save_sheet() = stress(heightDp = 760) {
        Box(Modifier.fillMaxSize().background(KonekTheme.colors.surface).padding(top = 24.dp)) {
            SaveSpotSheetContent(
                evaluation = eval(fairMetrics, ActivityType.VIDEO_CALL),
                existingBuildings = listOf("College of Engineering Annex", "Main Library", "Boarding house"),
                defaultBuilding = "College of Engineering Annex",
                onDismiss = {},
                onSave = { _, _ -> }
            )
        }
    }

    @Test fun no_internet() = stress(heightDp = 900) {
        Check(CheckState.NoInternet("Mobile data"), mobileNoInternet)
    }

    @Test fun no_connection() = stress(heightDp = 900) {
        Check(
            CheckState.NoConnection(OfflineReason.RADIOS_OFF),
            mobile.copy(transport = "No connection", isMobileInUse = false, hasInternet = false, offlineReason = OfflineReason.RADIOS_OFF)
        )
    }

    @Test fun switched() = stress(heightDp = 1000) {
        Check(CheckState.Switched("Wi-Fi", "Mobile data", "192.168.100.254", "100.112.205.231", 12.4), mobile)
    }

    // ---------- Spots ----------

    private fun spot(id: Long, name: String, score: Int, net: String, latency: Int, building: String): SavedSpotEntity {
        val e = eval(goodMetrics.copy(latencyMs = latency), ActivityType.ONLINE_QUIZ)
        return SavedSpotEntity(
            id = id, buildingName = building, spotName = name, score = score,
            networkType = net, timestampLabel = "yesterday 11:58 PM", epochMs = System.currentTimeMillis(),
            latencyMs = latency, jitterMs = 12, failedCount = 0,
            gradeMessaging = e.activityGrades.getValue(ActivityType.MESSAGING),
            gradeQuiz = e.activityGrades.getValue(ActivityType.ONLINE_QUIZ),
            gradeVideo = e.activityGrades.getValue(ActivityType.VIDEO_CALL),
            gradeGames = e.activityGrades.getValue(ActivityType.MOBILE_GAMES),
            gradeSubmit = e.activityGrades.getValue(ActivityType.SUBMIT_FILE)
        )
    }

    @Test fun spots() = stress(heightDp = 1100) {
        val b = "College of Engineering Annex"
        MySpotsScreen(
            buildingsWithCounts = listOf(b to 3, "Boarding house near campus" to 12),
            selectedBuilding = b,
            selectedActivity = ActivityType.SUBMIT_FILE,
            rankedSpots = listOf(
                spot(1, "3rd floor study area near the library", 86, "Wi-Fi", 44, b),
                spot(2, "Faculty lounge beside the stairs, 2nd floor", 71, "Mobile data", 160, b),
                spot(3, "Canteen", 38, "Wi-Fi", 1240, b)
            ),
            roomAdviceList = listOf(
                RoomNetworkAdvice(
                    roomName = "3rd floor study area near the library",
                    wifiGrade = ConnectionGrade.FAIR,
                    mobileGrade = ConnectionGrade.GOOD,
                    recommendationText = "Use mobile data in 3rd floor study area near the library for submitting a file."
                )
            ),
            onSelectBuilding = {}, onSelectActivity = {}, onOpenHotAndCold = {},
            onRunCheck = {}, onDeleteSpot = {}
        )
    }

    // ---------- History ----------

    private val todayStart = startOfTodayEpochMs()
    private val now = todayStart + hours(23.0)
    private fun hours(h: Double) = (h * 3_600_000).toLong()
    private var nextId = 1L

    private fun record(
        at: Long, score: Int?, grade: ConnectionGrade?, activity: ActivityType, transport: String,
        detail: String, latency: Int?, kb: Double?, durationMs: Long,
        outcome: CheckOutcome = CheckOutcome.SUCCESS, trialRunId: Long? = null
    ) = CheckRecordEntity(
        id = nextId++, epochMs = at, pickedActivity = activity, overallScore = score,
        overallGrade = grade, pickedGrade = grade, latencyMs = latency, jitterMs = 9,
        failedCount = if (score == null) null else 0, totalRequests = 10, dataUsedKb = kb,
        durationMs = durationMs, transport = transport, networkDetail = detail, signalDbm = -58,
        outcome = outcome, trialRunId = trialRunId
    )

    private val records by lazy {
        listOf(
            record(todayStart + hours(22.9), 100, ConnectionGrade.GOOD, ActivityType.SUBMIT_FILE, "Mobile data", "5G NSA", 1240, 18.4, 12_400),
            record(todayStart + hours(21.0), 38, ConnectionGrade.POOR, ActivityType.MOBILE_GAMES, "Wi-Fi", "2.4 GHz", 1105, 17.9, 5_900),
            record(todayStart + hours(20.0), null, null, ActivityType.VIDEO_CALL, "Wi-Fi", "5 GHz", null, null, 4_200, CheckOutcome.INTERRUPTED),
            record(todayStart + hours(10.0), 61, ConnectionGrade.FAIR, ActivityType.MESSAGING, "Mobile data", "LTE", 310, 9.0, 4_000),
            record(todayStart + hours(9.0), null, null, ActivityType.ONLINE_QUIZ, "Mobile data", "LTE", null, null, 6_000, CheckOutcome.NO_INTERNET)
        )
    }

    @Test fun history() = stress(heightDp = 1500) {
        HistoryScreen(
            records = records, summary = HistorySummary.from(records, now),
            onRunCheck = {}, onDeleteRecord = {}, onClearHistory = {}, nowMs = now
        )
    }

    @Test fun history_shell() = stress {
        Scaffold(
            containerColor = KonekTheme.colors.background,
            bottomBar = { KonekNavigationBar(selectedTab = MainTab.HISTORY, onSelectTab = {}) }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                HistoryScreen(
                    records = records, summary = HistorySummary.from(records, now),
                    onRunCheck = {}, onDeleteRecord = {}, onClearHistory = {}, nowMs = now
                )
            }
        }
    }

    // ---------- Test lab ----------

    private fun trialRows(n: Int): List<TrialRow> = (1..n).map { i ->
        when (i) {
            3 -> TrialRow(i, 7_800, null, null, null, null, CheckOutcome.NO_INTERNET)
            else -> TrialRow(i, 2_900L + i * 410L, 10.2 + i, 1240 - i * 37, 210, 0, CheckOutcome.SUCCESS)
        }
    }

    @Composable
    private fun Trials(state: TrialState) =
        TrialsScreen(trialState = state, onStartTrials = { true }, onCancelTrials = {}, onBack = {})

    @Test fun trials_idle() = stress(heightDp = 900) { Trials(TrialState.Idle) }

    @Test fun trials_running() = stress(heightDp = 900) {
        Trials(TrialState.Running(current = 5, total = 10, completed = trialRows(4), trialRunId = 1L))
    }

    @Test fun trials_done() = stress(heightDp = 1700) {
        Trials(TrialState.Done(TrialSummary(1L, 10, trialRows(10))))
    }

    @Test fun trials_done_all_pass() = stress(heightDp = 700) {
        Trials(
            TrialState.Done(
                TrialSummary(1L, 10, (1..10).map { TrialRow(it, 3_100, 10.2, 48, 8, 0, CheckOutcome.SUCCESS) })
            )
        )
    }

    // ---------- Network ----------

    @Test fun network() = stress(heightDp = 1700) {
        DetailsScreen(
            snapshot = wifi, hasLocationPermission = true, hasPhonePermission = true,
            lastMetrics = poorMetrics.copy(jitterMs = 202),
            lastCheckLabel = "yesterday 11:58 PM", todaySwitchCount = 12,
            onPermissionsUpdated = {}, onRunCheck = {}, onOpenSwitchLog = {},
            onReplayOnboarding = {}, onClearAllSpots = {}, onClearAllSwitchLogs = {},
            onOpenTrials = {}, onClearHistory = {}, testLabStatus = "Running · trial 4 of 10"
        )
    }

    @Test fun network_mobile() = stress(heightDp = 1000) {
        DetailsScreen(
            snapshot = mobile, hasLocationPermission = false, hasPhonePermission = false,
            lastMetrics = ProbeMetrics(latencyMs = 61, jitterMs = 202, failedCount = 10, dataUsedKb = 7.1),
            lastCheckLabel = "today 11:25 PM", todaySwitchCount = 1,
            onPermissionsUpdated = {}, onRunCheck = {}, onOpenSwitchLog = {},
            onReplayOnboarding = {}, onClearAllSpots = {}, onClearAllSwitchLogs = {}
        )
    }

    // ---------- Switch log ----------

    @Test fun switch_log() = stress(heightDp = 900) {
        val t = System.currentTimeMillis()
        SwitchLogScreen(
            logs = listOf(
                SwitchLogEntity(1, "Wi-Fi", "Mobile data", "192.168.100.254", "100.112.205.231", 12.4, "11:56 PM", "TODAY", "Check interrupted", t),
                SwitchLogEntity(2, "Mobile data", "Wi-Fi", "100.112.205.231", "192.168.100.254", 0.0, "11:51 PM", "TODAY", "Seamless", t - 60_000),
                SwitchLogEntity(3, "Wi-Fi", "Mobile data", "192.168.1.28", "10.128.220.252", 0.1, "11:50 PM", "TODAY", null, t - 120_000)
            ),
            onBack = {}
        )
    }

    // ---------- Hot and Cold ----------

    @Test fun hot_and_cold() = stress {
        val tracker = HotColdTracker()
        tracker.update(-72)
        HotAndColdScreen(
            hotColdState = tracker.update(-48), hasActiveSignal = true,
            signalSourceLabel = "Mobile signal", showSavePrompt = true,
            onCheckAndSave = {}, onKeepLooking = {}, onStop = {}
        )
    }

    @Test fun hot_and_cold_cold() = stress {
        val tracker = HotColdTracker()
        tracker.update(-80)
        HotAndColdScreen(
            hotColdState = tracker.update(-104), hasActiveSignal = true,
            signalSourceLabel = "Wi-Fi signal", showSavePrompt = false,
            onCheckAndSave = {}, onKeepLooking = {}, onStop = {}
        )
    }

    // ---------- Onboarding ----------

    @Test fun onboarding_welcome() = stress { OnboardingScreen(onFinishOnboarding = {}) }

    @Test fun onboarding_how() = stress { OnboardingScreen(onFinishOnboarding = {}, initialPage = 1) }

    @Test fun onboarding_permissions() = stress { OnboardingScreen(onFinishOnboarding = {}, initialPage = 2) }

    private companion object {
        /** Nexus 5 width (360dp) at xhdpi so tall renders stay legible at device resolution. */
        val SMALL = DeviceConfig.NEXUS_5.copy(
            screenWidth = 720,
            screenHeight = 1280,
            xdpi = 320,
            ydpi = 320,
            density = Density.XHIGH,
            softButtons = false
        )
    }
}
