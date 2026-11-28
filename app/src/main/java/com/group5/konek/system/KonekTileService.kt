package com.group5.konek.system

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.group5.konek.MainActivity
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.network.NetworkReader
import com.group5.konek.ui.LaunchRequests

/**
 * Quick Settings tile. Shows the current connection at a glance (zero data: it only reads
 * system services) and opens Konek with a start-check request when tapped.
 */
class KonekTileService : TileService() {

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) {
            unlockAndRun { openAppAndStartCheck() }
        } else {
            openAppAndStartCheck()
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val snapshot = runCatching { NetworkReader(applicationContext).readSnapshot() }.getOrNull()
        val subtitle = KonekTileText.subtitle(snapshot)
        tile.label = KonekTileText.LABEL
        tile.state = if (KonekTileText.isOnline(snapshot)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitle
        }
        tile.contentDescription = "${KonekTileText.LABEL}, $subtitle. Tap to check your connection."
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openAppAndStartCheck() {
        val launch = Intent(this, MainActivity::class.java).apply {
            putExtra(LaunchRequests.EXTRA_START_CHECK, true)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                REQUEST_CODE_START_CHECK,
                launch,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launch)
        }
    }

    private companion object {
        const val REQUEST_CODE_START_CHECK = 4201
    }
}

/**
 * Pure text rules for the tile, kept separate so they can be unit-tested.
 */
object KonekTileText {
    const val LABEL = "Konek"
    private const val DOT = " · "

    /** Online means a network is in use and Android validated internet on it. */
    fun isOnline(snapshot: NetworkSnapshot?): Boolean =
        snapshot != null && (snapshot.isWifiInUse || snapshot.isMobileInUse) && snapshot.hasInternet

    /**
     * "Wi-Fi · -58 dBm", "Mobile · LTE", "Wi-Fi · No internet", or "Offline".
     */
    fun subtitle(snapshot: NetworkSnapshot?): String {
        if (snapshot == null) return "Offline"
        val base = when {
            snapshot.isWifiInUse -> "Wi-Fi"
            snapshot.isMobileInUse -> "Mobile"
            else -> return "Offline"
        }
        if (!snapshot.hasInternet) return base + DOT + "No internet"
        val detail = if (snapshot.isWifiInUse) {
            snapshot.wifiRssiDbm?.let { "$it dBm" } ?: snapshot.wifiBand
        } else {
            snapshot.mobileNetworkType ?: snapshot.mobileRsrpDbm?.let { "$it dBm" }
        }
        return if (detail.isNullOrBlank()) base else base + DOT + detail
    }
}
