package com.group5.konek.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Strong exponential ease-out curve for crisp, immediate UI entrances and tactile press feedback. */
val KonekEaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Balanced ease-in-out curve for on-screen state morphs and progress tracks. */
val KonekEaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

/**
 * Returns true when the user has disabled system animations via Accessibility / Developer options.
 */
fun isReducedMotionEnabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) == 0f
}.getOrDefault(false)

/**
 * Adds crisp tactile press-down scaling using [KonekEaseOut] without consuming pointer events.
 * Uses [interactionSource] when provided, or observes unconsumed press gestures automatically.
 */
fun Modifier.konekPressScale(
    pressedScale: Float = 0.96f,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    var pointerPressed by remember { mutableStateOf(false) }

    val interactionPressed by interactionSource?.collectIsPressedAsState()
        ?: remember { mutableStateOf(false) }

    val isPressed = if (interactionSource != null) interactionPressed else pointerPressed
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) pressedScale else 1f,
        animationSpec = tween(durationMillis = 130, easing = KonekEaseOut),
        label = "konekPressScale"
    )

    val pointerModifier = if (interactionSource == null && !reducedMotion) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pointerPressed = true
                    waitForUpOrCancellation()
                    pointerPressed = false
                }
            }
        }
    } else {
        Modifier
    }

    this
        .then(pointerModifier)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Staggers an item into view from subtle alpha/scale/translation (`0.97f`, `10.dp`) with a
 * 40ms cascade (capped at 5 steps) using [KonekEaseOut]. Falls back to a fast opacity fade
 * under reduced motion and never blocks touch input.
 */
@Composable
fun KonekStaggeredItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val startOffsetPx = remember(density) { with(density) { 10.dp.toPx() } }
    val inspection = LocalInspectionMode.current

    var visible by remember { mutableStateOf(inspection) }
    LaunchedEffect(Unit) {
        if (!reducedMotion && index > 0) {
            delay((index.coerceAtMost(5) * 40).toLong())
        }
        visible = true
    }

    val duration = if (reducedMotion) 120 else 220
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = duration, easing = KonekEaseOut),
        label = "staggerAlpha_$index"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible || reducedMotion) 0f else startOffsetPx,
        animationSpec = tween(durationMillis = duration, easing = KonekEaseOut),
        label = "staggerOffsetY_$index"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible || reducedMotion) 1f else 0.97f,
        animationSpec = tween(durationMillis = duration, easing = KonekEaseOut),
        label = "staggerScale_$index"
    )

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = offsetY
            this.scaleX = scale
            this.scaleY = scale
        }
    ) {
        content()
    }
}
