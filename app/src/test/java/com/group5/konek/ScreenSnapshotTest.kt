package com.group5.konek

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.core.app.ActivityOptionsCompat
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.HotColdTracker
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.OfflineReason
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.RoomNetworkAdvice
import com.group5.konek.domain.SavedSpotEntity
import com.group5.konek.domain.ScoringEngine
import com.group5.konek.domain.SwitchLogEntity
import com.group5.konek.ui.CheckState
import com.group5.konek.ui.screens.CheckScreen
import com.group5.konek.ui.screens.DetailsScreen
import com.group5.konek.ui.screens.HotAndColdScreen
import com.group5.konek.ui.screens.LaunchSplashScreen
import com.group5.konek.ui.screens.MySpotsScreen
import com.group5.konek.ui.screens.OnboardingScreen
import com.group5.konek.ui.screens.SwitchLogScreen
import com.group5.konek.ui.theme.KonekTheme
import org.junit.Rule
import org.junit.Test

/**
 * Renders Konek's screens to PNG on the JVM (Paparazzi / layoutlib) so UI changes can be
 * reviewed without an emulator. Run: `gradlew recordPaparazziDebug`; images land in
 * `app/src/test/snapshots/images/`.
 */
class ScreenSnapshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(softButtons = false),
        maxPercentDifference = 0.1
    )

    private val wifi = NetworkSnapshot(
        transport = "Wi-Fi",
        isWifiInUse = true,
        wifiRssiDbm = -58,
        wifiBand = "5 GHz",
        linkSpeedMbps = 433,
        wifiStandard = "Wi-Fi 5",
        hasInternet = true,
        wifiSsid = "HomeNet-5G",
        isMobileInUse = false,
        mobileNetworkType = "LTE",
        mobileRsrpDbm = -94,
        ipAddress = "192.168.1.23",
        isWifiEnabled = true,
        isMobileDataEnabled = true
    )

    private val goodMetrics = ProbeMetrics(latencyMs = 48, jitterMs = 9, failedCount = 0, dataUsedKb = 6.4)
    private val poorMetrics = ProbeMetrics(latencyMs = 420, jitterMs = 160, failedCount = 2, dataUsedKb = 7.1)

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

    private fun shot(content: @Composable () -> Unit) = paparazzi.snapshot {
        CompositionLocalProvider(
            LocalActivityResultRegistryOwner provides registryOwner,
            LocalInspectionMode provides true
        ) {
            KonekTheme(darkTheme = false) { content() }
        }
    }

    /** Same as [shot] but in the dark scheme. */
    private fun shotDark(content: @Composable () -> Unit) = paparazzi.snapshot {
        CompositionLocalProvider(
            LocalActivityResultRegistryOwner provides registryOwner,
            LocalInspectionMode provides true
        ) {
            KonekTheme(darkTheme = true) { content() }
        }
    }

    @Composable
    private fun Check(state: CheckState, snapshot: NetworkSnapshot = wifi) = CheckScreen(
        checkState = state,
        snapshot = snapshot,
        selectedActivity = ActivityType.ONLINE_QUIZ,
        isSaveSheetVisible = false,
        existingBuildings = listOf("Main Building"),
        defaultBuilding = "Main Building",
        onSelectActivity = {}, onStartCheck = {}, onCancelCheck = {}, onBackToIdle = {},
        onOpenSaveSheet = {}, onDismissSaveSheet = {}, onSaveSpot = { _, _ -> },
        onOpenHotAndCold = {}, onOpenDetails = {}, onViewSwitchLog = {}
    )

    private fun eval(metrics: ProbeMetrics) = ScoringEngine.evaluate(
        pickedActivity = ActivityType.ONLINE_QUIZ,
        metrics = metrics,
        networkSnapshot = wifi,
        timestampLabel = "today 2:15 PM"
    )

    @Test fun my_spots() = shot { MySpotsSample() }

    @Test fun my_spots_dark() = shotDark { MySpotsSample() }

    @Test fun my_spots_advice() = shot { MySpotsSample(withAdvice = true) }

    @Test fun my_spots_empty_dark() = shotDark {
        MySpotsScreen(
            buildingsWithCounts = emptyList(), selectedBuilding = "",
            selectedActivity = ActivityType.ONLINE_QUIZ, rankedSpots = emptyList(),
            roomAdviceList = emptyList(), onSelectBuilding = {}, onSelectActivity = {},
            onOpenHotAndCold = {}, onRunCheck = {}, onDeleteSpot = {}
        )
    }

    @Composable
    private fun MySpotsSample(withAdvice: Boolean = false) {
        val now = System.currentTimeMillis()
        val spots = listOf(
            spot(1, "Library 2F window", 86, "Wi-Fi", 44, now),
            spot(2, "Room 304", 71, "Mobile data", 88, now),
            spot(3, "Canteen", 38, "Wi-Fi", 310, now)
        )
        MySpotsScreen(
            buildingsWithCounts = listOf("Main Building" to 3, "Dorm" to 1),
            selectedBuilding = "Main Building",
            selectedActivity = ActivityType.ONLINE_QUIZ,
            rankedSpots = spots,
            roomAdviceList = if (withAdvice) {
                listOf(
                    RoomNetworkAdvice(
                        roomName = "Room 304",
                        wifiGrade = ConnectionGrade.FAIR,
                        mobileGrade = ConnectionGrade.GOOD,
                        recommendationText = "Use mobile data in Room 304 for your online quiz."
                    )
                )
            } else {
                emptyList()
            },
            onSelectBuilding = {}, onSelectActivity = {}, onOpenHotAndCold = {},
            onRunCheck = {}, onDeleteSpot = {}
        )
    }

    @Test fun my_spots_empty() = shot {
        MySpotsScreen(
            buildingsWithCounts = emptyList(), selectedBuilding = "",
            selectedActivity = ActivityType.ONLINE_QUIZ, rankedSpots = emptyList(),
            roomAdviceList = emptyList(), onSelectBuilding = {}, onSelectActivity = {},
            onOpenHotAndCold = {}, onRunCheck = {}, onDeleteSpot = {}
        )
    }

    @Test fun hot_and_cold() = shot { HotColdSample() }

    @Test fun hot_and_cold_dark() = shotDark { HotColdSample() }

    @Test fun hot_and_cold_cold() = shot { HotColdSample(readings = listOf(-80, -84), prompt = false) }

    @Test fun hot_and_cold_no_signal_dark() = shotDark {
        HotAndColdScreen(
            hotColdState = HotColdTracker().update(-90), hasActiveSignal = false,
            signalSourceLabel = "Wi-Fi signal", showSavePrompt = false,
            onCheckAndSave = {}, onKeepLooking = {}, onStop = {}
        )
    }

    @Composable
    private fun HotColdSample(readings: List<Int> = listOf(-72, -63), prompt: Boolean = true) {
        val tracker = HotColdTracker()
        var state = tracker.update(readings.first())
        readings.drop(1).forEach { state = tracker.update(it) }
        HotAndColdScreen(
            hotColdState = state, hasActiveSignal = true, signalSourceLabel = "Wi-Fi signal",
            showSavePrompt = prompt, onCheckAndSave = {}, onKeepLooking = {}, onStop = {}
        )
    }

    @Test fun switch_log() = shot { SwitchLogSample() }

    @Test fun switch_log_dark() = shotDark { SwitchLogSample() }

    @Test fun switch_log_empty() = shot { SwitchLogScreen(logs = emptyList(), onBack = {}) }

    @Composable
    private fun SwitchLogSample() {
        val now = System.currentTimeMillis()
        SwitchLogScreen(
            logs = listOf(
                SwitchLogEntity(1, "Wi-Fi", "Mobile data", "192.168.1.23", "10.84.2.17", 1.4, "2:15 PM", "TODAY", "Check interrupted", now),
                SwitchLogEntity(2, "Mobile data", "Wi-Fi", "10.84.2.17", "192.168.1.23", 0.6, "1:02 PM", "TODAY", "Seamless", now - 3_600_000),
                SwitchLogEntity(3, "Wi-Fi", "Mobile data", "192.168.1.40", "10.84.9.3", 2.1, "6:40 PM", "YESTERDAY", "Seamless", now - 86_400_000)
            ),
            onBack = {}
        )
    }

    @Test fun onboarding() = shot { OnboardingScreen(onFinishOnboarding = {}) }

    @Test fun onboarding_dark() = shotDark { OnboardingScreen(onFinishOnboarding = {}) }

    @Test fun onboarding_how() = shot { OnboardingScreen(onFinishOnboarding = {}, initialPage = 1) }

    @Test fun onboarding_permissions() = shot { OnboardingScreen(onFinishOnboarding = {}, initialPage = 2) }

    @Test fun onboarding_permissions_dark() = shotDark { OnboardingScreen(onFinishOnboarding = {}, initialPage = 2) }

    @Test fun splash() = shot { LaunchSplashScreen(isConnectionReady = true, onSplashComplete = {}) }

    @Test fun splash_dark() = shotDark { LaunchSplashScreen(isConnectionReady = true, onSplashComplete = {}) }

    private fun spot(id: Long, name: String, score: Int, net: String, latency: Int, now: Long): SavedSpotEntity {
        val e = eval(goodMetrics.copy(latencyMs = latency))
        return SavedSpotEntity(
            id = id, buildingName = "Main Building", spotName = name, score = score,
            networkType = net, timestampLabel = "today 2:15 PM", epochMs = now,
            latencyMs = latency, jitterMs = 12, failedCount = 0,
            gradeMessaging = e.activityGrades.getValue(ActivityType.MESSAGING),
            gradeQuiz = e.activityGrades.getValue(ActivityType.ONLINE_QUIZ),
            gradeVideo = e.activityGrades.getValue(ActivityType.VIDEO_CALL),
            gradeGames = e.activityGrades.getValue(ActivityType.MOBILE_GAMES),
            gradeSubmit = e.activityGrades.getValue(ActivityType.SUBMIT_FILE)
        )
    }
}
