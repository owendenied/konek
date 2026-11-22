package com.group5.konek.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group5.konek.domain.ActivityType
import com.group5.konek.domain.CheckEvaluation
import com.group5.konek.domain.ConnectionGrade
import com.group5.konek.domain.NetworkSnapshot
import com.group5.konek.ui.CheckState
import com.group5.konek.ui.DemoMode
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMiniBadge
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.theme.KonekActiveNavOrange
import com.group5.konek.ui.theme.KonekBackground
import com.group5.konek.ui.theme.KonekBorder
import com.group5.konek.ui.theme.KonekCircleWarmBg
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
import com.group5.konek.ui.theme.KonekTrackGrey
import com.group5.konek.ui.theme.KonekYourPickRowBg
import com.group5.konek.ui.theme.KonekYourPickText

/**
 * Primary Check screen rendering the complete finite state machine:
 * Idle (activity picker), Checking (5-dot probe), Result (gauge + 5 activities + metrics),
 * NoInternet / NoConnection, Switched (vertical handoff), and Save Spot ModalBottomSheet.
 */
@Composable
fun CheckScreen(
    checkState: CheckState,
    snapshot: NetworkSnapshot,
    selectedActivity: ActivityType,
    demoMode: DemoMode,
    isSaveSheetVisible: Boolean,
    existingBuildings: List<String>,
    defaultBuilding: String,
    onSelectActivity: (ActivityType) -> Unit,
    onSelectDemoMode: (DemoMode) -> Unit,
    onStartCheck: () -> Unit,
    onCancelCheck: () -> Unit,
    onBackToIdle: () -> Unit,
    onOpenSaveSheet: () -> Unit,
    onDismissSaveSheet: () -> Unit,
    onSaveSpot: (buildingName: String, spotName: String) -> Unit,
    onOpenHotAndCold: () -> Unit,
    onViewSwitchLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KonekBackground)
    ) {
        when (checkState) {
            is CheckState.Idle -> {
                CheckIdleContent(
                    snapshot = snapshot,
                    selectedActivity = selectedActivity,
                    demoMode = demoMode,
                    onSelectActivity = onSelectActivity,
                    onSelectDemoMode = onSelectDemoMode,
                    onStartCheck = onStartCheck
                )
            }

            is CheckState.Checking -> {
                CheckProgressContent(
                    snapshot = snapshot,
                    selectedActivity = selectedActivity,
                    progressDots = checkState.progressDots,
                    onCancelCheck = onCancelCheck
                )
            }

            is CheckState.Result -> {
                CheckResultContent(
                    evaluation = checkState.evaluation,
                    demoMode = demoMode,
                    onBack = onBackToIdle,
                    onResetToLive = { onSelectDemoMode(DemoMode.LIVE) },
                    onOpenSaveSheet = onOpenSaveSheet,
                    onOpenHotAndCold = onOpenHotAndCold,
                    onCheckAgain = onStartCheck
                )

                if (isSaveSheetVisible) {
                    SaveSpotBottomSheet(
                        evaluation = checkState.evaluation,
                        existingBuildings = existingBuildings,
                        defaultBuilding = defaultBuilding,
                        onDismiss = onDismissSaveSheet,
                        onSave = onSaveSpot
                    )
                }
            }

            is CheckState.NoInternet -> {
                CheckNoInternetContent(
                    snapshot = snapshot,
                    transport = checkState.transport,
                    isNoConnection = false,
                    demoMode = demoMode,
                    onResetToLive = { onSelectDemoMode(DemoMode.LIVE) },
                    onCheckAgain = onStartCheck
                )
            }

            is CheckState.NoConnection -> {
                CheckNoInternetContent(
                    snapshot = snapshot,
                    transport = "No connection",
                    isNoConnection = true,
                    demoMode = demoMode,
                    onResetToLive = { onSelectDemoMode(DemoMode.LIVE) },
                    onCheckAgain = onStartCheck
                )
            }

            is CheckState.Switched -> {
                CheckSwitchedContent(
                    snapshot = snapshot,
                    state = checkState,
                    demoMode = demoMode,
                    onResetToLive = { onSelectDemoMode(DemoMode.LIVE) },
                    onCheckAgain = onStartCheck,
                    onViewSwitchLog = onViewSwitchLog
                )
            }

            is CheckState.Error -> {
                CheckErrorContent(
                    snapshot = snapshot,
                    message = checkState.message,
                    onCheckAgain = onStartCheck,
                    onBack = onBackToIdle
                )
            }
        }
    }
}

