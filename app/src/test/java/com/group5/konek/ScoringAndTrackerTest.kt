package com.group5.konek

import com.group5.konek.data.KonekRepository
import com.group5.konek.data.KonekSeedData
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.HotColdTracker
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.SavedSpotEntity
import com.group5.konek.domain.ScoringEngine
import com.group5.konek.domain.ThermalLevel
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
    fun hotColdTracker_progressesColdWarmHotAndPreservesStrongestPeak() {
        val tracker = HotColdTracker()
        assertNull(tracker.strongestDbm)

        val cold = tracker.update(-86)
        assertEquals(ThermalLevel.COLD, cold.thermalLevel)
        assertEquals("Cold. Keep walking slowly.", cold.headline)
        assertFalse(cold.isGoodToSave)
        assertEquals(-86, cold.strongestDbm)
        assertTrue(cold.segmentsFilled in 1..4)

        val warmBoundary = tracker.update(-78)
        assertEquals(ThermalLevel.WARM, warmBoundary.thermalLevel)
        assertEquals("Getting warmer...", warmBoundary.headline)
        assertFalse(warmBoundary.isGoodToSave)
        assertEquals(-78, warmBoundary.strongestDbm)

        val hot = tracker.update(-61)
        assertEquals(ThermalLevel.HOT, hot.thermalLevel)
        assertEquals("Hot! Strong signal here.", hot.headline)
        assertTrue(hot.isGoodToSave)
        assertEquals(-61, hot.strongestDbm)
        assertTrue(hot.segmentsFilled >= 7)

        // Stepping back into a weaker spot should keep strongestDbm = -61.
        val cooler = tracker.update(-70)
        assertEquals(ThermalLevel.WARM, cooler.thermalLevel)
        assertEquals(-70, cooler.currentDbm)
        assertEquals(-61, cooler.strongestDbm)
        assertFalse(cooler.isGoodToSave)

        assertEquals(1, HotColdTracker.mapDbmToSegments(-100))
        assertEquals(10, HotColdTracker.mapDbmToSegments(-40))

        tracker.reset()
        assertNull(tracker.strongestDbm)
    }

    @Test
    fun repositoryRankingAndRoomAdvice_matchSeedDataAndPreferMobileInRoom304() {
        val seedSpots = KonekSeedData.initialSpots(nowMs = 1_700_000_000_000L)

        val buildingCounts = KonekRepository.buildingNamesAndCounts(seedSpots)
        assertEquals(listOf("Main Building" to 3, "Boarding house" to 2), buildingCounts)

        val rankedMain = KonekRepository.rankSpotsForBuilding(
            spots = seedSpots,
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
            spots = seedSpots,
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
}
