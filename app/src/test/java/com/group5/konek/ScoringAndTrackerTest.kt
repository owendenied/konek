package com.group5.konek

import com.group5.konek.data.KonekRepository
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.HotColdTracker
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.OfflineReason
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.SavedSpotEntity
import com.group5.konek.domain.ScoringEngine
import com.group5.konek.domain.SignalTrend
import com.group5.konek.domain.ThermalLevel
import com.group5.konek.domain.formatDayGroup
import com.group5.konek.domain.formatRelativeTimestamp
import com.group5.konek.domain.startOfTodayEpochMs
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoringAndTrackerTest {

    private fun wifiSnapshot(rssiDbm: Int? = -58): NetworkSnapshot = NetworkSnapshot(
        transport = "Wi-Fi",
        isWifiInUse = true,
        wifiRssiDbm = rssiDbm,
        wifiBand = "5 GHz",
        linkSpeedMbps = 433,
        wifiStandard = "Wi-Fi 5",
        hasInternet = true,
        wifiSsid = "HomeNet-5G",
        isMobileInUse = false,
        mobileNetworkType = "LTE",
        mobileRsrpDbm = -94,
        ipAddress = "192.168.1.23"
    )

    private fun fixtureSpot(
        id: Long,
        buildingName: String,
        spotName: String,
        score: Int,
        networkType: String,
        timestampLabel: String,
        epochMs: Long,
        latencyMs: Int,
        jitterMs: Int,
        failedCount: Int,
        signalDbm: Int
    ): SavedSpotEntity {
        val metrics = ProbeMetrics(
            latencyMs = latencyMs,
            jitterMs = jitterMs,
            failedCount = failedCount,
            totalRequests = 10,
            dataUsedKb = 9.6
        )
        val grades = ScoringEngine.gradeAllActivities(metrics, signalDbm)
        return SavedSpotEntity(
            id = id,
            buildingName = buildingName,
            spotName = spotName,
            score = score,
            networkType = networkType,
            timestampLabel = timestampLabel,
            epochMs = epochMs,
            latencyMs = latencyMs,
            jitterMs = jitterMs,
            failedCount = failedCount,
            gradeMessaging = grades[ActivityType.MESSAGING] ?: ConnectionGrade.POOR,
            gradeQuiz = grades[ActivityType.ONLINE_QUIZ] ?: ConnectionGrade.POOR,
            gradeVideo = grades[ActivityType.VIDEO_CALL] ?: ConnectionGrade.POOR,
            gradeGames = grades[ActivityType.MOBILE_GAMES] ?: ConnectionGrade.POOR,
            gradeSubmit = grades[ActivityType.SUBMIT_FILE] ?: ConnectionGrade.POOR
        )
    }

    @Test
    fun mockupPage5GoodSample_yieldsScore82AndExpectedGradesAndBanner() {
        val metrics = ProbeMetrics(
            latencyMs = 48,
            jitterMs = 9,
            failedCount = 0,
            totalRequests = 10,
            dataUsedKb = 9.6
        )
        val evaluation = ScoringEngine.evaluate(
            pickedActivity = ActivityType.ONLINE_QUIZ,
            metrics = metrics,
            networkSnapshot = wifiSnapshot(rssiDbm = -58),
            timestampLabel = "today 9:42 AM"
        )

        assertEquals(82, evaluation.overallScore)
        assertEquals(ConnectionGrade.GOOD, evaluation.overallGrade)
        assertEquals(ConnectionGrade.GOOD, evaluation.pickedGrade)
        assertEquals("Ayos dito! Good for your online quiz.", evaluation.bannerMessage)
        assertEquals(ConnectionGrade.GOOD, evaluation.activityGrades[ActivityType.MESSAGING])
        assertEquals(ConnectionGrade.GOOD, evaluation.activityGrades[ActivityType.ONLINE_QUIZ])
        assertEquals(ConnectionGrade.GOOD, evaluation.activityGrades[ActivityType.VIDEO_CALL])
        assertEquals(ConnectionGrade.GOOD, evaluation.activityGrades[ActivityType.MOBILE_GAMES])
        assertEquals(ConnectionGrade.GOOD, evaluation.activityGrades[ActivityType.SUBMIT_FILE])
    }

    @Test
    fun mockupPage6PoorSample_yieldsScore34AndExpectedGradesAndBanner() {
        val metrics = ProbeMetrics(
            latencyMs = 420,
            jitterMs = 160,
            failedCount = 2,
            totalRequests = 10,
            dataUsedKb = 11.2
        )
        val evaluation = ScoringEngine.evaluate(
            pickedActivity = ActivityType.ONLINE_QUIZ,
            metrics = metrics,
            networkSnapshot = wifiSnapshot(rssiDbm = -82),
            timestampLabel = "today 9:50 AM"
        )

        assertEquals(34, evaluation.overallScore)
        assertEquals(ConnectionGrade.POOR, evaluation.overallGrade)
        assertEquals(ConnectionGrade.POOR, evaluation.pickedGrade)
        assertEquals("Medyo mahina dito. Lipat tayo?", evaluation.bannerMessage)
        assertEquals(ConnectionGrade.FAIR, evaluation.activityGrades[ActivityType.MESSAGING])
        assertEquals(ConnectionGrade.POOR, evaluation.activityGrades[ActivityType.ONLINE_QUIZ])
        assertEquals(ConnectionGrade.POOR, evaluation.activityGrades[ActivityType.VIDEO_CALL])
        assertEquals(ConnectionGrade.POOR, evaluation.activityGrades[ActivityType.MOBILE_GAMES])
        assertEquals(ConnectionGrade.POOR, evaluation.activityGrades[ActivityType.SUBMIT_FILE])
    }

    @Test
    fun fairBannerUsesPickedActivityName() {
        val metrics = ProbeMetrics(
            latencyMs = 200,
            jitterMs = 55,
            failedCount = 0,
            totalRequests = 10,
            dataUsedKb = 9.0
        )
        val evaluation = ScoringEngine.evaluate(
            pickedActivity = ActivityType.VIDEO_CALL,
            metrics = metrics,
            networkSnapshot = wifiSnapshot(rssiDbm = -70)
        )

        assertEquals(ConnectionGrade.FAIR, evaluation.pickedGrade)
        assertEquals(
            "Pwede na, pero bantayan ang signal para sa video call.",
            evaluation.bannerMessage
        )
    }

    @Test
    fun activityThresholds_coverMessagingQuizVideoGamesAndSubmitFileBoundaries() {
        // MESSAGING: Good (<=250, <=80, <=1), Fair (<=500, <=3), else Poor
        assertEquals(
            ConnectionGrade.GOOD,
            ScoringEngine.gradeActivity(ActivityType.MESSAGING, ProbeMetrics(250, 80, 1, 10, 8.0), -80)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.MESSAGING, ProbeMetrics(251, 80, 1, 10, 8.0), -80)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.MESSAGING, ProbeMetrics(500, 150, 3, 10, 8.0), -90)
        )
        assertEquals(
            ConnectionGrade.POOR,
            ScoringEngine.gradeActivity(ActivityType.MESSAGING, ProbeMetrics(501, 20, 0, 10, 8.0), -60)
        )
        assertEquals(
            ConnectionGrade.POOR,
            ScoringEngine.gradeActivity(ActivityType.MESSAGING, ProbeMetrics(100, 10, 4, 10, 8.0), -60)
        )

        // ONLINE_QUIZ: Good (<=180, <=50, 0), Fair (<=350, <=100, <=1), else Poor
        assertEquals(
            ConnectionGrade.GOOD,
            ScoringEngine.gradeActivity(ActivityType.ONLINE_QUIZ, ProbeMetrics(180, 50, 0, 10, 8.0), -70)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.ONLINE_QUIZ, ProbeMetrics(181, 50, 0, 10, 8.0), -70)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.ONLINE_QUIZ, ProbeMetrics(350, 100, 1, 10, 8.0), -70)
        )
        assertEquals(
            ConnectionGrade.POOR,
            ScoringEngine.gradeActivity(ActivityType.ONLINE_QUIZ, ProbeMetrics(351, 50, 0, 10, 8.0), -60)
        )
        assertEquals(
            ConnectionGrade.POOR,
            ScoringEngine.gradeActivity(ActivityType.ONLINE_QUIZ, ProbeMetrics(120, 20, 2, 10, 8.0), -60)
        )

        // VIDEO_CALL: Good (<=150, <=40, 0), Fair (<=250, <=70, <=1), else Poor
        assertEquals(
            ConnectionGrade.GOOD,
            ScoringEngine.gradeActivity(ActivityType.VIDEO_CALL, ProbeMetrics(150, 40, 0, 10, 8.0), -65)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.VIDEO_CALL, ProbeMetrics(151, 40, 0, 10, 8.0), -65)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.VIDEO_CALL, ProbeMetrics(250, 70, 1, 10, 8.0), -65)
        )
        assertEquals(
            ConnectionGrade.POOR,
            ScoringEngine.gradeActivity(ActivityType.VIDEO_CALL, ProbeMetrics(251, 40, 0, 10, 8.0), -65)
        )

        // MOBILE_GAMES: Good (<=60, <=15, 0), Fair (<=120, <=30, 0), else Poor
        assertEquals(
            ConnectionGrade.GOOD,
            ScoringEngine.gradeActivity(ActivityType.MOBILE_GAMES, ProbeMetrics(60, 15, 0, 10, 8.0), -60)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.MOBILE_GAMES, ProbeMetrics(61, 15, 0, 10, 8.0), -60)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.MOBILE_GAMES, ProbeMetrics(120, 30, 0, 10, 8.0), -60)
        )
        assertEquals(
            ConnectionGrade.POOR,
            ScoringEngine.gradeActivity(ActivityType.MOBILE_GAMES, ProbeMetrics(121, 10, 0, 10, 8.0), -60)
        )
        assertEquals(
            ConnectionGrade.POOR,
            ScoringEngine.gradeActivity(ActivityType.MOBILE_GAMES, ProbeMetrics(40, 5, 1, 10, 8.0), -50)
        )

        // SUBMIT_FILE: Good (<=200, 0, signal==null || >=-70), Fair (<=380, <=1), else Poor
        assertEquals(
            ConnectionGrade.GOOD,
            ScoringEngine.gradeActivity(ActivityType.SUBMIT_FILE, ProbeMetrics(200, 30, 0, 10, 8.0), -70)
        )
        assertEquals(
            ConnectionGrade.GOOD,
            ScoringEngine.gradeActivity(ActivityType.SUBMIT_FILE, ProbeMetrics(200, 30, 0, 10, 8.0), null)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.SUBMIT_FILE, ProbeMetrics(200, 30, 0, 10, 8.0), -71)
        )
        assertEquals(
            ConnectionGrade.FAIR,
            ScoringEngine.gradeActivity(ActivityType.SUBMIT_FILE, ProbeMetrics(380, 90, 1, 10, 8.0), -85)
        )
        assertEquals(
            ConnectionGrade.POOR,
            ScoringEngine.gradeActivity(ActivityType.SUBMIT_FILE, ProbeMetrics(381, 20, 0, 10, 8.0), -50)
        )
        assertEquals(
            ConnectionGrade.POOR,
            ScoringEngine.gradeActivity(ActivityType.SUBMIT_FILE, ProbeMetrics(100, 10, 2, 10, 8.0), -50)
        )
    }

    @Test
    fun allRequestsFailed_scoresZeroAndGradesAllPoor() {
        val failedMetrics = ProbeMetrics(0, 0, failedCount = 10, totalRequests = 10, dataUsedKb = 4.0)
        assertEquals(0, ScoringEngine.calculateScore(failedMetrics, -55))
        ActivityType.entries.forEach { activity ->
            assertEquals(
                ConnectionGrade.POOR,
                ScoringEngine.gradeActivity(activity, failedMetrics, -55)
            )
        }
    }

    @Test
    fun hotColdTracker_progressesColdWarmHotTracksTrendPeakAndNormalizedLevel() {
        val tracker = HotColdTracker()
        assertNull(tracker.strongestDbm)

        val cold = tracker.update(-86)
        assertEquals(ThermalLevel.COLD, cold.thermalLevel)
        assertEquals("Cold. Keep walking slowly.", cold.headline)
        assertFalse(cold.isGoodToSave)
        assertEquals(-86, cold.strongestDbm)
        assertEquals(SignalTrend.STEADY, cold.trend)
        assertFalse(cold.isNewPeak)
        assertTrue(cold.segmentsFilled in 1..4)
        assertEquals(((14f / 60f) * 100f), cold.normalizedSignalLevel, 0.01f)

        val warmBoundary = tracker.update(-78)
        assertEquals(ThermalLevel.WARM, warmBoundary.thermalLevel)
        assertEquals("Getting warmer...", warmBoundary.headline)
        assertFalse(warmBoundary.isGoodToSave)
        assertEquals(-78, warmBoundary.strongestDbm)
        assertEquals(SignalTrend.STRONGER, warmBoundary.trend)
        assertTrue(warmBoundary.isNewPeak)

        // Small +1 dBm change stays STEADY in trend while still updating peak.
        val steadyStep = tracker.update(-77)
        assertEquals(SignalTrend.STEADY, steadyStep.trend)
        assertTrue(steadyStep.isNewPeak)
        assertEquals(-77, steadyStep.strongestDbm)

        val hot = tracker.update(-61)
        assertEquals(ThermalLevel.HOT, hot.thermalLevel)
        assertEquals("Hot! Strong signal here.", hot.headline)
        assertTrue(hot.isGoodToSave)
        assertEquals(-61, hot.strongestDbm)
        assertEquals(SignalTrend.STRONGER, hot.trend)
        assertTrue(hot.isNewPeak)
        assertTrue(hot.segmentsFilled >= 7)
        assertEquals(65f, hot.normalizedSignalLevel, 0.01f)

        // Stepping back into a weaker spot should report WEAKER trend and keep strongestDbm = -61.
        val cooler = tracker.update(-70)
        assertEquals(ThermalLevel.WARM, cooler.thermalLevel)
        assertEquals(-70, cooler.currentDbm)
        assertEquals(-61, cooler.strongestDbm)
        assertEquals(SignalTrend.WEAKER, cooler.trend)
        assertFalse(cooler.isNewPeak)
        assertFalse(cooler.isGoodToSave)
        assertEquals(50f, cooler.normalizedSignalLevel, 0.01f)

        assertEquals(1, HotColdTracker.mapDbmToSegments(-100))
        assertEquals(10, HotColdTracker.mapDbmToSegments(-40))
        assertEquals(0f, HotColdTracker.mapDbmToNormalizedLevel(-110), 0.001f)
        assertEquals(100f, HotColdTracker.mapDbmToNormalizedLevel(-30), 0.001f)

        tracker.reset()
        assertNull(tracker.strongestDbm)
    }

    @Test
    fun dateTimeHelpers_formatTodayYesterdayAndOlderDatesAccurately() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 20, 15, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMs = nowCal.timeInMillis

        val todayMorning = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 20, 9, 42, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals("today 9:42 AM", formatRelativeTimestamp(todayMorning, nowMs))
        assertEquals("TODAY", formatDayGroup(todayMorning, nowMs))

        val yesterdayAfternoon = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 19, 15, 10, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals("yesterday 3:10 PM", formatRelativeTimestamp(yesterdayAfternoon, nowMs))
        assertEquals("YESTERDAY", formatDayGroup(yesterdayAfternoon, nowMs))

        val olderDate = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 18, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals("Nov 18, 9:30 AM", formatRelativeTimestamp(olderDate, nowMs))
        assertEquals("NOV 18", formatDayGroup(olderDate, nowMs))

        val todayStart = startOfTodayEpochMs(nowMs)
        assertTrue(todayMorning >= todayStart)
        assertTrue(yesterdayAfternoon < todayStart)
    }

    @Test
    fun repositoryRankingAndRoomAdvice_preferMobileInRoom304AndCountDistinctSpots() {
        val nowMs = 1_700_000_000_000L
        val fixtureSpots = listOf(
            fixtureSpot(
                id = 1L,
                buildingName = "Main Building",
                spotName = "Library corner",
                score = 86,
                networkType = "Wi-Fi",
                timestampLabel = "today 9:15 AM",
                epochMs = nowMs - 29 * 60_000L,
                latencyMs = 42,
                jitterMs = 8,
                failedCount = 0,
                signalDbm = -52
            ),
            fixtureSpot(
                id = 2L,
                buildingName = "Main Building",
                spotName = "3rd floor lobby",
                score = 82,
                networkType = "Wi-Fi",
                timestampLabel = "today 9:42 AM",
                epochMs = nowMs - 2 * 60_000L,
                latencyMs = 48,
                jitterMs = 9,
                failedCount = 0,
                signalDbm = -58
            ),
            fixtureSpot(
                id = 3L,
                buildingName = "Main Building",
                spotName = "Room 304",
                score = 61,
                networkType = "Mobile data",
                timestampLabel = "yesterday 3:10 PM",
                epochMs = nowMs - 18 * 3_600_000L,
                latencyMs = 185,
                jitterMs = 45,
                failedCount = 0,
                signalDbm = -86
            ),
            fixtureSpot(
                id = 4L,
                buildingName = "Main Building",
                spotName = "Room 304",
                score = 34,
                networkType = "Wi-Fi",
                timestampLabel = "yesterday 3:05 PM",
                epochMs = nowMs - 18 * 3_600_000L - 5 * 60_000L,
                latencyMs = 420,
                jitterMs = 160,
                failedCount = 2,
                signalDbm = -82
            ),
            fixtureSpot(
                id = 5L,
                buildingName = "Boarding house",
                spotName = "Study desk",
                score = 79,
                networkType = "Wi-Fi",
                timestampLabel = "yesterday 8:20 PM",
                epochMs = nowMs - 13 * 3_600_000L,
                latencyMs = 64,
                jitterMs = 12,
                failedCount = 0,
                signalDbm = -61
            ),
            fixtureSpot(
                id = 6L,
                buildingName = "Boarding house",
                spotName = "Window side",
                score = 74,
                networkType = "Mobile data",
                timestampLabel = "yesterday 6:15 PM",
                epochMs = nowMs - 15 * 3_600_000L,
                latencyMs = 85,
                jitterMs = 18,
                failedCount = 0,
                signalDbm = -69
            )
        )

        val buildingCounts = KonekRepository.buildingNamesAndCounts(fixtureSpots)
        assertEquals(listOf("Main Building" to 3, "Boarding house" to 2), buildingCounts)

        val rankedMain = KonekRepository.rankSpotsForBuilding(
            spots = fixtureSpots,
            buildingName = "Main Building",
            activity = ActivityType.ONLINE_QUIZ
        )
        assertEquals(3, rankedMain.size)
        assertEquals("Library corner", rankedMain[0].spotName)
        assertEquals(86, rankedMain[0].score)
        assertEquals("3rd floor lobby", rankedMain[1].spotName)
        assertEquals(82, rankedMain[1].score)
        assertEquals("Room 304", rankedMain[2].spotName)
        assertEquals("Mobile data", rankedMain[2].networkType)
        assertEquals(61, rankedMain[2].score)

        val adviceList = KonekRepository.computeRoomAdvice(
            spots = fixtureSpots,
            buildingName = "Main Building",
            activity = ActivityType.ONLINE_QUIZ
        )
        assertEquals(1, adviceList.size)
        val room304Advice = adviceList.first()
        assertEquals("Room 304", room304Advice.roomName)
        assertEquals(ConnectionGrade.POOR, room304Advice.wifiGrade)
        assertEquals(ConnectionGrade.FAIR, room304Advice.mobileGrade)
        assertEquals("Use mobile data in this room.", room304Advice.recommendationText)
    }

    @Test
    fun repositoryRanking_prioritizesActivityGradeBeforeRawScore_andRecommendsWifiWhenStronger() {
        val customSpots = listOf(
            SavedSpotEntity(
                id = 1L,
                buildingName = "CEAFA Building",
                spotName = "Room 201",
                score = 78,
                networkType = "Wi-Fi",
                timestampLabel = "today 10:00 AM",
                epochMs = 2000L,
                latencyMs = 165,
                jitterMs = 30,
                failedCount = 0,
                gradeMessaging = ConnectionGrade.GOOD,
                gradeQuiz = ConnectionGrade.GOOD,
                gradeVideo = ConnectionGrade.FAIR,
                gradeGames = ConnectionGrade.POOR,
                gradeSubmit = ConnectionGrade.GOOD
            ),
            SavedSpotEntity(
                id = 2L,
                buildingName = "CEAFA Building",
                spotName = "Room 201",
                score = 58,
                networkType = "Mobile data",
                timestampLabel = "today 9:55 AM",
                epochMs = 1000L,
                latencyMs = 240,
                jitterMs = 60,
                failedCount = 1,
                gradeMessaging = ConnectionGrade.GOOD,
                gradeQuiz = ConnectionGrade.FAIR,
                gradeVideo = ConnectionGrade.FAIR,
                gradeGames = ConnectionGrade.POOR,
                gradeSubmit = ConnectionGrade.FAIR
            ),
            SavedSpotEntity(
                id = 3L,
                buildingName = "CEAFA Building",
                spotName = "Hallway bench",
                score = 75,
                networkType = "Wi-Fi",
                timestampLabel = "today 10:05 AM",
                epochMs = 3000L,
                latencyMs = 95,
                jitterMs = 18,
                failedCount = 0,
                gradeMessaging = ConnectionGrade.GOOD,
                gradeQuiz = ConnectionGrade.GOOD,
                gradeVideo = ConnectionGrade.GOOD,
                gradeGames = ConnectionGrade.FAIR,
                gradeSubmit = ConnectionGrade.GOOD
            )
        )

        val rankedForVideo = KonekRepository.rankSpotsForBuilding(
            spots = customSpots,
            buildingName = "CEAFA Building",
            activity = ActivityType.VIDEO_CALL
        )
        // Hallway bench (75, GOOD for Video call) must outrank Room 201 (78, FAIR for Video call).
        assertEquals("Hallway bench", rankedForVideo[0].spotName)
        assertEquals("Room 201", rankedForVideo[1].spotName)

        val advice = KonekRepository.computeRoomAdvice(
            spots = customSpots,
            buildingName = "CEAFA Building",
            activity = ActivityType.ONLINE_QUIZ
        )
        assertEquals(1, advice.size)
        assertEquals(ConnectionGrade.GOOD, advice[0].wifiGrade)
        assertEquals(ConnectionGrade.FAIR, advice[0].mobileGrade)
        assertEquals("Use Wi-Fi in this room.", advice[0].recommendationText)
    }

    @Test
    fun networkSnapshotStatusPillText_coversAllOfflineReasonsAndOnlineStates() {
        val baseOffline = NetworkSnapshot(
            transport = "No connection",
            isWifiInUse = false,
            wifiRssiDbm = null,
            wifiBand = null,
            linkSpeedMbps = null,
            wifiStandard = null,
            hasInternet = false,
            wifiSsid = "Unavailable",
            isMobileInUse = false,
            mobileNetworkType = null,
            mobileRsrpDbm = null,
            ipAddress = "Unavailable"
        )

        // All 4 offline reasons
        assertEquals(
            "Airplane mode",
            baseOffline.copy(
                isAirplaneModeOn = true,
                offlineReason = OfflineReason.AIRPLANE_MODE
            ).statusPillText()
        )
        assertEquals(
            "Wi-Fi & data off",
            baseOffline.copy(
                isWifiEnabled = false,
                isMobileDataEnabled = false,
                offlineReason = OfflineReason.RADIOS_OFF
            ).statusPillText()
        )
        assertEquals(
            "No signal",
            baseOffline.copy(
                isWifiEnabled = true,
                offlineReason = OfflineReason.NO_SIGNAL
            ).statusPillText()
        )
        assertEquals(
            "Wi-Fi, no internet",
            wifiSnapshot(rssiDbm = -62).copy(
                hasInternet = false,
                isWifiEnabled = true,
                offlineReason = OfflineReason.CAPTIVE_OR_NO_INTERNET
            ).statusPillText()
        )
        assertEquals(
            "Mobile data, no internet",
            baseOffline.copy(
                transport = "Mobile data",
                isMobileInUse = true,
                isMobileDataEnabled = true,
                mobileNetworkType = "LTE",
                hasInternet = false,
                offlineReason = OfflineReason.CAPTIVE_OR_NO_INTERNET
            ).statusPillText()
        )

        // Disconnected fallback when offlineReason is NONE
        assertEquals("No connection", baseOffline.statusPillText())

        // Online Wi-Fi states (with and without band)
        assertEquals(
            "Wi-Fi, 5 GHz",
            wifiSnapshot(rssiDbm = -58).copy(
                isWifiEnabled = true,
                offlineReason = OfflineReason.NONE
            ).statusPillText()
        )
        assertEquals(
            "Wi-Fi",
            wifiSnapshot(rssiDbm = -58).copy(
                wifiBand = null,
                isWifiEnabled = true,
                offlineReason = OfflineReason.NONE
            ).statusPillText()
        )

        // Online Mobile data states (with and without network type)
        assertEquals(
            "Mobile data, 5G",
            baseOffline.copy(
                transport = "Mobile data",
                isMobileInUse = true,
                isMobileDataEnabled = true,
                mobileNetworkType = "5G",
                mobileRsrpDbm = -85,
                hasInternet = true,
                offlineReason = OfflineReason.NONE
            ).statusPillText()
        )
        assertEquals(
            "Mobile data",
            baseOffline.copy(
                transport = "Mobile data",
                isMobileInUse = true,
                isMobileDataEnabled = true,
                mobileNetworkType = null,
                mobileRsrpDbm = -90,
                hasInternet = true,
                offlineReason = OfflineReason.NONE
            ).statusPillText()
        )
    }
}
