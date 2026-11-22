package com.group5.konek.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.domain.ProbeMetrics
import com.group5.konek.ui.components.KonekStaggeredItem
import com.group5.konek.ui.components.konekPressScale
import com.group5.konek.ui.theme.KonekActiveNavOrange
import com.group5.konek.ui.theme.KonekBackground
import com.group5.konek.ui.theme.KonekBorder
import com.group5.konek.ui.theme.KonekFairAmber
import com.group5.konek.ui.theme.KonekFairPillBg
import com.group5.konek.ui.theme.KonekGoodGreen
import com.group5.konek.ui.theme.KonekGoodPillBg
import com.group5.konek.ui.theme.KonekNavy
import com.group5.konek.ui.theme.KonekPoorCoral
import com.group5.konek.ui.theme.KonekPoorPillBg
import com.group5.konek.ui.theme.KonekPrimaryOrange
import com.group5.konek.ui.theme.KonekSoftWarmChip
import com.group5.konek.ui.theme.KonekSurface
import com.group5.konek.ui.theme.KonekTextMuted
import com.group5.konek.ui.theme.tabular
import java.util.Locale

/**
 * Technical radio & quality summary screen displaying live Wi-Fi parameters, cellular state,
 * one-tap permission grant chips, metrics from the latest check, IPv4 address, Switch Log link,
 * and a MyDyson-inspired App & Data utility card.
 */
@Composable
fun DetailsScreen(
    snapshot: NetworkSnapshot,
    hasLocationPermission: Boolean,
    hasPhonePermission: Boolean,
    lastMetrics: ProbeMetrics?,
    lastCheckLabel: String?,
    todaySwitchCount: Int,
    onPermissionsUpdated: () -> Unit,
    onRunCheck: () -> Unit,
    onOpenSwitchLog: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onClearAllSpots: () -> Unit,
    onClearAllSwitchLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var showClearSpotsConfirm by remember { mutableStateOf(false) }
    var showClearLogsConfirm by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onPermissionsUpdated()
    }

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
                text = "Last check: ${lastCheckLabel ?: "No checks yet"}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    color = KonekTextMuted
                ).tabular()
            )
        }

        // Card 1: Wi-Fi
        KonekStaggeredItem(index = 0) {
            Surface(
                shape = RoundedCornerShape(16.dp),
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

                DetailSignalRow(
                    label = "Signal (RSSI)",
                    dbm = snapshot.wifiRssiDbm,
                    isCellular = false
                )
                DetailDivider()
                DetailKeyValueRow(
                    label = "Band",
                    value = snapshot.wifiBand ?: "N/A",
                    isTabular = true
                )
                DetailDivider()
                DetailKeyValueRow(
                    label = "Link speed",
                    value = snapshot.linkSpeedMbps?.let { "$it Mbps" } ?: "N/A",
                    isTabular = true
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
                DetailRowWithOptionalPermission(
                    label = "Wi-Fi name",
                    value = snapshot.wifiSsid.ifBlank { "Hidden (needs Location)" },
                    needsPermission = !hasLocationPermission,
                    onGrantClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
                    }
                )
            }
        }
        }

        // Card 2: Mobile data
        KonekStaggeredItem(index = 1) {
            Surface(
                shape = RoundedCornerShape(16.dp),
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

                DetailRowWithOptionalPermission(
                    label = "Network type",
                    value = snapshot.mobileNetworkType ?: if (!hasPhonePermission) "Needs Phone permission" else "N/A",
                    needsPermission = !hasPhonePermission,
                    onGrantClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        permissionLauncher.launch(arrayOf(Manifest.permission.READ_PHONE_STATE))
                    }
                )
                DetailDivider()
                DetailSignalRow(
                    label = "Signal (RSRP)",
                    dbm = snapshot.mobileRsrpDbm,
                    isCellular = true
                )
            }
        }
        }

        // Card 3: Quality from the last check
        KonekStaggeredItem(index = 2) {
            Surface(
                shape = RoundedCornerShape(16.dp),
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
                if (lastMetrics != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LastCheckMiniStat(
                            label = "Latency",
                            value = "${lastMetrics.latencyMs} ms",
                            modifier = Modifier.weight(1f)
                        )
                        LastCheckMiniStat(
                            label = "Jitter",
                            value = "${lastMetrics.jitterMs} ms",
                            modifier = Modifier.weight(1f)
                        )
                        LastCheckMiniStat(
                            label = "Failed",
                            value = "${lastMetrics.failedCount} of ${lastMetrics.totalRequests}",
                            modifier = Modifier.weight(1f)
                        )
                        LastCheckMiniStat(
                            label = "Data used",
                            value = String.format(Locale.US, "%.1f KB", lastMetrics.dataUsedKb),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KonekSoftWarmChip,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No checks yet",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KonekNavy
                                    )
                                )
                                Text(
                                    text = "Run a 5-second test to measure latency, jitter, and data.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.sp,
                                        color = KonekTextMuted
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onRunCheck()
                                },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KonekPrimaryOrange,
                                    contentColor = KonekNavy
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.konekPressScale(0.95f)
                            ) {
                                Text(
                                    text = "Run a check",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KonekNavy
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // Card 4: IP address + Switch Log link
        KonekStaggeredItem(index = 3) {
            Surface(
                shape = RoundedCornerShape(16.dp),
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
                        ).tabular()
                    )
                }

                HorizontalDivider(color = KonekBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenSwitchLog()
                        }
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
                            ).tabular()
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

        // Card 5: MyDyson-inspired App & Data utility settings card
        KonekStaggeredItem(index = 4) {
            Surface(
                shape = RoundedCornerShape(16.dp),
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
                    text = "App & Data",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))

                val bothGranted = hasLocationPermission && hasPhonePermission
                UtilityActionRow(
                    icon = Icons.Rounded.Security,
                    title = "Optional permissions",
                    subtitle = if (bothGranted) {
                        "Phone & Location granted"
                    } else {
                        "Tap to allow Wi-Fi name and LTE/5G detection"
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_PHONE_STATE,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    }
                )
                DetailDivider()
                UtilityActionRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = "Replay onboarding",
                    subtitle = "Meet Koni and review how Konek works",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReplayOnboarding()
                    }
                )
                DetailDivider()
                UtilityActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Clear saved spots",
                    subtitle = "Remove all saved building spots from this phone",
                    isDestructive = true,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showClearSpotsConfirm = true
                    }
                )
                DetailDivider()
                UtilityActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Clear switch log",
                    subtitle = "Delete all recorded Wi-Fi and mobile handoffs",
                    isDestructive = true,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showClearLogsConfirm = true
                    }
                )
            }
        }
        }

        Text(
            text = "Konek v1.0 · Everything stays on your phone",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )
    }

    if (showClearSpotsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearSpotsConfirm = false },
            containerColor = KonekSurface,
            title = {
                Text(
                    text = "Clear all saved spots?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "This removes every saved spot and building comparison stored on your phone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showClearSpotsConfirm = false
                        onClearAllSpots()
                    }
                ) {
                    Text("Clear spots", color = KonekPoorCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearSpotsConfirm = false }) {
                    Text("Cancel", color = KonekNavy, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showClearLogsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearLogsConfirm = false },
            containerColor = KonekSurface,
            title = {
                Text(
                    text = "Clear switch log?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "This deletes all recorded Wi-Fi and mobile data switch events from your phone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showClearLogsConfirm = false
                        onClearAllSwitchLogs()
                    }
                ) {
                    Text("Clear log", color = KonekPoorCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearLogsConfirm = false }) {
                    Text("Cancel", color = KonekNavy, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun TransportCardHeader(
    icon: ImageVector,
    title: String,
    isInUse: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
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
private fun DetailSignalRow(
    label: String,
    dbm: Int?,
    isCellular: Boolean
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (dbm != null) {
                val (qualityText, pillBg, pillFg) = classifySignalQuality(dbm, isCellular)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(pillBg)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = qualityText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = pillFg
                        )
                    )
                }
            }
            Text(
                text = dbm?.let { formatDbm(it) } ?: "N/A",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekNavy
                ).tabular()
            )
        }
    }
}

