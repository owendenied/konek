package com.group5.konek.domain

import kotlin.math.roundToInt

/**
 * Zero-data live signal strength tracker for the Hot and Cold spot-finding mode.
 * Maps Wi-Fi RSSI or cellular RSRP (-100 dBm .. -40 dBm) into 1..10 thermal segments
 * and 0f..100f continuous level while tracking trend and peak dBm for the walk session.
 */
class HotColdTracker {

    private var strongestObservedDbm: Int? = null
    private var previousObservedDbm: Int? = null

    /** Returns the strongest dBm recorded since creation or the last [reset], if any. */
    val strongestDbm: Int?
        get() = strongestObservedDbm

    /** Clears the tracked peak and previous signal reading for a new walk session. */
    fun reset() {
        strongestObservedDbm = null
        previousObservedDbm = null
    }

    /**
     * Updates tracker state with a new signal reading in [dbm] and returns the resulting [HotColdState].
     */
    fun update(dbm: Int): HotColdState {
        val previousReading = previousObservedDbm
        val trend = when {
            previousReading == null -> SignalTrend.STEADY
            dbm >= previousReading + TREND_STEP_DBM -> SignalTrend.STRONGER
            dbm <= previousReading - TREND_STEP_DBM -> SignalTrend.WEAKER
            else -> SignalTrend.STEADY
        }

        val previousPeak = strongestObservedDbm
        val isNewPeak = previousPeak != null && dbm > previousPeak
        val updatedPeak = if (previousPeak == null) dbm else maxOf(previousPeak, dbm)

        strongestObservedDbm = updatedPeak
        previousObservedDbm = dbm

        val segments = mapDbmToSegments(dbm)
        val normalizedLevel = mapDbmToNormalizedLevel(dbm)
        val thermalLevel = classifyThermalLevel(dbm)
        val headline = headlineFor(thermalLevel)
        val isGoodToSave = thermalLevel == ThermalLevel.HOT

        return HotColdState(
            currentDbm = dbm,
            strongestDbm = updatedPeak,
            segmentsFilled = segments,
            thermalLevel = thermalLevel,
            headline = headline,
            isGoodToSave = isGoodToSave,
            trend = trend,
            isNewPeak = isNewPeak,
            normalizedSignalLevel = normalizedLevel
        )
    }

    /**
     * Convenience overload that extracts the active radio signal from [snapshot], if available.
     */
    fun update(snapshot: NetworkSnapshot): HotColdState? {
        val dbm = snapshot.activeSignalDbm ?: return null
        return update(dbm)
    }

    companion object {
        const val MIN_DBM = -100
        const val MAX_DBM = -40
        const val TOTAL_SEGMENTS = 10
        const val HOT_THRESHOLD_DBM = -65
        const val WARM_THRESHOLD_DBM = -78
        const val TREND_STEP_DBM = 2

        /** Maps a dBm reading within [-100, -40] into 1..10 filled segments. */
        fun mapDbmToSegments(dbm: Int): Int {
            val clamped = dbm.coerceIn(MIN_DBM, MAX_DBM)
            val normalized = (clamped - MIN_DBM).toDouble() / (MAX_DBM - MIN_DBM).toDouble()
            return (1 + (normalized * (TOTAL_SEGMENTS - 1)).roundToInt())
                .coerceIn(1, TOTAL_SEGMENTS)
        }

        /** Maps a dBm reading within [-100, -40] into a continuous 0f..100f scale for Rive and UI. */
        fun mapDbmToNormalizedLevel(dbm: Int): Float =
            ((dbm - (-100f)) / 60f * 100f).coerceIn(0f, 100f)

        /** Classifies [dbm] into HOT (>= -65), WARM (-78..-66), or COLD (< -78). */
        fun classifyThermalLevel(dbm: Int): ThermalLevel = when {
            dbm >= HOT_THRESHOLD_DBM -> ThermalLevel.HOT
            dbm >= WARM_THRESHOLD_DBM -> ThermalLevel.WARM
            else -> ThermalLevel.COLD
        }

        /** Returns the user-facing headline for [level]. */
        fun headlineFor(level: ThermalLevel): String = when (level) {
            ThermalLevel.HOT -> "Hot! Strong signal here."
            ThermalLevel.WARM -> "Getting warmer..."
            ThermalLevel.COLD -> "Cold. Keep walking slowly."
        }
    }
}