@Composable
private fun KonekBrandHeader(
    snapshot: NetworkSnapshot,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KoniMiniBadge(size = 34.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Konek",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
        }
        NetworkStatusPill(snapshot = snapshot)
    }
}

@Composable
private fun NetworkStatusPill(
    snapshot: NetworkSnapshot,
    textOverride: String? = null
) {
    val icon = when {
        !snapshot.isConnected || !snapshot.hasInternet -> Icons.Rounded.WifiOff
        snapshot.isMobileInUse -> Icons.Rounded.Smartphone
        else -> Icons.Rounded.Wifi
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = KonekSurface,
        border = BorderStroke(1.dp, KonekBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KonekNavy,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = textOverride ?: snapshot.statusPillText(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KonekNavy
                )
            )
        }
    }
}

@Composable
private fun DemoScenarioBar(
    selectedMode: DemoMode,
    onSelectDemoMode: (DemoMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "DEMO",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                color = KonekTextMuted
            ),
            modifier = Modifier.padding(end = 2.dp)
        )
        DemoMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            Surface(
                onClick = { onSelectDemoMode(mode) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) KonekNavy else KonekSoftWarmChip,
                border = BorderStroke(1.dp, if (selected) KonekNavy else KonekBorder)
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) KonekSurface else KonekTextMuted
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveDemoResetPill(
    demoMode: DemoMode,
    onResetToLive: () -> Unit
) {
    if (demoMode != DemoMode.LIVE) {
        Surface(
            onClick = onResetToLive,
            shape = RoundedCornerShape(14.dp),
            color = KonekSoftWarmChip,
            border = BorderStroke(1.dp, KonekBorder)
        ) {
            Text(
                text = "Demo: ${demoMode.label}  •  Switch to Live",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    color = KonekActiveNavOrange
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckIdleContent(
    snapshot: NetworkSnapshot,
    selectedActivity: ActivityType,
    demoMode: DemoMode,
    onSelectActivity: (ActivityType) -> Unit,
    onSelectDemoMode: (DemoMode) -> Unit,
    onStartCheck: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(snapshot = snapshot)

        Spacer(modifier = Modifier.height(10.dp))

        DemoScenarioBar(
            selectedMode = demoMode,
            onSelectDemoMode = onSelectDemoMode
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Speech bubble pill
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder)
        ) {
            Text(
                text = "Hi! Tara, check natin?",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekNavy
                ),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        KoniAvatar(
            mood = KoniMood.WAVE,
            size = 176.dp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "What do you want to do?",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = KonekNavy
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActivityType.entries.forEach { activity ->
                val isSelected = activity == selectedActivity
                Surface(
                    onClick = { onSelectActivity(activity) },
                    shape = RoundedCornerShape(24.dp),
                    color = if (isSelected) KonekNavy else KonekSurface,
                    border = if (isSelected) null else BorderStroke(1.dp, KonekBorder)
                ) {
                    Text(
                        text = activity.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) KonekSurface else KonekNavy
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Large circular orange Check button
        Surface(
            onClick = onStartCheck,
            shape = CircleShape,
            color = KonekPrimaryOrange,
            modifier = Modifier
                .size(164.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = KonekPrimaryOrange.copy(alpha = 0.35f),
                    spotColor = KonekPrimaryOrange.copy(alpha = 0.35f)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Check",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = KonekNavy
                    )
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = selectedActivity.buttonSubtext,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = KonekNavy
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "About 5 seconds, uses less than 20 KB",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun CheckProgressContent(
    snapshot: NetworkSnapshot,
    selectedActivity: ActivityType,
    progressDots: Int,
    onCancelCheck: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "checkingDots")
    val pulsePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dotWave"
    )
    val litCount = ((progressDots + 1) / 2).coerceIn(1, 5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(snapshot = snapshot)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KoniAvatar(
                mood = KoniMood.CHECKING,
                size = 196.dp
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 5 animated progress dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (index in 0 until 5) {
                    val isProgressFilled = index < litCount
                    val isPulseHighlight = kotlin.math.abs(pulsePhase - index) < 1.1f
                    val dotColor = when {
                        isProgressFilled -> KonekPrimaryOrange
                        isPulseHighlight -> Color(0xFFF4C5AA)
                        else -> Color(0xFFE0D7CA)
                    }
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "Checking your connection",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Sending tiny test requests.\nKonting hintay lang.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 23.sp,
                    color = KonekTextMuted
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder)
            ) {
                Text(
                    text = "For: ${selectedActivity.label}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            OutlinedButton(
                onClick = onCancelCheck,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, KonekBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = KonekSurface,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .width(180.dp)
                    .height(50.dp)
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    )
                )
            }
        }
    }
}

@Composable
private fun CheckResultContent(
    evaluation: CheckEvaluation,
    demoMode: DemoMode,
    onBack: () -> Unit,
    onResetToLive: () -> Unit,
    onOpenSaveSheet: () -> Unit,
    onOpenHotAndCold: () -> Unit,
    onCheckAgain: () -> Unit
) {
    val isPoor = evaluation.overallGrade == ConnectionGrade.POOR
    val (bannerBg, bannerText) = when (evaluation.pickedGrade) {
        ConnectionGrade.GOOD -> KonekGoodPillBg to KonekGoodGreen
        ConnectionGrade.FAIR -> KonekFairPillBg to KonekFairAmber
        ConnectionGrade.POOR -> KonekPoorPillBg to KonekPoorCoral
    }
    val koniMood = when (evaluation.overallGrade) {
        ConnectionGrade.GOOD -> KoniMood.GOOD
        ConnectionGrade.FAIR -> KoniMood.FAIR
        ConnectionGrade.POOR -> KoniMood.POOR
    }
    val shortTransport = when {
        evaluation.networkSnapshot.isWifiInUse -> "Wi-Fi"
        evaluation.networkSnapshot.isMobileInUse -> "Mobile data"
        else -> evaluation.networkSnapshot.transport
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top header bar: < | "Your result" | Network pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = KonekSurface,
                border = BorderStroke(1.dp, KonekBorder),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = KonekNavy,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Text(
                text = "Your result",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            NetworkStatusPill(
                snapshot = evaluation.networkSnapshot,
                textOverride = shortTransport
            )
        }

        if (demoMode != DemoMode.LIVE) {
            Spacer(modifier = Modifier.height(8.dp))
            ActiveDemoResetPill(demoMode = demoMode, onResetToLive = onResetToLive)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Score Gauge + Koni Side-by-Side Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScoreArcGauge(
                score = evaluation.overallScore,
                grade = evaluation.overallGrade
            )
            Spacer(modifier = Modifier.width(18.dp))
            KoniAvatar(
                mood = koniMood,
                size = 138.dp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Taglish Banner Pill
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = bannerBg
        ) {
            Text(
                text = evaluation.bannerMessage,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = bannerText
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 5-row Activity Breakdown Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ActivityType.entries.forEachIndexed { index, activity ->
                    val isPicked = activity == evaluation.pickedActivity
                    val grade = evaluation.activityGrades[activity] ?: ConnectionGrade.POOR

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isPicked) KonekYourPickRowBg else Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = activity.label,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = if (isPicked) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = KonekNavy
                                )
                            )
                            if (isPicked) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "YOUR PICK",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = KonekYourPickText
                                    )
                                )
                            } else if (activity.isEstimate) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "(estimate)",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.sp,
                                        color = KonekTextMuted
                                    )
                                )
                            }
                        }
                        GradePill(grade = grade)
                    }

                    if (index < ActivityType.entries.lastIndex) {
                        HorizontalDivider(color = KonekBorder.copy(alpha = 0.7f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3 Metric Cards: Latency, Jitter, Failed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricSummaryCard(
                label = "Latency",
                value = "${evaluation.metrics.latencyMs} ms",
                modifier = Modifier.weight(1f)
            )
            MetricSummaryCard(
                label = "Jitter",
                value = "${evaluation.metrics.jitterMs} ms",
                modifier = Modifier.weight(1f)
            )
            MetricSummaryCard(
                label = "Failed",
                value = "${evaluation.metrics.failedCount} of ${evaluation.metrics.totalRequests}",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Bottom Dual CTA Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isPoor) {
                Button(
                    onClick = onOpenSaveSheet,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KonekPrimaryOrange,
                        contentColor = KonekNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Save as spot",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        ),
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onOpenHotAndCold,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, KonekBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KonekSurface,
                        contentColor = KonekNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Find a better spot",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        ),
                        maxLines = 1
                    )
                }
            } else {
                Button(
                    onClick = onOpenHotAndCold,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KonekPrimaryOrange,
                        contentColor = KonekNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Find a better spot",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        ),
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onCheckAgain,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, KonekBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KonekSurface,
                        contentColor = KonekNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Check again",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreArcGauge(
    score: Int,
    grade: ConnectionGrade
) {
    val targetSweep = (score.coerceIn(0, 100) / 100f) * 360f
    var animationTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(targetSweep) {
        animationTarget = targetSweep
    }
    val animatedSweep by animateFloatAsState(
        targetValue = animationTarget,
        animationSpec = tween(durationMillis = 700),
        label = "scoreArcSweep"
    )
    val arcColor = when (grade) {
        ConnectionGrade.GOOD -> KonekGoodGreen
        ConnectionGrade.FAIR -> KonekFairAmber
        ConnectionGrade.POOR -> KonekPoorCoral
    }

    Box(
        modifier = Modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 12.dp.toPx()
            drawArc(
                color = KonekTrackGrey,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KonekNavy
                )
            )
            Text(
                text = "out of 100",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    color = KonekTextMuted
                )
            )
        }
    }
}

