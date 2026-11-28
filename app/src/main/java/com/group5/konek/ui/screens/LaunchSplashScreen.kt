package com.group5.konek.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import com.group5.konek.ui.components.KonekEaseOut
import com.group5.konek.ui.components.KoniAvatar
import com.group5.konek.ui.components.KoniMood
import com.group5.konek.ui.components.isReducedMotionEnabled
import com.group5.konek.ui.theme.KonekShape
import com.group5.konek.ui.theme.KonekSpace
import com.group5.konek.ui.theme.KonekTheme
import kotlinx.coroutines.delay

/**
 * Cold-start brand splash: Koni, the Konek wordmark, a status line, and a thin progress track.
 * Reads only theme colors so it works in light and dark.
 */
@Composable
fun LaunchSplashScreen(
    isConnectionReady: Boolean,
    onSplashComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    // Previews and screenshot tests render the settled entrance (they never run the effect's delays).
    val inspection = LocalInspectionMode.current
    var entered by remember { mutableStateOf(inspection) }
    var progressTarget by remember { mutableStateOf(if (inspection) 0.68f else 0f) }
    var readyLabelVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
        if (reducedMotion) {
            progressTarget = 1f
            readyLabelVisible = true
            delay(320L)
            onSplashComplete()
        } else {
            progressTarget = 0.68f
            delay(460L)
            if (isConnectionReady) {
                readyLabelVisible = true
                progressTarget = 1f
            } else {
                progressTarget = 0.88f
                delay(180L)
                readyLabelVisible = true
                progressTarget = 1f
            }
            delay(490L)
            onSplashComplete()
        }
    }

    val avatarAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 280, easing = KonekEaseOut),
        label = "splashAvatarAlpha"
    )
    val avatarScale by animateFloatAsState(
        targetValue = if (entered || reducedMotion) 1f else 0.92f,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 280, easing = KonekEaseOut),
        label = "splashAvatarScale"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = if (reducedMotion) 160 else 440, easing = KonekEaseOut),
        label = "splashProgress"
    )

    val colors = KonekTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KoniAvatar(
                mood = KoniMood.WAVE,
                size = 168.dp,
                interactive = false,
                modifier = Modifier.graphicsLayer {
                    alpha = avatarAlpha
                    scaleX = avatarScale
                    scaleY = avatarScale
                }
            )

            Spacer(modifier = Modifier.height(KonekSpace.xl))

            Text(
                text = "Konek",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
                modifier = Modifier.graphicsLayer { alpha = avatarAlpha }
            )

            Spacer(modifier = Modifier.height(KonekSpace.xs))

            AnimatedContent(
                targetState = readyLabelVisible,
                transitionSpec = {
                    fadeIn(tween(180, easing = KonekEaseOut)) togetherWith fadeOut(tween(120))
                },
                label = "splashTagline"
            ) { isReady ->
                Text(
                    text = if (isReady) "Ready" else "Reading your connection…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
            }

            Spacer(modifier = Modifier.height(KonekSpace.xl))

            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .clip(KonekShape.Pill)
                    .background(colors.surfaceHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                        .clip(KonekShape.Pill)
                        .background(colors.primary)
                )
            }
        }
    }
}
