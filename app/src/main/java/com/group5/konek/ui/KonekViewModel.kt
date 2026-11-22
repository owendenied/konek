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
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.domain.RoomNetworkAdvice
import com.group5.konek.domain.SavedSpotEntity
import com.group5.konek.domain.ScoringEngine
import com.group5.konek.domain.SwitchLogEntity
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Finite state machine governing the Check screen lifecycle.
 */
sealed interface CheckState {
    data object Idle : CheckState
    data class Checking(val progressDots: Int = 1) : CheckState
    data class Result(val evaluation: CheckEvaluation) : CheckState
    data class NoInternet(val transport: String) : CheckState
    data object NoConnection : CheckState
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
 * Discrete scenario switcher allowing live Android probes or one-tap mockup scenarios
 * during demos.
 */
enum class DemoMode(val label: String) {
    LIVE("Live"),
    GOOD_82("Good 82"),
    POOR_34("Poor 34"),
    NO_INTERNET("No Internet"),
    NETWORK_SWITCH("Network Switch")
}

/**
 * Primary MVVM ViewModel coordinating network probing, vertical handoff logging,
 * zero-data Hot and Cold tracking, saved spot ranking, and onboarding persistence.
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

    private val _demoMode = MutableStateFlow(DemoMode.LIVE)
    val demoMode: StateFlow<DemoMode> = _demoMode.asStateFlow()

    private val _selectedActivity = MutableStateFlow(ActivityType.ONLINE_QUIZ)
    val selectedActivity: StateFlow<ActivityType> = _selectedActivity.asStateFlow()

    private val _checkState = MutableStateFlow<CheckState>(CheckState.Idle)
    val checkState: StateFlow<CheckState> = _checkState.asStateFlow()

    private val _currentSnapshot = MutableStateFlow(networkReader.readSnapshot())
    val currentSnapshot: StateFlow<NetworkSnapshot> = _currentSnapshot.asStateFlow()

    private val _lastMetrics = MutableStateFlow<ProbeMetrics?>(null)
    val lastMetrics: StateFlow<ProbeMetrics?> = _lastMetrics.asStateFlow()

    private val _lastCheckLabel = MutableStateFlow<String?>(null)
    val lastCheckLabel: StateFlow<String?> = _lastCheckLabel.asStateFlow()

    private val _isSaveSheetVisible = MutableStateFlow(false)
    val isSaveSheetVisible: StateFlow<Boolean> = _isSaveSheetVisible.asStateFlow()

    private val _saveConfirmationMessage = MutableStateFlow<String?>(null)
    val saveConfirmationMessage: StateFlow<String?> = _saveConfirmationMessage.asStateFlow()

    // Hot & Cold state
    private val _hotColdState = MutableStateFlow(
        hotColdTracker.update(networkReader.readSnapshot().activeSignalDbm ?: -65)
    )
    val hotColdState: StateFlow<HotColdState> = _hotColdState.asStateFlow()

    private val _isHotColdSimulated = MutableStateFlow(false)
    val isHotColdSimulated: StateFlow<Boolean> = _isHotColdSimulated.asStateFlow()

    private val _simulatedHotColdDbm = MutableStateFlow(-61)
    val simulatedHotColdDbm: StateFlow<Int> = _simulatedHotColdDbm.asStateFlow()

    private val _showHotColdSavePrompt = MutableStateFlow(true)
    val showHotColdSavePrompt: StateFlow<Boolean> = _showHotColdSavePrompt.asStateFlow()

    // My Spots state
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

    private val _selectedBuilding = MutableStateFlow("Main Building")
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
                names.any { it.equals(chosen, ignoreCase = true) } ->
                    names.first { it.equals(chosen, ignoreCase = true) }
                names.isNotEmpty() -> names.first()
                else -> chosen
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = "Main Building"
        )

    val rankedSpots: StateFlow<List<SavedSpotEntity>> = combine(
        spots,
        activeBuilding,
        _rankingActivity
    ) { allSpots, building, activity ->
        repository.rankSpotsForBuilding(allSpots, building, activity)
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
        repository.computeRoomAdvice(allSpots, building, activity)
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
                if (_demoMode.value == DemoMode.LIVE) {
                    _currentSnapshot.value = liveSnapshot
                }
            }
        }

        viewModelScope.launch {
            switchMonitor.switchEvents.collect { event ->
                repository.recordSwitch(event)
            }
        }
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
        _onboardingCompleted.value = true
    }

    fun refreshLiveSnapshot() {
        if (_demoMode.value == DemoMode.LIVE) {
            _currentSnapshot.value = switchMonitor.refreshSnapshot()
        }
    }

    fun selectActivity(activity: ActivityType) {
        _selectedActivity.value = activity
        // Re-evaluate existing result smoothly if user inspects a demo/live result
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

    fun selectDemoMode(mode: DemoMode) {
        probeJob?.cancel()
        openSaveOnNextResult = false
        _demoMode.value = mode

        when (mode) {
            DemoMode.LIVE -> {
                _currentSnapshot.value = switchMonitor.refreshSnapshot()
                _checkState.value = CheckState.Idle
            }
            DemoMode.GOOD_82 -> {
                val snap = demoGoodSnapshot()
                val metrics = ProbeMetrics(48, 9, 0, 10, 9.6)
                _currentSnapshot.value = snap
                _lastMetrics.value = metrics
                _lastCheckLabel.value = "today 9:42 AM"
                _checkState.value = CheckState.Result(
                    ScoringEngine.evaluate(
                        pickedActivity = _selectedActivity.value,
                        metrics = metrics,
                        networkSnapshot = snap,
                        timestampLabel = "today 9:42 AM"
                    )
                )
            }
            DemoMode.POOR_34 -> {
                val snap = demoPoorSnapshot()
                val metrics = ProbeMetrics(420, 160, 2, 10, 11.2)
                _currentSnapshot.value = snap
                _lastMetrics.value = metrics
                _lastCheckLabel.value = ScoringEngine.defaultTimestampLabel()
                _checkState.value = CheckState.Result(
                    ScoringEngine.evaluate(
                        pickedActivity = _selectedActivity.value,
                        metrics = metrics,
                        networkSnapshot = snap
                    )
                )
            }
            DemoMode.NO_INTERNET -> {
                _currentSnapshot.value = demoNoInternetSnapshot()
                _checkState.value = CheckState.NoInternet("Wi-Fi")
            }
            DemoMode.NETWORK_SWITCH -> {
                _currentSnapshot.value = demoMobileSnapshot()
                _checkState.value = CheckState.Switched(
                    fromNet = "Wi-Fi",
                    toNet = "Mobile data",
                    fromIp = "192.168.1.23",
                    toIp = "10.84.17.5",
                    gapSec = 0.4
                )
            }
        }
    }

    fun startCheck(autoOpenSaveAfterCheck: Boolean = false) {
        probeJob?.cancel()
        openSaveOnNextResult = autoOpenSaveAfterCheck

        if (_demoMode.value != DemoMode.LIVE) {
            runDemoCheckAnimation(_demoMode.value)
            return
        }

        val snapshot = switchMonitor.refreshSnapshot()
        _currentSnapshot.value = snapshot

        if (!snapshot.isConnected) {
            openSaveOnNextResult = false
            _checkState.value = CheckState.NoConnection
            return
        }
        if (!snapshot.hasInternet) {
            openSaveOnNextResult = false
            _checkState.value = CheckState.NoInternet(snapshot.transport)
            return
        }

        _checkState.value = CheckState.Checking(progressDots = 1)
        probeJob = viewModelScope.launch {
            when (val outcome = latencyProbe.runProbe { req ->
                _checkState.value = CheckState.Checking(progressDots = req)
            }) {
                is ProbeOutcome.Success -> {
                    val finalSnapshot = switchMonitor.refreshSnapshot()
                    _currentSnapshot.value = finalSnapshot
                    val timestamp = ScoringEngine.defaultTimestampLabel()
                    val evaluation = ScoringEngine.evaluate(
                        pickedActivity = _selectedActivity.value,
                        metrics = outcome.metrics,
                        networkSnapshot = finalSnapshot,
                        timestampLabel = timestamp
                    )
                    _lastMetrics.value = outcome.metrics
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
                    _checkState.value = CheckState.NoInternet(snap.transport)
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

    private fun runDemoCheckAnimation(mode: DemoMode) {
        probeJob = viewModelScope.launch {
            for (step in 1..5) {
                _checkState.value = CheckState.Checking(progressDots = step * 2)
                delay(240L)
            }
            when (mode) {
                DemoMode.GOOD_82 -> {
                    val snap = demoGoodSnapshot()
                    val metrics = ProbeMetrics(48, 9, 0, 10, 9.6)
                    val eval = ScoringEngine.evaluate(
                        pickedActivity = _selectedActivity.value,
                        metrics = metrics,
                        networkSnapshot = snap,
                        timestampLabel = "today 9:42 AM"
                    )
                    _currentSnapshot.value = snap
                    _lastMetrics.value = metrics
                    _lastCheckLabel.value = "today 9:42 AM"
                    _checkState.value = CheckState.Result(eval)
                    if (openSaveOnNextResult) _isSaveSheetVisible.value = true
                }
                DemoMode.POOR_34 -> {
                    val snap = demoPoorSnapshot()
                    val metrics = ProbeMetrics(420, 160, 2, 10, 11.2)
                    val eval = ScoringEngine.evaluate(
                        pickedActivity = _selectedActivity.value,
                        metrics = metrics,
                        networkSnapshot = snap
                    )
                    _currentSnapshot.value = snap
                    _lastMetrics.value = metrics
                    _lastCheckLabel.value = eval.timestampLabel
                    _checkState.value = CheckState.Result(eval)
                }
                DemoMode.NO_INTERNET -> {
                    _currentSnapshot.value = demoNoInternetSnapshot()
                    _checkState.value = CheckState.NoInternet("Wi-Fi")
                }
                DemoMode.NETWORK_SWITCH -> {
                    val nowMs = System.currentTimeMillis()
                    val switchEntity = SwitchLogEntity(
                        fromNetwork = "Wi-Fi",
                        toNetwork = "Mobile data",
                        fromIp = "192.168.1.23",
                        toIp = "10.84.17.5",
                        gapSeconds = 0.4,
                        timeLabel = SimpleDateFormat("h:mm a", Locale.US).format(Date(nowMs)),
                        dayGroup = "TODAY",
                        statusBadge = "Check interrupted",
                        epochMs = nowMs
                    )
                    repository.recordSwitch(switchEntity)
                    _currentSnapshot.value = demoMobileSnapshot()
                    _checkState.value = CheckState.Switched(
                        fromNet = "Wi-Fi",
                        toNet = "Mobile data",
                        fromIp = "192.168.1.23",
                        toIp = "10.84.17.5",
                        gapSec = 0.4
                    )
                }
                DemoMode.LIVE -> Unit
            }
            openSaveOnNextResult = false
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
        }
    }

    // --- Hot & Cold tracker loop (zero data sent, reads every 1.5s) ---

    fun startHotAndCold() {
        hotColdJob?.cancel()
        hotColdTracker.reset()
        _isHotColdSimulated.value = false
        _showHotColdSavePrompt.value = true

        val initialSnap = if (_demoMode.value == DemoMode.LIVE) {
            networkReader.readSnapshot().also { _currentSnapshot.value = it }
        } else {
            _currentSnapshot.value
        }
        val initialDbm = initialSnap.activeSignalDbm ?: -61
        _simulatedHotColdDbm.value = initialDbm
        _hotColdState.value = hotColdTracker.update(initialDbm)

        hotColdJob = viewModelScope.launch {
            while (true) {
                delay(1500L)
                if (!_isHotColdSimulated.value && _demoMode.value == DemoMode.LIVE) {
                    val liveSnap = networkReader.readSnapshot()
                    _currentSnapshot.value = liveSnap
                    liveSnap.activeSignalDbm?.let { dbm ->
                        _hotColdState.value = hotColdTracker.update(dbm)
                    }
                }
            }
        }
    }

    fun stopHotAndCold() {
        hotColdJob?.cancel()
        hotColdJob = null
    }

    fun setSimulatedHotColdDbm(dbm: Int) {
        _isHotColdSimulated.value = true
        _simulatedHotColdDbm.value = dbm
        val updated = hotColdTracker.update(dbm)
        _hotColdState.value = updated
        if (updated.isGoodToSave) {
            _showHotColdSavePrompt.value = true
        }
    }

    fun resetHotColdToLive() {
        _isHotColdSimulated.value = false
        val snap = networkReader.readSnapshot()
        if (_demoMode.value == DemoMode.LIVE) {
            _currentSnapshot.value = snap
        }
        val dbm = snap.activeSignalDbm ?: -68
        _hotColdState.value = hotColdTracker.update(dbm)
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

    private fun demoGoodSnapshot() = NetworkSnapshot(
        transport = NetworkReader.TRANSPORT_WIFI,
        isWifiInUse = true,
        wifiRssiDbm = -58,
        wifiBand = "5 GHz",
        linkSpeedMbps = 433,
        wifiStandard = "Wi-Fi 5",
        hasInternet = true,
        wifiSsid = "Hidden (needs Location)",
        isMobileInUse = false,
        mobileNetworkType = "LTE",
        mobileRsrpDbm = -94,
        ipAddress = "192.168.1.23"
    )

    private fun demoPoorSnapshot() = NetworkSnapshot(
        transport = NetworkReader.TRANSPORT_WIFI,
        isWifiInUse = true,
        wifiRssiDbm = -82,
        wifiBand = "2.4 GHz",
        linkSpeedMbps = 24,
        wifiStandard = "Wi-Fi 4",
        hasInternet = true,
        wifiSsid = "HomeNet-Guest",
        isMobileInUse = false,
        mobileNetworkType = "LTE",
        mobileRsrpDbm = -96,
        ipAddress = "192.168.1.23"
    )

    private fun demoNoInternetSnapshot() = NetworkSnapshot(
        transport = NetworkReader.TRANSPORT_WIFI,
        isWifiInUse = true,
        wifiRssiDbm = -64,
        wifiBand = "5 GHz",
        linkSpeedMbps = 144,
        wifiStandard = "Wi-Fi 5",
        hasInternet = false,
        wifiSsid = "Cafe-Portal",
        isMobileInUse = false,
        mobileNetworkType = "LTE",
        mobileRsrpDbm = -92,
        ipAddress = "192.168.4.88"
    )

    private fun demoMobileSnapshot() = NetworkSnapshot(
        transport = NetworkReader.TRANSPORT_MOBILE,
        isWifiInUse = false,
        wifiRssiDbm = null,
        wifiBand = null,
        linkSpeedMbps = null,
        wifiStandard = null,
        hasInternet = true,
        wifiSsid = NetworkReader.NOT_CONNECTED_LABEL,
        isMobileInUse = true,
        mobileNetworkType = "LTE",
        mobileRsrpDbm = -88,
        ipAddress = "10.84.17.5"
    )

    companion object {
        private const val PREFS_NAME = "konek_prefs"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}
