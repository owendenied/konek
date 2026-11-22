package com.group5.konek.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group5.konek.data.KonekRepository
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.CheckEvaluation
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.HotColdState
import com.group5.konek.domain.HotColdTracker
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.OfflineReason
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.RoomNetworkAdvice
import com.group5.konek.domain.SavedSpotEntity
import com.group5.konek.domain.ScoringEngine
import com.group5.konek.domain.SignalTrend
import com.group5.konek.domain.SwitchLogEntity
import com.group5.konek.domain.ThermalLevel
import com.group5.konek.domain.formatRelativeTimestamp
import com.group5.konek.network.LatencyProbe
import com.group5.konek.network.NetworkReader
import com.group5.konek.network.NetworkSwitchMonitor
import com.group5.konek.network.ProbeOutcome
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Finite state machine governing the Check screen lifecycle.
 */
sealed interface CheckState {
    data object Idle : CheckState
    data class Checking(
        val completedRequests: Int = 0,
        val lastRttMs: Int? = null,
        val rttHistory: List<Int> = emptyList()
    ) : CheckState
    data class Result(val evaluation: CheckEvaluation) : CheckState
    data class NoInternet(val transport: String) : CheckState
    data class NoConnection(val reason: OfflineReason) : CheckState
    data class Switched(
        val fromNet: String,
        val toNet: String,
        val fromIp: String,
        val toIp: String,
        val gapSec: Double
    ) : CheckState
    data class Error(val message: String) : CheckState
}

/**
 * Production MVVM ViewModel coordinating live HTTPS 204 latency/jitter probing,
 * vertical handoff logging, 1.0s zero-data Hot and Cold signal tracking,
 * Room saved spot ranking, and local preferences persistence.
 */
class KonekViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val repository = KonekRepository.create(application)
    private val networkReader = NetworkReader(application)
    private val switchMonitor = NetworkSwitchMonitor(application, networkReader)
    private val latencyProbe = LatencyProbe(networkReader, switchMonitor)
    private val hotColdTracker = HotColdTracker()

    private val _onboardingCompleted = MutableStateFlow(
        prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
    )
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val _selectedActivity = MutableStateFlow(ActivityType.ONLINE_QUIZ)
    val selectedActivity: StateFlow<ActivityType> = _selectedActivity.asStateFlow()

    private val _checkState = MutableStateFlow<CheckState>(CheckState.Idle)
    val checkState: StateFlow<CheckState> = _checkState.asStateFlow()

    private val _currentSnapshot = MutableStateFlow(networkReader.readSnapshot())
    val currentSnapshot: StateFlow<NetworkSnapshot> = _currentSnapshot.asStateFlow()

    private val _hasLocationPermission = MutableStateFlow(networkReader.hasLocationPermission())
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    private val _hasPhonePermission = MutableStateFlow(networkReader.hasPhonePermission())
    val hasPhonePermission: StateFlow<Boolean> = _hasPhonePermission.asStateFlow()

    private val _lastMetrics = MutableStateFlow(loadPersistedLastMetrics())
    val lastMetrics: StateFlow<ProbeMetrics?> = _lastMetrics.asStateFlow()

    private val _lastCheckEpochMs = MutableStateFlow(loadPersistedLastCheckEpochMs())
    val lastCheckEpochMs: StateFlow<Long?> = _lastCheckEpochMs.asStateFlow()

    private val _lastCheckLabel = MutableStateFlow(
        _lastCheckEpochMs.value?.let { formatRelativeTimestamp(it) }
    )
    val lastCheckLabel: StateFlow<String?> = _lastCheckLabel.asStateFlow()

    private val _isSaveSheetVisible = MutableStateFlow(false)
    val isSaveSheetVisible: StateFlow<Boolean> = _isSaveSheetVisible.asStateFlow()

    private val _saveConfirmationMessage = MutableStateFlow<String?>(null)
    val saveConfirmationMessage: StateFlow<String?> = _saveConfirmationMessage.asStateFlow()

    // Hot & Cold live radio tracker state (100% real sensor readings)
    private val _hotColdState = MutableStateFlow(
        initialHotColdState(_currentSnapshot.value)
    )
    val hotColdState: StateFlow<HotColdState> = _hotColdState.asStateFlow()

    private val _showHotColdSavePrompt = MutableStateFlow(true)
    val showHotColdSavePrompt: StateFlow<Boolean> = _showHotColdSavePrompt.asStateFlow()

    // My Spots & Switch Log Room flows
    val spots: StateFlow<List<SavedSpotEntity>> = repository.spots.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val switchLogs: StateFlow<List<SwitchLogEntity>> = repository.switchLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val todaySwitchCount: StateFlow<Int> = repository.todaySwitchCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = 0
    )

    private val _selectedBuilding = MutableStateFlow("")
    private val _rankingActivity = MutableStateFlow(ActivityType.ONLINE_QUIZ)
    val rankingActivity: StateFlow<ActivityType> = _rankingActivity.asStateFlow()

    val buildingsWithCounts: StateFlow<List<Pair<String, Int>>> = spots
        .combine(_selectedBuilding) { allSpots, _ ->
            repository.buildingNamesAndCounts(allSpots)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val activeBuilding: StateFlow<String> = spots
        .combine(_selectedBuilding) { allSpots, chosen ->
            val names = repository.buildingNamesAndCounts(allSpots).map { it.first }
            when {
                chosen.isNotBlank() && names.any { it.equals(chosen, ignoreCase = true) } ->
                    names.first { it.equals(chosen, ignoreCase = true) }
                names.isNotEmpty() -> names.first()
                else -> ""
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ""
        )

    val rankedSpots: StateFlow<List<SavedSpotEntity>> = combine(
        spots,
        activeBuilding,
        _rankingActivity
    ) { allSpots, building, activity ->
        if (building.isBlank()) emptyList()
        else repository.rankSpotsForBuilding(allSpots, building, activity)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val roomAdviceList: StateFlow<List<RoomNetworkAdvice>> = combine(
        spots,
        activeBuilding,
        _rankingActivity
    ) { allSpots, building, activity ->
        if (building.isBlank()) emptyList()
        else repository.computeRoomAdvice(allSpots, building, activity)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    private var probeJob: Job? = null
    private var hotColdJob: Job? = null
    private var openSaveOnNextResult = false

    init {
        switchMonitor.start()

        viewModelScope.launch {
            switchMonitor.activeSnapshot.collect { liveSnapshot ->
                _currentSnapshot.value = liveSnapshot
                _hasLocationPermission.value = networkReader.hasLocationPermission()
                _hasPhonePermission.value = networkReader.hasPhonePermission()
            }
        }

        viewModelScope.launch {
            switchMonitor.switchEvents.collect { event ->
                repository.recordSwitch(event)
            }
        }

        // Periodic lightweight zero-data radio metadata refresh so Details & Check stay live
        viewModelScope.launch {
            while (true) {
                delay(2500L)
                if (hotColdJob == null) {
                    refreshLiveSnapshot()
                }
            }
        }
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
        _onboardingCompleted.value = true
        refreshLiveSnapshot()
    }

    fun replayOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, false).apply()
        _onboardingCompleted.value = false
    }

    fun refreshLiveSnapshot() {
        val snapshot = switchMonitor.refreshSnapshot()
        _currentSnapshot.value = snapshot
        _hasLocationPermission.value = networkReader.hasLocationPermission()
        _hasPhonePermission.value = networkReader.hasPhonePermission()
        _lastCheckEpochMs.value?.let { epoch ->
            _lastCheckLabel.value = formatRelativeTimestamp(epoch)
        }
    }

    fun selectActivity(activity: ActivityType) {
        _selectedActivity.value = activity
        val currentState = _checkState.value
        if (currentState is CheckState.Result) {
            val prevEval = currentState.evaluation
            val reEvaluated = ScoringEngine.evaluate(
                pickedActivity = activity,
                metrics = prevEval.metrics,
                networkSnapshot = prevEval.networkSnapshot,
                timestampLabel = prevEval.timestampLabel
            )
            _checkState.value = CheckState.Result(reEvaluated)
        }
    }

    fun selectBuilding(buildingName: String) {
        _selectedBuilding.value = buildingName
    }

    fun selectRankingActivity(activity: ActivityType) {
        _rankingActivity.value = activity
    }

    fun startCheck(autoOpenSaveAfterCheck: Boolean = false) {
        probeJob?.cancel()
        openSaveOnNextResult = autoOpenSaveAfterCheck

        val snapshot = switchMonitor.refreshSnapshot()
        _currentSnapshot.value = snapshot

        val isDisconnected = snapshot.offlineReason == OfflineReason.AIRPLANE_MODE ||
            snapshot.offlineReason == OfflineReason.RADIOS_OFF ||
            snapshot.offlineReason == OfflineReason.NO_SIGNAL ||
            !snapshot.isConnected
        if (isDisconnected) {
            openSaveOnNextResult = false
            val resolvedReason = if (snapshot.offlineReason == OfflineReason.NONE) {
                OfflineReason.NO_SIGNAL
            } else {
                snapshot.offlineReason
            }
            _checkState.value = CheckState.NoConnection(resolvedReason)
            return
        }
        if (snapshot.offlineReason == OfflineReason.CAPTIVE_OR_NO_INTERNET || !snapshot.hasInternet) {
            openSaveOnNextResult = false
            _checkState.value = CheckState.NoInternet(snapshot.transport)
            return
        }

        _checkState.value = CheckState.Checking(
            completedRequests = 0,
            lastRttMs = null,
            rttHistory = emptyList()
        )
        probeJob = viewModelScope.launch {
            val outcome = latencyProbe.runProbe { step ->
                _checkState.value = CheckState.Checking(
                    completedRequests = step.completedRequests,
                    lastRttMs = step.lastRttMs,
                    rttHistory = step.rttHistory
                )
            }
            when (outcome) {
                is ProbeOutcome.Success -> {
                    val finalSnapshot = switchMonitor.refreshSnapshot()
                    _currentSnapshot.value = finalSnapshot
                    val nowMs = System.currentTimeMillis()
                    val timestamp = formatRelativeTimestamp(nowMs, nowMs)
                    val evaluation = ScoringEngine.evaluate(
                        pickedActivity = _selectedActivity.value,
                        metrics = outcome.metrics,
                        networkSnapshot = finalSnapshot,
                        timestampLabel = timestamp
                    )
                    persistLastMetrics(outcome.metrics, nowMs)
                    _lastMetrics.value = outcome.metrics
                    _lastCheckEpochMs.value = nowMs
                    _lastCheckLabel.value = timestamp
                    _checkState.value = CheckState.Result(evaluation)
                    if (openSaveOnNextResult && evaluation.overallGrade != ConnectionGrade.POOR) {
                        _isSaveSheetVisible.value = true
                    }
                    openSaveOnNextResult = false
                }

                is ProbeOutcome.Interrupted -> {
                    openSaveOnNextResult = false
                    _currentSnapshot.value = switchMonitor.refreshSnapshot()
                    _checkState.value = CheckState.Switched(
                        fromNet = outcome.fromNetwork,
                        toNet = outcome.toNetwork,
                        fromIp = outcome.fromIp,
                        toIp = outcome.toIp,
                        gapSec = outcome.gapSeconds
                    )
                }

                is ProbeOutcome.NoInternet -> {
                    openSaveOnNextResult = false
                    val snap = switchMonitor.refreshSnapshot()
                    _currentSnapshot.value = snap
                    val disconnected = snap.offlineReason == OfflineReason.AIRPLANE_MODE ||
                        snap.offlineReason == OfflineReason.RADIOS_OFF ||
                        snap.offlineReason == OfflineReason.NO_SIGNAL ||
                        !snap.isConnected
                    _checkState.value = if (disconnected) {
                        val reason = if (snap.offlineReason == OfflineReason.NONE) {
                            OfflineReason.NO_SIGNAL
                        } else {
                            snap.offlineReason
                        }
                        CheckState.NoConnection(reason)
                    } else {
                        CheckState.NoInternet(snap.transport)
                    }
                }

                is ProbeOutcome.Cancelled -> {
                    openSaveOnNextResult = false
                    _checkState.value = CheckState.Idle
                }

                is ProbeOutcome.Error -> {
                    openSaveOnNextResult = false
                    _checkState.value = CheckState.Error(outcome.message)
                }
            }
        }
    }

    fun cancelCheck() {
        probeJob?.cancel()
        openSaveOnNextResult = false
        _checkState.value = CheckState.Idle
    }

    fun resetCheckToIdle() {
        probeJob?.cancel()
        openSaveOnNextResult = false
        _checkState.value = CheckState.Idle
    }

    fun openSaveSheet() {
        _isSaveSheetVisible.value = true
    }

    fun dismissSaveSheet() {
        _isSaveSheetVisible.value = false
    }

    fun saveCurrentSpot(buildingName: String, spotName: String) {
        val currentResult = _checkState.value as? CheckState.Result ?: return
        val cleanBuilding = buildingName.trim()
        val cleanSpot = spotName.trim()
        if (cleanBuilding.isEmpty() || cleanSpot.isEmpty()) return

        viewModelScope.launch {
            repository.saveEvaluationAsSpot(
                evaluation = currentResult.evaluation,
                buildingName = cleanBuilding,
                spotName = cleanSpot
            )
            _selectedBuilding.value = cleanBuilding
            _isSaveSheetVisible.value = false
            _saveConfirmationMessage.value = "Saved \"$cleanSpot\" under $cleanBuilding"
        }
    }

    fun clearSaveConfirmation() {
        _saveConfirmationMessage.value = null
    }

    fun deleteSpot(spotId: Long) {
        viewModelScope.launch {
            repository.deleteSpot(spotId)
            _saveConfirmationMessage.value = "Spot removed"
        }
    }

    fun clearAllSpots() {
        viewModelScope.launch {
            repository.clearAllSpots()
            _selectedBuilding.value = ""
            _saveConfirmationMessage.value = "Cleared all saved spots"
        }
    }

    fun clearAllSwitchLogs() {
        viewModelScope.launch {
            repository.clearAllSwitchLogs()
            _saveConfirmationMessage.value = "Cleared switch log"
        }
    }

    // --- Hot & Cold live sensor loop (1.0s interval, 0 mobile data sent) ---

    fun startHotAndCold() {
        hotColdJob?.cancel()
        hotColdTracker.reset()
        _showHotColdSavePrompt.value = true

        val initialSnap = switchMonitor.refreshSnapshot()
        _currentSnapshot.value = initialSnap
        initialSnap.activeSignalDbm?.let { dbm ->
            _hotColdState.value = hotColdTracker.update(dbm)
        }

        hotColdJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val liveSnap = switchMonitor.refreshSnapshot()
                _currentSnapshot.value = liveSnap
                liveSnap.activeSignalDbm?.let { dbm ->
                    val updated = hotColdTracker.update(dbm)
                    _hotColdState.value = updated
                    if (updated.isNewPeak && updated.isGoodToSave) {
                        _showHotColdSavePrompt.value = true
                    }
                }
            }
        }
    }

    fun stopHotAndCold() {
        hotColdJob?.cancel()
        hotColdJob = null
    }

    fun dismissHotColdSavePrompt() {
        _showHotColdSavePrompt.value = false
    }

    override fun onCleared() {
        super.onCleared()
        hotColdJob?.cancel()
        probeJob?.cancel()
        switchMonitor.stop()
    }

    private fun initialHotColdState(snapshot: NetworkSnapshot): HotColdState {
        val dbm = snapshot.activeSignalDbm
        return if (dbm != null) {
            hotColdTracker.update(dbm)
        } else {
            HotColdState(
                currentDbm = -100,
                strongestDbm = -100,
                segmentsFilled = 0,
                thermalLevel = ThermalLevel.COLD,
                headline = "No active signal",
                isGoodToSave = false,
                trend = SignalTrend.STEADY,
                isNewPeak = false,
                normalizedSignalLevel = 0f
            )
        }
    }

    private fun persistLastMetrics(metrics: ProbeMetrics, epochMs: Long) {
        prefs.edit()
            .putLong(KEY_LAST_CHECK_EPOCH_MS, epochMs)
            .putInt(KEY_LAST_LATENCY_MS, metrics.latencyMs)
            .putInt(KEY_LAST_JITTER_MS, metrics.jitterMs)
            .putInt(KEY_LAST_FAILED_COUNT, metrics.failedCount)
            .putInt(KEY_LAST_TOTAL_REQUESTS, metrics.totalRequests)
            .putFloat(KEY_LAST_DATA_USED_KB, metrics.dataUsedKb.toFloat())
            .apply()
    }

    private fun loadPersistedLastCheckEpochMs(): Long? {
        val epoch = prefs.getLong(KEY_LAST_CHECK_EPOCH_MS, -1L)
        return epoch.takeIf { it > 0L }
    }

    private fun loadPersistedLastMetrics(): ProbeMetrics? {
        val epoch = prefs.getLong(KEY_LAST_CHECK_EPOCH_MS, -1L)
        if (epoch <= 0L) return null
        return ProbeMetrics(
            latencyMs = prefs.getInt(KEY_LAST_LATENCY_MS, 0),
            jitterMs = prefs.getInt(KEY_LAST_JITTER_MS, 0),
            failedCount = prefs.getInt(KEY_LAST_FAILED_COUNT, 0),
            totalRequests = prefs.getInt(KEY_LAST_TOTAL_REQUESTS, 10),
            dataUsedKb = prefs.getFloat(KEY_LAST_DATA_USED_KB, 0f).toDouble()
        )
    }

    companion object {
        private const val PREFS_NAME = "konek_prefs"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_LAST_CHECK_EPOCH_MS = "last_check_epoch_ms"
        private const val KEY_LAST_LATENCY_MS = "last_latency_ms"
        private const val KEY_LAST_JITTER_MS = "last_jitter_ms"
        private const val KEY_LAST_FAILED_COUNT = "last_failed_count"
        private const val KEY_LAST_TOTAL_REQUESTS = "last_total_requests"
        private const val KEY_LAST_DATA_USED_KB = "last_data_used_kb"
    }
}
