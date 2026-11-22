package com.group5.konek.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group5.konek.ui.components.KonekStaggeredItem
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.components.konekPressScale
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
import com.group5.konek.ui.theme.KonekSurface
import com.group5.konek.ui.theme.KonekTextMuted
import com.group5.konek.ui.theme.KonekTrackGrey
import kotlinx.coroutines.launch

/**
 * Three-step onboarding flow introducing Koni, explaining the 5-second low-data check,
 * and requesting optional Phone / Location permissions for cellular type and Wi-Fi SSID.
 */
@Composable
fun OnboardingScreen(
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onFinishOnboarding()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KonekBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Top navigation row: Back button on steps 2-3, Skip on all steps
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pagerState.currentPage > 0) {
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    },
                    shape = CircleShape,
                    color = KonekSurface,
                    border = BorderStroke(1.dp, KonekBorder),
                    modifier = Modifier
                        .size(44.dp)
                        .konekPressScale(0.93f)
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
            } else {
                Spacer(modifier = Modifier.size(44.dp))
            }

            TextButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onFinishOnboarding()
                }
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = KonekTextMuted
                    )
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> OnboardingWelcomePage()
                1 -> OnboardingHowItWorksPage()
                else -> OnboardingPermissionsPage()
            }
        }

        // Pager indicator dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (isSelected) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) KonekPrimaryOrange else KonekTrackGrey)
                        .animateContentSize()
                )
            }
        }

        // Primary CTA button
        val isLastPage = pagerState.currentPage == 2
        Button(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (isLastPage) {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_PHONE_STATE,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                } else {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                }
            },
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = KonekPrimaryOrange,
                contentColor = KonekNavy
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .konekPressScale(0.96f)
        ) {
            Text(
                text = if (isLastPage) "Allow optional permissions" else "Next",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = KonekNavy
                )
            )
        }

        // Secondary "Maybe later" action on permission step (reserve consistent height on earlier pages)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLastPage) {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFinishOnboarding()
                    }
                ) {
                    Text(
                        text = "Maybe later",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = KonekNavy
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingWelcomePage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        KoniAvatar(
            mood = KoniMood.WAVE,
            size = 216.dp
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Hi, I’m Koni!",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "I check if your Wi-Fi or mobile data is good enough for what you want to do, like an online quiz or a video call.",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = KonekTextMuted
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

@Composable
private fun OnboardingHowItWorksPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            KoniAvatar(
                mood = KoniMood.CHECKING,
                size = 64.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "How Konek works",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Three fast steps before your quiz, call, or file submission — all under 6 seconds.",
            style = MaterialTheme.typography.bodyLarge.copy(
                lineHeight = 22.sp,
                color = KonekTextMuted
            )
        )
        Spacer(modifier = Modifier.height(22.dp))

        KonekStaggeredItem(index = 0) {
            OnboardingInfoCard(
                icon = Icons.Rounded.TouchApp,
                iconBg = KonekCircleWarmBg,
                iconTint = Color(0xFFC55D27),
                title = "1. Pick your activity",
                optionalTag = null,
                description = "Choose Messaging, Online quiz, Video call, Mobile games, or Submit a file."
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        KonekStaggeredItem(index = 1) {
            OnboardingInfoCard(
                icon = Icons.Rounded.Speed,
                iconBg = KonekGoodPillBg,
                iconTint = KonekGoodGreen,
                title = "2. Tiny 5-second test",
                optionalTag = null,
                description = "Konek sends lightweight 204 checks using less than 20 KB to measure latency, jitter, and drops."
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        KonekStaggeredItem(index = 2) {
            OnboardingInfoCard(
                icon = Icons.Rounded.BookmarkAdd,
                iconBg = KonekFairPillBg,
                iconTint = KonekFairAmber,
                title = "3. Save & find better spots",
                optionalTag = null,
                description = "Rank spots per building, or use Hot and Cold mode with zero mobile data."
            )
        }
    }
}

@Composable
private fun OnboardingPermissionsPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            KoniAvatar(
                mood = KoniMood.WAVE,
                size = 62.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Before we start",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Here is what Konek reads. Nothing leaves your phone, and each check uses less than 20 KB of data.",
            style = MaterialTheme.typography.bodyLarge.copy(
                lineHeight = 22.sp,
                color = KonekTextMuted
            )
        )
        Spacer(modifier = Modifier.height(22.dp))

        KonekStaggeredItem(index = 0) {
            OnboardingInfoCard(
                icon = Icons.Rounded.Wifi,
                iconBg = KonekGoodPillBg,
                iconTint = KonekGoodGreen,
                title = "Signal strength",
                optionalTag = null,
                description = "Always on. No permission needed."
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        KonekStaggeredItem(index = 1) {
            OnboardingInfoCard(
                icon = Icons.Rounded.Smartphone,
                iconBg = KonekFairPillBg,
                iconTint = KonekFairAmber,
                title = "Mobile network type",
                optionalTag = " (optional)",
                description = "Shows if you are on LTE or 5G. Needs the Phone permission."
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        KonekStaggeredItem(index = 2) {
            OnboardingInfoCard(
                icon = Icons.Rounded.LocationOn,
                iconBg = KonekPoorPillBg,
                iconTint = KonekPoorCoral,
                title = "Wi-Fi name",
                optionalTag = " (optional)",
                description = "Android needs Location to show the Wi-Fi name. We never track where you are."
            )
        }
    }
}

@Composable
private fun OnboardingInfoCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    optionalTag: String?,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = KonekSurface,
        border = BorderStroke(1.dp, KonekBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = KonekNavy)) {
                            append(title)
                        }
                        if (!optionalTag.isNullOrEmpty()) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = KonekTextMuted)) {
                                append(optionalTag)
                            }
                        }
                    },
                    fontSize = 16.sp,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp,
                        color = KonekTextMuted
                    )
                )
            }
        }
    }
}
