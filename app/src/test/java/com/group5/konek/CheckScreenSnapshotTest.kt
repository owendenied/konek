package com.group5.konek

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.OfflineReason
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.ScoringEngine
import com.group5.konek.ui.CheckState
import com.group5.konek.ui.screens.CheckScreen
import com.group5.konek.ui.screens.check.ExplainerTopic
import com.group5.konek.ui.screens.check.MetricsExplainerContent
import com.group5.konek.ui.screens.check.SaveSpotSheetContent
import com.group5.konek.ui.theme.KonekTheme
import org.junit.Rule
import org.junit.Test

/**
 * Paparazzi renders of every Check screen state in light and dark. Each test writes
 * `<test>_light.png` and `<test>_dark.png`. Run: `gradlew recordPaparazziDebug`.
 */
class CheckScreenSnapshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = PIXEL_6,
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
    private val airplane = wifi.copy(
        transport = "No connection",
        isWifiInUse = false,
        hasInternet = false,
        offlineReason = OfflineReason.AIRPLANE_MODE,
        isAirplaneModeOn = true
    )

    private val goodMetrics = ProbeMetrics(latencyMs = 48, jitterMs = 9, failedCount = 0, dataUsedKb = 6.4)
    private val fairMetrics = ProbeMetrics(latencyMs = 250, jitterMs = 70, failedCount = 1, dataUsedKb = 6.8)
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

    /** Snapshots [content] once in light and once in dark. */
    private fun both(content: @Composable () -> Unit) {
        listOf(false, true).forEach { dark ->
            paparazzi.snapshot(name = if (dark) "dark" else "light") {
                CompositionLocalProvider(
                    LocalActivityResultRegistryOwner provides registryOwner,
                    LocalInspectionMode provides true
                ) {
                    KonekTheme(darkTheme = dark) { content() }
                }
            }
        }
    }

    @Composable
    private fun Check(
        state: CheckState,
        snapshot: NetworkSnapshot = wifi,
        activity: ActivityType = ActivityType.ONLINE_QUIZ
    ) = CheckScreen(
        checkState = state,
        snapshot = snapshot,
        selectedActivity = activity,
        isSaveSheetVisible = false,
        existingBuildings = listOf("Main Building"),
        defaultBuilding = "Main Building",
        onSelectActivity = {}, onStartCheck = {}, onCancelCheck = {}, onBackToIdle = {},
        onOpenSaveSheet = {}, onDismissSaveSheet = {}, onSaveSpot = { _, _ -> },
        onOpenHotAndCold = {}, onOpenDetails = {}, onViewSwitchLog = {}
    )

    private fun eval(metrics: ProbeMetrics, activity: ActivityType = ActivityType.ONLINE_QUIZ) =
        ScoringEngine.evaluate(
            pickedActivity = activity,
            metrics = metrics,
            networkSnapshot = wifi,
            timestampLabel = "today 2:15 PM"
        )

    private fun tall() = paparazzi.unsafeUpdateConfig(deviceConfig = PIXEL_6.copy(screenHeight = 4000))

    @Test fun idle() = both { Check(CheckState.Idle) }

    @Test fun idle_offline() = both { Check(CheckState.Idle, airplane) }

    @Test fun idle_nexus5() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.NEXUS_5.copy(softButtons = false))
        both { Check(CheckState.Idle, activity = ActivityType.SUBMIT_FILE) }
    }

    @Test fun checking() = both {
        Check(CheckState.Checking(completedRequests = 6, lastRttMs = 52, rttHistory = listOf(61, 48, 155, 47, 52)))
    }

    @Test fun result_good() = both { Check(CheckState.Result(eval(goodMetrics))) }

    @Test fun result_fair() = both { Check(CheckState.Result(eval(fairMetrics))) }

    @Test fun result_poor() = both { Check(CheckState.Result(eval(poorMetrics))) }

    @Test fun result_good_full() {
        tall()
        both { Check(CheckState.Result(eval(goodMetrics))) }
    }

    @Test fun result_fair_nexus5() {
        paparazzi.unsafeUpdateConfig(deviceConfig = DeviceConfig.NEXUS_5.copy(softButtons = false))
        both { Check(CheckState.Result(eval(fairMetrics, ActivityType.VIDEO_CALL))) }
    }

    @Test fun explainer() {
        tall()
        both {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(KonekTheme.colors.surface)
                    .padding(top = 24.dp)
            ) {
                MetricsExplainerContent(evaluation = eval(fairMetrics), highlight = ExplainerTopic.JITTER)
            }
        }
    }

    @Test fun save_sheet() = both {
        Box(
            Modifier
                .fillMaxSize()
                .background(KonekTheme.colors.surface)
                .padding(top = 24.dp)
        ) {
            SaveSpotSheetContent(
                evaluation = eval(goodMetrics),
                existingBuildings = listOf("Main Building", "Library", "Dorm"),
                defaultBuilding = "Main Building",
                onDismiss = {},
                onSave = { _, _ -> }
            )
        }
    }

    @Test fun no_internet() = both { Check(CheckState.NoInternet("Wi-Fi")) }

    @Test fun no_connection() = both {
        Check(CheckState.NoConnection(OfflineReason.AIRPLANE_MODE), airplane)
    }

    @Test fun switched() = both {
        Check(CheckState.Switched("Wi-Fi", "Mobile data", "192.168.1.23", "10.84.2.17", 1.4))
    }

    @Test fun error() = both {
        Check(CheckState.Error("The test requests timed out before Konek got enough answers."))
    }

    private companion object {
        val PIXEL_6 = DeviceConfig.PIXEL_6.copy(softButtons = false)
    }
}