private fun classifySignalQuality(
    dbm: Int,
    isCellular: Boolean
): Triple<String, Color, Color> {
    return if (!isCellular) {
        when {
            dbm >= -60 -> Triple("Excellent", KonekGoodPillBg, KonekGoodGreen)
            dbm >= -67 -> Triple("Good", KonekGoodPillBg, KonekGoodGreen)
            dbm >= -78 -> Triple("Fair", KonekFairPillBg, KonekFairAmber)
            else -> Triple("Weak", KonekPoorPillBg, KonekPoorCoral)
        }
    } else {
        when {
            dbm >= -80 -> Triple("Excellent", KonekGoodPillBg, KonekGoodGreen)
            dbm >= -90 -> Triple("Good", KonekGoodPillBg, KonekGoodGreen)
            dbm >= -102 -> Triple("Fair", KonekFairPillBg, KonekFairAmber)
            else -> Triple("Weak", KonekPoorPillBg, KonekPoorCoral)
        }
    }
}

@Composable
private fun DetailKeyValueRow(
    label: String,
    value: String,
    isTabular: Boolean = false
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
        val valueStyle = MaterialTheme.typography.titleMedium.copy(
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = KonekNavy
        )
        Text(
            text = value,
            style = if (isTabular) valueStyle.tabular() else valueStyle
        )
    }
}

@Composable
private fun DetailRowWithOptionalPermission(
    label: String,
    value: String,
    needsPermission: Boolean,
    onGrantClick: () -> Unit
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
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (needsPermission) {
                Surface(
                    onClick = onGrantClick,
                    shape = RoundedCornerShape(10.dp),
                    color = KonekSoftWarmChip,
                    border = BorderStroke(1.dp, KonekPrimaryOrange),
                    modifier = Modifier.konekPressScale(0.95f)
                ) {
                    Text(
                        text = "Grant permission",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekActiveNavOrange
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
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
    }
}

@Composable
private fun UtilityActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isDestructive) KonekPoorPillBg else KonekSoftWarmChip),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDestructive) KonekPoorCoral else KonekNavy,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDestructive) KonekPoorCoral else KonekNavy
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    color = KonekTextMuted
                )
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = KonekTextMuted,
            modifier = Modifier.size(20.dp)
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
                ).tabular(),
                maxLines = 1
            )
        }
    }
}
