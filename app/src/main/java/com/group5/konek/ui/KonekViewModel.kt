package com.group5.konek.ui

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group5.konek.data.KonekRepository
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.CheckEvaluation
import com.group5.konek.domain.CheckOutcome
import com.group5.konek.domain.CheckRecordEntity
import com.group5.konek.domain.CheckRecords
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.HotColdState
import com.group5.konek.domain.HistorySummary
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
import com.group5.konek.domain.TrialRow
import com.group5.konek.domain.TrialState
import com.group5.konek.domain.TrialSummary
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
import kotlinx.coroutines.flow.map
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

    // --- Check history (Room table check_history) ---

    /** Every recorded check, newest first (normal checks and trial checks; see [CheckRecordEntity.isTrial]). */
    val history: StateFlow<List<CheckRecordEntity>> = repository.checkHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    /** Roll-up of [history]: count, average score, success count, best transport, checks today. */
    val historySummary: StateFlow<HistorySummary> = history
        .map { records -> HistorySummary.from(records) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HistorySummary.EMPTY
        )

    // --- R1/R2 trial runner ---

    private val _trialState = MutableStateFlow<TrialState>(TrialState.Idle)

    /** Idle -> Running(current, total, completed) -> Done(summary). See [startTrials]. */
    val trialState: StateFlow<TrialState> = _trialState.asStateFlow()

    /** True while [startTrials] is running; normal checks are refused meanwhile. */
    val isTrialRunning: Boolean
        get() = trialJob?.isCompleted == false

    // --- External "start a check" requests (Quick Settings tile, launcher shortcut) ---

    /**
     * True when the tile or the "Check connection" shortcut asked for a check. The UI should
     * switch to the Check screen and call [consumeLaunchCheckRequest] once onboarding is done.
     */
    val launchCheckRequest: StateFlow<Boolean> = LaunchRequests.pendingCheck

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
    private var trialJob: Job? = null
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

    /**
     * Runs one connection check and drives [checkState]. Every check where the probe actually
     * ran (SUCCESS, INTERRUPTED, NO_INTERNET, ERROR) is written to [history] with its wall-clock
     * duration. Refused (with a snackbar message) while a trial run is in progress.
     */
    fun startCheck(autoOpenSaveAfterCheck: Boolean = false) {
        if (isTrialRunning) {
            _saveConfirmationMessage.value = "Trial run in progress. Cancel it to run a check."
            return
        }
        probeJob?.cancel()
        openSaveOnNextResult = autoOpenSaveAfterCheck
        val checkStartMs = SystemClock.elapsedRealtime()
        val pickedActivity = _selectedActivity.value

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
            val durationMs = SystemClock.elapsedRealtime() - checkStartMs
            recordFailedOutcome(outcome, pickedActivity, snapshot, durationMs, trialRunId = null)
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
                    recordCheck(
                        CheckRecords.success(
                            evaluation = evaluation,
                            epochMs = nowMs,
                            durationMs = durationMs
                        )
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
        // The spot keeps the time the check ran, not the time Save was tapped. A Result is only
        // shown after a successful check, which sets _lastCheckEpochMs to that check's time.
        val checkedAtMs = _lastCheckEpochMs.value ?: System.currentTimeMillis()

        viewModelScope.launch {
            repository.saveEvaluationAsSpot(
                evaluation = currentResult.evaluation,
                buildingName = cleanBuilding,
                spotName = cleanSpot,
                epochMs = checkedAtMs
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

    // --- Check history ---

    /** Deletes every history row (trial rows included). */
    fun clearHistory() {
        viewModelScope.launch {
            repository.clearCheckHistory()
            _saveConfirmationMessage.value = "Cleared check history"
        }
    }

    fun deleteHistoryRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteCheckRecord(id)
        }
    }

    // --- R1/R2 trial runner ---

    /**
     * Runs [count] checks back to back (about 1.5 s apart) to produce R1 (<= 6 s) and R2
     * (<= 20 KB) evidence. Uses the latency probe directly and never touches [checkState].
     * Each trial is saved to [history] with a shared trialRunId (the run's start epoch ms).
     * An offline, interrupted, or failed trial becomes a failed row and the run continues.
     *
     * Refused (returns false, shows a snackbar message) while a normal check is running or a
     * trial run is already in progress. Normal checks are likewise refused while trials run.
     *
     * @param count number of trials, clamped to 1..[MAX_TRIAL_COUNT].
     * @return true when the run started.
     */
    fun startTrials(count: Int = DEFAULT_TRIAL_COUNT): Boolean {
        if (isTrialRunning) return false
        if (probeJob?.isActive == true || _checkState.value is CheckState.Checking) {
            _saveConfirmationMessage.value = "Finish the current check before starting trials."
            return false
        }
        val total = count.coerceIn(1, MAX_TRIAL_COUNT)
        val trialRunId = System.currentTimeMillis()
        val pickedActivity = _selectedActivity.value
        _trialState.value = TrialState.Running(
            current = 1,
            total = total,
            completed = emptyList(),
            trialRunId = trialRunId
        )

        trialJob = viewModelScope.launch {
            val rows = mutableListOf<TrialRow>()
            try {
                for (index in 1..total) {
                    _trialState.value = TrialState.Running(index, total, rows.toList(), trialRunId)
                    val startMs = SystemClock.elapsedRealtime()
                    val startSnapshot = networkReader.readSnapshot()
                    val outcome = latencyProbe.runProbe()
                    val durationMs = SystemClock.elapsedRealtime() - startMs
                    if (outcome is ProbeOutcome.Cancelled) break

                    val nowMs = System.currentTimeMillis()
                    val row: TrialRow
                    if (outcome is ProbeOutcome.Success) {
                        val evaluation = ScoringEngine.evaluate(
                            pickedActivity = pickedActivity,
                            metrics = outcome.metrics,
                            networkSnapshot = networkReader.readSnapshot(),
                            timestampLabel = formatRelativeTimestamp(nowMs, nowMs)
                        )
                        recordCheck(CheckRecords.success(evaluation, nowMs, durationMs, trialRunId))
                        row = TrialRow(
                            index = index,
                            durationMs = durationMs,
                            dataUsedKb = outcome.metrics.dataUsedKb,
                            latencyMs = outcome.metrics.latencyMs,
                            jitterMs = outcome.metrics.jitterMs,
                            failedCount = outcome.metrics.failedCount,
                            outcome = CheckOutcome.SUCCESS
                        )
                    } else {
                        recordFailedOutcome(outcome, pickedActivity, startSnapshot, durationMs, trialRunId)
                        row = TrialRow(
                            index = index,
                            durationMs = durationMs,
                            dataUsedKb = null,
                            latencyMs = null,
                            jitterMs = null,
                            failedCount = null,
                            outcome = outcome.toCheckOutcome() ?: CheckOutcome.ERROR
                        )
                    }
                    rows += row
                    _trialState.value = TrialState.Running(index, total, rows.toList(), trialRunId)
                    if (index < total) delay(TRIAL_GAP_MS)
                }
            } finally {
                _trialState.value = if (rows.isEmpty()) {
                    TrialState.Idle
                } else {
                    TrialState.Done(
                        TrialSummary(
                            trialRunId = trialRunId,
                            requestedCount = total,
                            rows = rows.toList(),
                            cancelled = rows.size < total
                        )
                    )
                }
            }
        }
        return true
    }

    /** Stops a trial run. Finished trials stay in history; state becomes Done (or Idle if none ran). */
    fun cancelTrials() {
        trialJob?.cancel()
    }

    /** Returns [trialState] from Done to Idle (e.g. when the report screen is closed). */
    fun dismissTrialResult() {
        if (!isTrialRunning) _trialState.value = TrialState.Idle
    }

    // --- External launch requests ---

    /**
     * Call when [launchCheckRequest] is true and the Check screen is visible. Clears the request
     * and starts a check.
     *
     * - Onboarding not finished: the request stays pending, returns false.
     * - A trial run is in progress: the request is dropped with a snackbar message, returns false.
     * - A check is already running: the request is dropped (that check continues), returns false.
     *
     * @return true when a check was started.
     */
    fun consumeLaunchCheckRequest(): Boolean {
        if (!LaunchRequests.pendingCheck.value) return false
        if (!_onboardingCompleted.value) return false
        LaunchRequests.consume()
        if (isTrialRunning) {
            _saveConfirmationMessage.value = "Trial run in progress. Cancel it to run a check."
            return false
        }
        if (probeJob?.isActive == true) return false
        startCheck()
        return true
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
        trialJob?.cancel()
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

    /** Inserts in its own coroutine so cancelling the probe job cannot drop the row. */
    private fun recordCheck(record: CheckRecordEntity) {
        viewModelScope.launch { repository.recordCheck(record) }
    }

    /** Records INTERRUPTED / NO_INTERNET / ERROR outcomes; ignores Success and Cancelled. */
    private fun recordFailedOutcome(
        outcome: ProbeOutcome,
        pickedActivity: ActivityType,
        snapshot: NetworkSnapshot,
        durationMs: Long,
        trialRunId: Long?
    ) {
        if (outcome is ProbeOutcome.Success) return
        val checkOutcome = outcome.toCheckOutcome() ?: return
        recordCheck(
            CheckRecords.failure(
                pickedActivity = pickedActivity,
                snapshot = snapshot,
                outcome = checkOutcome,
                epochMs = System.currentTimeMillis(),
                durationMs = durationMs,
                totalRequests = LatencyProbe.TOTAL_REQUESTS,
                trialRunId = trialRunId
            )
        )
    }

    /** Null for Cancelled, which is never recorded. */
    private fun ProbeOutcome.toCheckOutcome(): CheckOutcome? = when (this) {
        is ProbeOutcome.Success -> CheckOutcome.SUCCESS
        is ProbeOutcome.Interrupted -> CheckOutcome.INTERRUPTED
        is ProbeOutcome.NoInternet -> CheckOutcome.NO_INTERNET
        is ProbeOutcome.Error -> CheckOutcome.ERROR
        is ProbeOutcome.Cancelled -> null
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
        /** Default number of checks in one trial run (R1 target is 10/10). */
        const val DEFAULT_TRIAL_COUNT = 10
        const val MAX_TRIAL_COUNT = 50

        /** Pause between trials so each check starts from a quiet radio. */
        const val TRIAL_GAP_MS = 1_500L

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
