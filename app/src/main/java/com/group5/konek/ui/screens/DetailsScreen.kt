package com.group5.konek.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.ui.theme.KonekBackground
import com.group5.konek.ui.theme.KonekBorder
import com.group5.konek.ui.theme.KonekGoodGreen
import com.group5.konek.ui.theme.KonekGoodPillBg
import com.group5.konek.ui.theme.KonekNavy
import com.group5.konek.ui.theme.KonekSoftWarmChip
import com.group5.konek.ui.theme.KonekSurface
import com.group5.konek.ui.theme.KonekTextMuted
import java.util.Locale

/**
 * Technical radio & quality summary screen displaying Wi-Fi parameters, cellular standby/active state,
 * metrics from the latest check, IPv4 address, and link to the Switch Log.
 */
@Composable
fun DetailsScreen(
    snapshot: NetworkSnapshot,
    lastMetrics: ProbeMetrics?,
    lastCheckLabel: String?,
    todaySwitchCount: Int,
    onOpenSwitchLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KonekBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Screen title + last check timestamp
        Column {
            Text(
                text = "Connection Details",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Last check: ${lastCheckLabel ?: "Not checked yet"}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    color = KonekTextMuted
                )
            )
        }

        // Card 1: Wi-Fi
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                TransportCardHeader(
                    icon = Icons.Rounded.Wifi,
                    title = "Wi-Fi",
                    isInUse = snapshot.isWifiInUse
                )
                Spacer(modifier = Modifier.height(10.dp))

                DetailKeyValueRow(
                    label = "Signal (RSSI)",
                    value = snapshot.wifiRssiDbm?.let { formatDbm(it) } ?: "N/A"
                )
                DetailDivider()
                DetailKeyValueRow(
                    label = "Band",
                    value = snapshot.wifiBand ?: "N/A"
                )
                DetailDivider()
                DetailKeyValueRow(
                    label = "Link speed",
                    value = snapshot.linkSpeedMbps?.let { "$it Mbps" } ?: "N/A"
                )
                DetailDivider()
                DetailKeyValueRow(
                    label = "Wi-Fi standard",
                    value = snapshot.wifiStandard ?: "N/A"
                )
                DetailDivider()
                DetailKeyValueRow(
                    label = "Internet access",
                    value = when {
                        snapshot.isWifiInUse && snapshot.hasInternet -> "Yes"
                        snapshot.isWifiInUse && !snapshot.hasInternet -> "No"
                        else -> "No"
                    }
                )
                DetailDivider()
                DetailKeyValueRow(
                    label = "Wi-Fi name",
                    value = snapshot.wifiSsid.ifBlank { "Hidden (needs Location)" }
                )
            }
        }

        // Card 2: Mobile data
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                TransportCardHeader(
                    icon = Icons.Rounded.Smartphone,
                    title = "Mobile data",
                    isInUse = snapshot.isMobileInUse
                )
                Spacer(modifier = Modifier.height(10.dp))

                DetailKeyValueRow(
                    label = "Network type",
                    value = snapshot.mobileNetworkType ?: "N/A"
                )
                DetailDivider()
                DetailKeyValueRow(
                    label = "Signal (RSRP)",
                    value = snapshot.mobileRsrpDbm?.let { formatDbm(it) } ?: "N/A"
                )
            }
        }

        // Card 3: Quality from the last check
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Quality from the last check",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LastCheckMiniStat(
                        label = "Latency",
                        value = lastMetrics?.let { "${it.latencyMs} ms" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    LastCheckMiniStat(
                        label = "Jitter",
                        value = lastMetrics?.let { "${it.jitterMs} ms" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    LastCheckMiniStat(
                        label = "Failed",
                        value = lastMetrics?.let { "${it.failedCount} of ${it.totalRequests}" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    LastCheckMiniStat(
                        label = "Data used",
                        value = lastMetrics?.let {
                            String.format(Locale.US, "%.1f KB", it.dataUsedKb)
                        } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Card 4: IP address + Switch Log link
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "IP address",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = KonekTextMuted
                        )
                    )
                    Text(
                        text = snapshot.ipAddress.ifBlank { "Unavailable" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        )
                    )
                }

                HorizontalDivider(color = KonekBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSwitchLog() }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Switch Log",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = KonekNavy
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val plural = if (todaySwitchCount == 1) "switch" else "switches"
                        Text(
                            text = "$todaySwitchCount $plural today",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                color = KonekTextMuted
                            )
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open Switch Log",
                        tint = KonekNavy,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TransportCardHeader(
    icon: ImageVector,
    title: String,
    isInUse: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = KonekNavy,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (isInUse) KonekGoodPillBg else KonekSoftWarmChip)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (isInUse) "In use" else "Standby",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isInUse) KonekGoodGreen else KonekTextMuted
                )
            )
        }
    }
}

@Composable
private fun DetailKeyValueRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                color = KonekTextMuted
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = KonekNavy
            )
        )
    }
}

@Composable
private fun DetailDivider() {
    HorizontalDivider(color = KonekBorder.copy(alpha = 0.7f), thickness = 1.dp)
}

@Composable
private fun LastCheckMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = KonekSoftWarmChip,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    color = KonekTextMuted
                ),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KonekNavy
                ),
                maxLines = 1
            )
        }
    }
}
