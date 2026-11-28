package com.group5.konek.network

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.telephony.CellIdentityNr
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthGsm
import android.telephony.CellSignalStrengthLte
import android.telephony.CellSignalStrengthNr
import android.telephony.CellSignalStrengthWcdma
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.OfflineReason
import java.net.Inet4Address
import java.net.Inet6Address

/**
 * Reads current Wi-Fi and cellular signal metadata from Android system services without sending
 * any network traffic.
 */
class NetworkReader(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val telephonyManager =
        appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    /**
     * Captures a zero-data [NetworkSnapshot] of the active transport, standby interface, signal
     * strengths, internet capability, SSID, and IPv4 address.
     */
    fun readSnapshot(): NetworkSnapshot {
        val activeNetwork = connectivityManager.activeNetwork
        val activeCaps = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val activeLinkProps = activeNetwork?.let { connectivityManager.getLinkProperties(it) }

        val isWifiInUse = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isMobileInUse =
            !isWifiInUse && activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

        val transport = when {
            isWifiInUse -> TRANSPORT_WIFI
            isMobileInUse -> TRANSPORT_MOBILE
            else -> TRANSPORT_NONE
        }

        val hasInternet = activeCaps != null &&
            activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        val wifiDetails = readWifiDetails(activeCaps, isWifiInUse)
        val mobileDetails = readMobileDetails()
        val ipAddress = extractIpAddress(activeLinkProps) ?: VALUE_UNAVAILABLE

        val isAirplaneModeOn = readAirplaneModeOn()
        val isWifiEnabled = readWifiEnabled()
        val isMobileDataEnabled = readMobileDataEnabled()

        val offlineReason = when {
            isAirplaneModeOn && !isWifiInUse && !isMobileInUse -> OfflineReason.AIRPLANE_MODE
            !isWifiInUse && !isMobileInUse && !isWifiEnabled && !isMobileDataEnabled -> OfflineReason.RADIOS_OFF
            !isWifiInUse && !isMobileInUse -> OfflineReason.NO_SIGNAL
            (isWifiInUse || isMobileInUse) && !hasInternet -> OfflineReason.CAPTIVE_OR_NO_INTERNET
            else -> OfflineReason.NONE
        }

        return NetworkSnapshot(
            transport = transport,
            isWifiInUse = isWifiInUse,
            wifiRssiDbm = wifiDetails.rssiDbm,
            wifiBand = wifiDetails.band,
            linkSpeedMbps = wifiDetails.linkSpeedMbps,
            wifiStandard = wifiDetails.standard,
            hasInternet = hasInternet,
            wifiSsid = wifiDetails.ssid,
            isMobileInUse = isMobileInUse,
            mobileNetworkType = mobileDetails.networkType,
            mobileRsrpDbm = mobileDetails.rsrpDbm,
            ipAddress = ipAddress,
            isWifiEnabled = isWifiEnabled,
            isMobileDataEnabled = isMobileDataEnabled,
            isAirplaneModeOn = isAirplaneModeOn,
            offlineReason = offlineReason
        )
    }

    private fun readAirplaneModeOn(): Boolean =
        runCatching {
            Settings.Global.getInt(
                appContext.contentResolver,
                Settings.Global.AIRPLANE_MODE_ON,
                0
            ) != 0
        }.getOrDefault(false)

    private fun readWifiEnabled(): Boolean =
        runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    private fun readMobileDataEnabled(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val fromTelephony = runCatching { telephonyManager?.isDataEnabled }.getOrNull()
            if (fromTelephony != null) return fromTelephony
        }
        return runCatching {
            Settings.Global.getInt(appContext.contentResolver, "mobile_data", 0) != 0
        }.getOrDefault(false)
    }

    /**
     * True when [Manifest.permission.ACCESS_FINE_LOCATION] is currently granted, allowing Android
     * to expose the connected Wi-Fi SSID.
     */
    fun hasLocationPermission(): Boolean =
        hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)

    /**
     * True when [Manifest.permission.READ_PHONE_STATE] is currently granted, allowing Android to
     * expose the exact cellular network generation (e.g., LTE / 5G).
     */
    fun hasPhonePermission(): Boolean =
        hasPermission(Manifest.permission.READ_PHONE_STATE)

    /**
     * Extracts the best IPv4 address or falls back to a
     * non-link-local IPv6 address from [linkProperties].
     */
    internal fun extractIpAddress(linkProperties: LinkProperties?): String? {
        if (linkProperties == null) return null

        val allAddresses = linkProperties.linkAddresses.mapNotNull { it.address }

        val ipv4 = allAddresses.firstOrNull { addr ->
            addr is Inet4Address && !addr.isLoopbackAddress
        }?.hostAddress
        if (!ipv4.isNullOrBlank()) return ipv4

        return allAddresses.firstOrNull { addr ->
            addr is Inet6Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress
        }?.hostAddress
    }

    @Suppress("DEPRECATION")
    private fun readWifiDetails(
        activeCaps: NetworkCapabilities?,
        isWifiInUse: Boolean
    ): WifiDetails {
        val hasLocationPermission = hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val capsWifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activeCaps?.transportInfo as? WifiInfo
        } else {
            null
        }
        val legacyWifiInfo = try {
            wifiManager?.connectionInfo
        } catch (_: SecurityException) {
            null
        }

        // transportInfo on API 31+ is used for the SSID (it carries it with FLAG_INCLUDE_LOCATION_INFO),
        // falling back to WifiManager when it is redacted or Wi-Fi is in standby.
        val primaryWifiInfo = capsWifiInfo ?: legacyWifiInfo
        val ssidSourceInfo = when {
            capsWifiInfo != null && !isUnknownSsid(capsWifiInfo.ssid) -> capsWifiInfo
            legacyWifiInfo != null -> legacyWifiInfo
            else -> primaryWifiInfo
        }

        // RSSI, frequency and link speed come from WifiManager first. Its WifiInfo is updated on
        // every framework RSSI poll. The copy inside NetworkCapabilities.transportInfo is only
        // re-sent when the signal level (0-4 bars) changes, so its RSSI can stay the same for
        // minutes while the real value moves by several dB (Hot and Cold R4 failure).
        val liveWifiInfo = legacyWifiInfo?.takeIf { it.rssi in -126..-1 } ?: primaryWifiInfo
        val rssi = legacyWifiInfo?.rssi?.takeIf { it in -126..-1 }
            ?: capsWifiInfo?.rssi?.takeIf { it in -126..-1 }
        val isWifiAssociated = isWifiInUse ||
            (primaryWifiInfo != null && primaryWifiInfo.networkId != -1 && rssi != null)

        if (!isWifiAssociated) {
            return WifiDetails(
                rssiDbm = null,
                band = null,
                linkSpeedMbps = null,
                standard = null,
                ssid = if (!hasLocationPermission) HIDDEN_SSID_LABEL else NOT_CONNECTED_LABEL
            )
        }

        val frequency = liveWifiInfo?.frequency ?: -1
        val band = when (frequency) {
            in 2400..2500 -> "2.4 GHz"
            in 4900..5900 -> "5 GHz"
            in 5925..7125 -> "6 GHz"
            else -> null
        }

        val linkSpeed = (liveWifiInfo?.linkSpeed ?: -1)
            .takeIf { it > 0 }

        val standard = readWifiStandard(liveWifiInfo)

        val rawSsid = ssidSourceInfo?.ssid?.removeSurrounding("\"")?.trim()
        val ssid = if (!hasLocationPermission || isUnknownSsid(rawSsid)) {
            HIDDEN_SSID_LABEL
        } else {
            rawSsid!!
        }

        return WifiDetails(
            rssiDbm = rssi,
            band = band,
            linkSpeedMbps = linkSpeed,
            standard = standard,
            ssid = ssid
        )
    }

    private fun readWifiStandard(wifiInfo: WifiInfo?): String? {
        if (wifiInfo == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val standard = wifiInfo.wifiStandard
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            standard == ScanResult.WIFI_STANDARD_11BE
        ) {
            return "Wi-Fi 7"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            standard == ScanResult.WIFI_STANDARD_11AD
        ) {
            return "WiGig"
        }
        return when (standard) {
            ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4"
            ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5"
            ScanResult.WIFI_STANDARD_11AX -> "Wi-Fi 6"
            ScanResult.WIFI_STANDARD_LEGACY -> "Legacy"
            else -> null
        }
    }

    /**
     * TelephonyManager bound to the subscription that carries mobile data. The plain system
     * TelephonyManager answers getSignalStrength() for the default (voice) subscription, which on
     * a dual-SIM phone can be the other SIM. Every screen reads the cellular signal through this,
     * so the Network tab, checks, Test lab rows and Hot and Cold all show the data SIM.
     */
    private fun dataTelephonyManager(): TelephonyManager? {
        val tm = telephonyManager ?: return null
        val subId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            SubscriptionManager.getActiveDataSubscriptionId()
        } else {
            SubscriptionManager.getDefaultDataSubscriptionId()
        }
        if (subId == SubscriptionManager.INVALID_SUBSCRIPTION_ID) return tm
        return runCatching { tm.createForSubscriptionId(subId) }.getOrDefault(tm)
    }

    @SuppressLint("MissingPermission")
    private fun readMobileDetails(): MobileDetails {
        val tm = dataTelephonyManager() ?: return MobileDetails(networkType = null, rsrpDbm = null)

        val networkType = if (hasPermission(Manifest.permission.READ_PHONE_STATE)) {
            try {
                mapCellularNetworkType(tm.dataNetworkType)
            } catch (_: SecurityException) {
                null
            }
        } else {
            null
        }

        val rsrpDbm = readCellularRsrpDbm(tm)
        return MobileDetails(networkType = networkType, rsrpDbm = rsrpDbm)
    }

    private fun mapCellularNetworkType(type: Int): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && type == TelephonyManager.NETWORK_TYPE_NR) {
            return "5G"
        }
        return when (type) {
            TelephonyManager.NETWORK_TYPE_LTE, 19 -> "LTE" // 19 = NETWORK_TYPE_LTE_CA
            TelephonyManager.NETWORK_TYPE_HSPAP -> "HSPA+"
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA,
            TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
            TelephonyManager.NETWORK_TYPE_EDGE -> "EDGE"
            TelephonyManager.NETWORK_TYPE_GPRS -> "GPRS"
            else -> null
        }
    }

    @SuppressLint("MissingPermission")
    private fun readCellularRsrpDbm(tm: TelephonyManager): Int? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val strengths = tm.signalStrength?.cellSignalStrengths.orEmpty()
            val nrRsrp = strengths.filterIsInstance<CellSignalStrengthNr>()
                .firstOrNull()?.ssRsrp?.takeIf { it in -140..-40 }
            if (nrRsrp != null) return nrRsrp

            val lteRsrp = strengths.filterIsInstance<CellSignalStrengthLte>()
                .firstOrNull()?.rsrp?.takeIf { it in -140..-40 }
            if (lteRsrp != null) return lteRsrp

            val legacyDbm = strengths.firstOrNull {
                it is CellSignalStrengthWcdma || it is CellSignalStrengthGsm
            }?.dbm?.takeIf { it in -140..-40 }
            if (legacyDbm != null) return legacyDbm
        }

        if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
            hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        ) {
            val registered = try {
                tm.allCellInfo.orEmpty().filter { it.isRegistered }
            } catch (_: SecurityException) {
                emptyList()
            }
            // allCellInfo lists the serving cells of every SIM. Keep the data SIM's network
            // (matched by MCC+MNC) when it can be told apart.
            val dataOperator = runCatching { tm.networkOperator }.getOrNull().orEmpty()
            val cells = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && dataOperator.isNotBlank()) {
                registered.filter { cellOperator(it) == dataOperator }.ifEmpty { registered }
            } else {
                registered
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val nr = cells.filterIsInstance<CellInfoNr>()
                    .mapNotNull { (it.cellSignalStrength as? CellSignalStrengthNr)?.ssRsrp }
                    .firstOrNull { it in -140..-40 }
                if (nr != null) return nr
            }

            val lte = cells.filterIsInstance<CellInfoLte>()
                .map { it.cellSignalStrength.rsrp }
                .firstOrNull { it in -140..-40 }
            if (lte != null) return lte

            val fallback = cells.mapNotNull { cell ->
                when (cell) {
                    is CellInfoWcdma -> cell.cellSignalStrength.dbm
                    is CellInfoGsm -> cell.cellSignalStrength.dbm
                    else -> null
                }
            }.firstOrNull { it in -140..-40 }
            if (fallback != null) return fallback
        }

        return null
    }

    private fun cellOperator(cell: CellInfo): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val identity = when (cell) {
            is CellInfoLte -> cell.cellIdentity.mobileNetworkOperator
            is CellInfoWcdma -> cell.cellIdentity.mobileNetworkOperator
            is CellInfoGsm -> cell.cellIdentity.mobileNetworkOperator
            else -> null
        }
        if (identity != null) return identity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && cell is CellInfoNr) {
            val nr = cell.cellIdentity as? CellIdentityNr ?: return null
            val mcc = nr.mccString ?: return null
            val mnc = nr.mncString ?: return null
            return mcc + mnc
        }
        return null
    }

    private fun isUnknownSsid(ssid: String?): Boolean {
        val cleaned = ssid?.removeSurrounding("\"")?.trim()
        return cleaned.isNullOrBlank() ||
            cleaned.equals("<unknown ssid>", ignoreCase = true) ||
            cleaned.equals("unknown ssid", ignoreCase = true)
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) ==
            PackageManager.PERMISSION_GRANTED

    private data class WifiDetails(
        val rssiDbm: Int?,
        val band: String?,
        val linkSpeedMbps: Int?,
        val standard: String?,
        val ssid: String
    )

    private data class MobileDetails(
        val networkType: String?,
        val rsrpDbm: Int?
    )

    companion object {
        const val TRANSPORT_WIFI = "Wi-Fi"
        const val TRANSPORT_MOBILE = "Mobile data"
        const val TRANSPORT_NONE = "No connection"
        const val HIDDEN_SSID_LABEL = "Hidden (needs Location)"
        const val NOT_CONNECTED_LABEL = "Not connected"
        const val VALUE_UNAVAILABLE = "Unavailable"
    }
}
