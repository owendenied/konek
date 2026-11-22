package com.group5.konek.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.SystemClock
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.SwitchLogEntity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Observes default network transitions via [ConnectivityManager.NetworkCallback] to detect
 * vertical handoffs (`Wi-Fi <-> Mobile data`), capture IPv4 transitions and gap timing, and signal
 * active [LatencyProbe] runs to abort immediately on handoff.
 */
class NetworkSwitchMonitor(
    context: Context,
    private val networkReader: NetworkReader
) {

    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val lock = Any()
    private var isRegistered = false
    private var hasBaseline = false
    private var isProbeActive = false

    private var currentNetwork: Network? = null
    private var currentTransport: String? = null
    private var currentIp: String = NetworkReader.VALUE_UNAVAILABLE

    private var lostTransport: String? = null
    private var lostIp: String? = null
    private var lostElapsedMs: Long = 0L

    private var pendingNetwork: Network? = null
    private var pendingAvailElapsedMs: Long = 0L
    private val cachedCaps = mutableMapOf<Network, NetworkCapabilities>()
    private val cachedLinkProps = mutableMapOf<Network, LinkProperties>()

    private val _activeSnapshot = MutableStateFlow(networkReader.readSnapshot())
    val activeSnapshot: StateFlow<NetworkSnapshot> = _activeSnapshot.asStateFlow()

    private val _latestSwitch = MutableStateFlow<SwitchLogEntity?>(null)
    val latestSwitch: StateFlow<SwitchLogEntity?> = _latestSwitch.asStateFlow()

    private val _switchEvents = MutableSharedFlow<SwitchLogEntity>(extraBufferCapacity = 16)
    val switchEvents: SharedFlow<SwitchLogEntity> = _switchEvents.asSharedFlow()

    private val _probeInterrupt = MutableStateFlow<SwitchLogEntity?>(null)
    val probeInterrupt: StateFlow<SwitchLogEntity?> = _probeInterrupt.asStateFlow()

    private val networkCallback = createCallback()

    /**
     * Registers the default-network callback if not already registered and seeds the baseline state.
     */
    fun start() {
        synchronized(lock) {
            if (isRegistered) return
            seedBaselineFromActiveNetwork()
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
            isRegistered = true
        }
    }

    /**
     * Unregisters the default-network callback.
     */
    fun stop() {
        synchronized(lock) {
            if (!isRegistered) return
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback)
            } catch (_: IllegalArgumentException) {
                // Already unregistered by system.
            }
            isRegistered = false
        }
    }

    /**
     * Marks a latency probe session as active and clears any stale interrupt signal.
     */
    fun beginProbeSession() {
        synchronized(lock) {
            isProbeActive = true
            _probeInterrupt.value = null
        }
    }

    /**
     * Marks a latency probe session as finished.
     */
    fun endProbeSession() {
        synchronized(lock) {
            isProbeActive = false
        }
    }

    /**
     * Re-reads the current [NetworkSnapshot] and updates [activeSnapshot].
     */
    fun refreshSnapshot(): NetworkSnapshot {
        val snapshot = networkReader.readSnapshot()
        _activeSnapshot.value = snapshot
        return snapshot
    }

    private fun seedBaselineFromActiveNetwork() {
        val snapshot = networkReader.readSnapshot()
        _activeSnapshot.value = snapshot
        val activeNetwork = connectivityManager.activeNetwork
        if (activeNetwork != null && (snapshot.isWifiInUse || snapshot.isMobileInUse)) {
            hasBaseline = true
            currentNetwork = activeNetwork
            currentTransport = snapshot.transport
            currentIp = snapshot.ipAddress
        }
    }

    private fun createCallback(): ConnectivityManager.NetworkCallback {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val nowElapsed = SystemClock.elapsedRealtime()
                val caps = connectivityManager.getNetworkCapabilities(network)
                val lp = connectivityManager.getLinkProperties(network)
                synchronized(lock) {
                    if (caps != null) cachedCaps[network] = caps
                    if (lp != null) cachedLinkProps[network] = lp
                    if (network != currentNetwork) {
                        pendingNetwork = network
                        pendingAvailElapsedMs = nowElapsed
                    }
                    tryCommitLocked(network, nowElapsed)
                }
                refreshSnapshot()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val nowElapsed = SystemClock.elapsedRealtime()
                synchronized(lock) {
                    cachedCaps[network] = networkCapabilities
                    val availMs = if (pendingNetwork == network) pendingAvailElapsedMs else nowElapsed
                    tryCommitLocked(network, availMs)
                }
                refreshSnapshot()
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                val nowElapsed = SystemClock.elapsedRealtime()
                synchronized(lock) {
                    cachedLinkProps[network] = linkProperties
                    val availMs = if (pendingNetwork == network) pendingAvailElapsedMs else nowElapsed
                    tryCommitLocked(network, availMs)
                }
                refreshSnapshot()
            }

            override fun onLost(network: Network) {
                val nowElapsed = SystemClock.elapsedRealtime()
                synchronized(lock) {
                    cachedCaps.remove(network)
                    cachedLinkProps.remove(network)
                    if (pendingNetwork == network) {
                        pendingNetwork = null
                    }
                    if (network == currentNetwork) {
                        lostTransport = currentTransport
                        lostIp = currentIp
                        lostElapsedMs = nowElapsed
                        currentNetwork = null
                    }
                }
                refreshSnapshot()
            }
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) = callback.onAvailable(network)

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) = callback.onCapabilitiesChanged(network, networkCapabilities)

                override fun onLinkPropertiesChanged(
                    network: Network,
                    linkProperties: LinkProperties
                ) = callback.onLinkPropertiesChanged(network, linkProperties)

                override fun onLost(network: Network) = callback.onLost(network)
            }
        } else {
            callback
        }
    }

    private fun tryCommitLocked(network: Network, availElapsedMs: Long) {
        val caps = cachedCaps[network] ?: connectivityManager.getNetworkCapabilities(network) ?: return
        val newTransport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkReader.TRANSPORT_WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkReader.TRANSPORT_MOBILE
            else -> return
        }

        val lp = cachedLinkProps[network] ?: connectivityManager.getLinkProperties(network)
        val extractedIp = networkReader.extractIpAddress(lp)

        // Wait for LinkProperties IP assignment unless the network is already validated, avoiding
        // emitting "Unavailable" while DHCP/464XLAT finishes a few milliseconds later.
        val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        if (extractedIp == null && !isValidated) {
            return
        }

        val resolvedIp = extractedIp ?: NetworkReader.VALUE_UNAVAILABLE

        if (!hasBaseline) {
            hasBaseline = true
            currentNetwork = network
            currentTransport = newTransport
            currentIp = resolvedIp
            pendingNetwork = null
            return
        }

        if (network == currentNetwork) {
            currentTransport = newTransport
            if (extractedIp != null) currentIp = extractedIp
            return
        }

        val previousTransport = lostTransport ?: currentTransport
        val previousIp = lostIp ?: currentIp

        // Same-transport reconnect (e.g., Wi-Fi AP roam or Wi-Fi off -> Wi-Fi on) is not a vertical handoff.
        if (previousTransport == null || previousTransport == newTransport) {
            currentNetwork = network
            currentTransport = newTransport
            currentIp = resolvedIp
            lostTransport = null
            lostIp = null
            pendingNetwork = null
            return
        }

        val gapSeconds = if (lostTransport != null) {
            val gapMs = (availElapsedMs - lostElapsedMs).coerceAtLeast(0L)
            ((gapMs / 100.0).roundToInt() / 10.0)
        } else {
            0.0
        }

        val statusBadge = when {
            isProbeActive -> BADGE_CHECK_INTERRUPTED
            gapSeconds == 0.0 -> BADGE_SEAMLESS
            else -> null
        }

        val nowMs = System.currentTimeMillis()
        val entity = SwitchLogEntity(
            fromNetwork = previousTransport,
            toNetwork = newTransport,
            fromIp = previousIp,
            toIp = resolvedIp,
            gapSeconds = gapSeconds,
            timeLabel = formatTimeLabel(nowMs),
            dayGroup = DAY_GROUP_TODAY,
            statusBadge = statusBadge,
            epochMs = nowMs
        )

        currentNetwork = network
        currentTransport = newTransport
        currentIp = resolvedIp
        lostTransport = null
        lostIp = null
        pendingNetwork = null

        _latestSwitch.value = entity
        _switchEvents.tryEmit(entity)
        if (isProbeActive) {
            _probeInterrupt.value = entity
        }
    }

    private fun formatTimeLabel(epochMs: Long): String =
        SimpleDateFormat("h:mm a", Locale.US).format(Date(epochMs))

    companion object {
        const val BADGE_CHECK_INTERRUPTED = "Check interrupted"
        const val BADGE_SEAMLESS = "Seamless"
        const val DAY_GROUP_TODAY = "TODAY"
    }
}