@Composable
private fun MetricSummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KonekSurface,
        border = BorderStroke(1.dp, KonekBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    color = KonekTextMuted
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KonekNavy
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CheckNoInternetContent(
    snapshot: NetworkSnapshot,
    transport: String,
    isNoConnection: Boolean,
    demoMode: DemoMode,
    onResetToLive: () -> Unit,
    onCheckAgain: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(snapshot = snapshot)

        if (demoMode != DemoMode.LIVE) {
            Spacer(modifier = Modifier.height(8.dp))
            ActiveDemoResetPill(demoMode = demoMode, onResetToLive = onResetToLive)
        }

        Spacer(modifier = Modifier.height(18.dp))

        KoniAvatar(
            mood = KoniMood.NO_INTERNET,
            size = 188.dp
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (isNoConnection) {
                "Walang connection\nngayon"
            } else {
                "Connected ka, pero\nwalang internet"
            },
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (isNoConnection) {
                "Your phone is not connected to Wi-Fi or mobile data right now."
            } else {
                "Your phone is on $transport, but this network can’t reach the internet right now."
            },
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Things you can try",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                TryTipRow(
                    stepNumber = "1",
                    text = "Open Wi-Fi settings. Some networks need you to log in first."
                )
                TryTipRow(
                    stepNumber = "2",
                    text = "Turn off Wi-Fi to use mobile data, then check again."
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "No test requests were sent, so no data was used.",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KonekPrimaryOrange,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(
                    text = "Wi-Fi settings",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onCheckAgain,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, KonekBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = KonekSurface,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(
                    text = "Check again",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TryTipRow(
    stepNumber: String,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(KonekCircleWarmBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekYourPickText
                )
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
                color = KonekNavy
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CheckSwitchedContent(
    snapshot: NetworkSnapshot,
    state: CheckState.Switched,
    demoMode: DemoMode,
    onResetToLive: () -> Unit,
    onCheckAgain: () -> Unit,
    onViewSwitchLog: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(snapshot = snapshot)

        if (demoMode != DemoMode.LIVE) {
            Spacer(modifier = Modifier.height(8.dp))
            ActiveDemoResetPill(demoMode = demoMode, onResetToLive = onResetToLive)
        }

        Spacer(modifier = Modifier.height(18.dp))

        KoniAvatar(
            mood = KoniMood.SWITCHED,
            size = 186.dp
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Nag-switch ang network\nmo",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Your phone moved from ${state.fromNet} to ${state.toNet.lowercase()} during the check, so we stopped it to keep the result accurate.",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // FROM -> TO IP transition card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = KonekSurface,
            border = BorderStroke(1.dp, KonekBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IpEndpointCard(
                        tag = "FROM",
                        networkName = state.fromNet,
                        ipAddress = state.fromIp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "switched to",
                        tint = KonekActiveNavOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    IpEndpointCard(
                        tag = "TO",
                        networkName = state.toNet,
                        ipAddress = state.toIp,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gap: ${formatGapSeconds(state.gapSec)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KonekNavy
                        )
                    )
                    Text(
                        text = "Saved to Switch Log",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KonekTextMuted
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onCheckAgain,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KonekPrimaryOrange,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(
                    text = "Check again",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onViewSwitchLog,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, KonekBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = KonekSurface,
                    contentColor = KonekNavy
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(
                    text = "View Switch Log",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = KonekNavy
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun IpEndpointCard(
    tag: String,
    networkName: String,
    ipAddress: String,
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
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekTextMuted
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = networkName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = KonekNavy
                ),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = ipAddress,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    color = KonekTextMuted
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CheckErrorContent(
    snapshot: NetworkSnapshot,
    message: String,
    onCheckAgain: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KonekBrandHeader(snapshot = snapshot)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KoniAvatar(mood = KoniMood.NO_INTERNET, size = 170.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Hindi matapos ang check",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onCheckAgain,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KonekPrimaryOrange,
                        contentColor = KonekNavy
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(text = "Check again", fontWeight = FontWeight.Bold, color = KonekNavy)
                }
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, KonekBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(text = "Back", fontWeight = FontWeight.Bold, color = KonekNavy)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SaveSpotBottomSheet(
    evaluation: CheckEvaluation,
    existingBuildings: List<String>,
    defaultBuilding: String,
    onDismiss: () -> Unit,
    onSave: (buildingName: String, spotName: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialBuildings = remember(existingBuildings) {
        (listOf("Main Building", "Boarding house") + existingBuildings)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
    }
    var buildingList by remember { mutableStateOf(initialBuildings) }
    var selectedBuilding by rememberSaveable {
        mutableStateOf(
            buildingList.firstOrNull { it.equals(defaultBuilding, ignoreCase = true) }
                ?: buildingList.firstOrNull()
                ?: "Main Building"
        )
    }
    var showNewBuildingInput by remember { mutableStateOf(false) }
    var newBuildingText by remember { mutableStateOf("") }
    var spotName by rememberSaveable { mutableStateOf("") }

    val shortTransport = when {
        evaluation.networkSnapshot.isWifiInUse -> "Wi-Fi"
        evaluation.networkSnapshot.isMobileInUse -> "Mobile data"
        else -> evaluation.networkSnapshot.transport
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KonekSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Save this spot",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Badge summary row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = KonekSoftWarmChip,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GradePill(grade = evaluation.overallGrade)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Score ${evaluation.overallScore}, $shortTransport, ${evaluation.timestampLabel}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KonekNavy
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Building",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                buildingList.forEach { building ->
                    val isSelected = building.equals(selectedBuilding, ignoreCase = true)
                    Surface(
                        onClick = { selectedBuilding = building },
                        shape = RoundedCornerShape(24.dp),
                        color = if (isSelected) KonekNavy else KonekSurface,
                        border = if (isSelected) null else BorderStroke(1.dp, KonekBorder)
                    ) {
                        Text(
                            text = building,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) KonekSurface else KonekNavy
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                // Dashed "+ New building" pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { showNewBuildingInput = !showNewBuildingInput }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val stroke = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                        drawRoundRect(
                            color = KonekBorder,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()),
                            style = stroke
                        )
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = KonekNavy,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "New building",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = KonekNavy
                            )
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showNewBuildingInput) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newBuildingText,
                        onValueChange = { newBuildingText = it },
                        placeholder = { Text("e.g. Library Annex") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KonekPrimaryOrange,
                            unfocusedBorderColor = KonekBorder,
                            focusedTextColor = KonekNavy,
                            unfocusedTextColor = KonekNavy
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val trimmed = newBuildingText.trim()
                            if (trimmed.isNotEmpty()) {
                                if (buildingList.none { it.equals(trimmed, ignoreCase = true) }) {
                                    buildingList = buildingList + trimmed
                                }
                                selectedBuilding = trimmed
                                newBuildingText = ""
                                showNewBuildingInput = false
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KonekNavy,
                            contentColor = KonekSurface
                        ),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(text = "Add", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Spot name",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = spotName,
                onValueChange = { spotName = it },
                placeholder = { Text("e.g. 3rd floor lobby") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KonekPrimaryOrange,
                    unfocusedBorderColor = KonekBorder,
                    focusedTextColor = KonekNavy,
                    unfocusedTextColor = KonekNavy
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, KonekBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = KonekSurface,
                        contentColor = KonekNavy
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = KonekNavy
                        )
                    )
                }

                Button(
                    onClick = { onSave(selectedBuilding, spotName) },
                    enabled = spotName.trim().isNotEmpty() && selectedBuilding.trim().isNotEmpty(),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KonekPrimaryOrange,
                        contentColor = KonekNavy,
                        disabledContainerColor = KonekPrimaryOrange.copy(alpha = 0.4f),
                        disabledContentColor = KonekNavy.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text(
                        text = "Save spot",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
