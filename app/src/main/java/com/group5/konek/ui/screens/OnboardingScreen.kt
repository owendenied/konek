package com.group5.konek.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.group5.konek.ui.components.KonekEaseOut
import com.group5.konek.ui.components.KonekGroup
import com.group5.konek.ui.components.KonekIconButton
import com.group5.konek.ui.components.KonekListRow
import com.group5.konek.ui.components.KonekPill
import com.group5.konek.ui.components.KonekPrimaryButton
import com.group5.konek.ui.components.KonekStaggeredItem
import com.group5.konek.ui.components.KonekTextButton
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.components.isReducedMotionEnabled
import com.group5.konek.ui.theme.KonekShape
import com.group5.konek.ui.theme.KonekSpace
import com.group5.konek.ui.theme.KonekTheme
import kotlinx.coroutines.launch

/**
 * Three-step onboarding: meet Koni, how the 5-second low-data check works, and the two
 * optional permissions (Phone for LTE/5G, Location for the Wi-Fi name).
 */
@Composable
fun OnboardingScreen(
    onFinishOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
    initialPage: Int = 0
) {
    val colors = KonekTheme.colors
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, 2), pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val finishWithHaptic = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onFinishOnboarding()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onFinishOnboarding()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = KonekSpace.gutter)
            .padding(top = KonekSpace.sm, bottom = KonekSpace.md)
    ) {
        // Back on steps 2-3, Skip on every step.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pagerState.currentPage > 0) {
                KonekIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }
                )
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
            Spacer(modifier = Modifier.weight(1f))
            KonekTextButton(
                text = "Skip",
                onClick = finishWithHaptic,
                color = colors.muted
            )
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

        PageIndicator(
            pageCount = 3,
            currentPage = pagerState.currentPage,
            reducedMotion = reducedMotion,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = KonekSpace.lg)
        )

        val isLastPage = pagerState.currentPage == 2
        KonekPrimaryButton(
            text = if (isLastPage) "Allow and start" else "Next",
            onClick = {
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
            modifier = Modifier.fillMaxWidth()
        )

        // "Maybe later" on the permission step; reserve the height on earlier steps.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLastPage) {
                KonekTextButton(
                    text = "Maybe later",
                    onClick = finishWithHaptic,
                    color = colors.ink
                )
            }
        }
    }
}

@Composable
private fun PageIndicator(
    pageCount: Int,
    currentPage: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = KonekTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 8.dp,
                animationSpec = tween(if (reducedMotion) 0 else 220, easing = KonekEaseOut),
                label = "dotWidth$index"
            )
            val color by animateColorAsState(
                targetValue = if (isSelected) colors.primary else colors.muted.copy(alpha = 0.3f),
                animationSpec = tween(if (reducedMotion) 0 else 220, easing = KonekEaseOut),
                label = "dotColor$index"
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(KonekShape.Pill)
                    .background(color)
            )
        }
    }
}

/** Shared page frame: one Koni, headline, muted body, optional content below. */
@Composable
private fun OnboardingPage(
    mood: KoniMood,
    koniSize: Dp,
    title: String,
    body: String,
    content: @Composable () -> Unit = {}
) {
    val colors = KonekTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = KonekSpace.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        KoniAvatar(mood = mood, size = koniSize)
        Spacer(modifier = Modifier.height(KonekSpace.xl))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(KonekSpace.md))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = KonekSpace.sm)
        )
        content()
    }
}

@Composable
private fun OnboardingWelcomePage() {
    OnboardingPage(
        mood = KoniMood.WAVE,
        koniSize = 200.dp,
        title = "Hi, I’m Koni!",
        body = "I check if your Wi-Fi or mobile data is good enough for what you want to do, like an online quiz or a video call."
    )
}

@Composable
private fun OnboardingHowItWorksPage() {
    OnboardingPage(
        mood = KoniMood.CHECKING,
        koniSize = 120.dp,
        title = "How Konek works",
        body = "Three fast steps before your quiz, call, or file upload, all in under 6 seconds."
    ) {
        Spacer(modifier = Modifier.height(KonekSpace.xl))
        KonekStaggeredItem(index = 0) {
            KonekGroup {
                StepRow(
                    icon = Icons.Rounded.TouchApp,
                    title = "Pick your activity",
                    supporting = "Messaging, online quiz, video call, mobile games, or submitting a file.",
                    showDivider = true
                )
                StepRow(
                    icon = Icons.Rounded.Speed,
                    title = "Tiny 5-second test",
                    supporting = "Lightweight checks under 20 KB measure latency, jitter, and drops.",
                    showDivider = true
                )
                StepRow(
                    icon = Icons.Rounded.BookmarkAdd,
                    title = "Save and find better spots",
                    supporting = "Rank spots per building, or walk around with Hot and Cold using zero data.",
                    showDivider = false
                )
            }
        }
    }
}

@Composable
private fun OnboardingPermissionsPage() {
    val colors = KonekTheme.colors
    OnboardingPage(
        mood = KoniMood.GOOD,
        koniSize = 120.dp,
        title = "Before we start",
        body = "Here’s what Konek reads. Nothing leaves your phone, and each check uses less than 20 KB."
    ) {
        Spacer(modifier = Modifier.height(KonekSpace.xl))
        KonekStaggeredItem(index = 0) {
            KonekGroup {
                KonekListRow(
                    title = "Signal strength",
                    supporting = "Always on. No permission needed.",
                    leadingIcon = Icons.Rounded.Wifi,
                    leadingTint = colors.onGoodField,
                    leadingContainer = colors.goodField,
                    showDivider = true
                ) {
                    KonekPill(text = "On", modifier = Modifier.height(24.dp))
                }
                KonekListRow(
                    title = "Mobile network type",
                    supporting = "Phone permission shows if you’re on LTE or 5G.",
                    leadingIcon = Icons.Rounded.Smartphone,
                    showDivider = true
                ) {
                    KonekPill(text = "Optional", modifier = Modifier.height(24.dp))
                }
                KonekListRow(
                    title = "Wi-Fi name",
                    supporting = "Needs Location to read the Wi-Fi name. We never track you.",
                    leadingIcon = Icons.Rounded.LocationOn
                ) {
                    KonekPill(text = "Optional", modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun StepRow(icon: ImageVector, title: String, supporting: String, showDivider: Boolean) {
    KonekListRow(
        title = title,
        supporting = supporting,
        leadingIcon = icon,
        showDivider = showDivider
    )
}
