package com.group5.konek.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.rive.runtime.kotlin.RiveAnimationView
import app.rive.runtime.kotlin.core.Alignment as RiveAlignment
import app.rive.runtime.kotlin.core.Fit as RiveFit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Drop-in Rive state machine contract for `app/src/main/res/raw/koni.riv`.
 *
 * When `koni.riv` is placed in `res/raw/`, [KoniAvatar] automatically mounts
 * [RiveAnimationView] and drives the state machine inputs below. Until then,
 * [KoniAvatar] renders a 60fps interactive Jetpack Compose vector rig.
 */
object KoniRiveContract {
    const val RAW_RESOURCE_NAME = "koni" // drop-in at app/src/main/res/raw/koni.riv
    const val ARTBOARD_NAME = "Koni"
    const val STATE_MACHINE_NAME = "KoniStateMachine"
    const val INPUT_MOOD = "mood"                    // Number 0..7
    const val INPUT_SIGNAL_LEVEL = "signalLevel"     // Number 0..100
    const val INPUT_PROBE_PROGRESS = "probeProgress" // Number 0..100
    const val INPUT_TAP = "tap"                      // Trigger
}

/**
 * Emotional and diagnostic states of Koni, the Konek mascot.
 */
enum class KoniMood(
    val riveMoodIndex: Float,
    val contentDescriptionText: String,
) {
    WAVE(0f, "Koni waving cheerfully"),
    CHECKING(1f, "Koni checking connection"),
    GOOD(2f, "Koni happy with good connection"),
    FAIR(3f, "Koni neutral with fair connection"),
    POOR(4f, "Koni sleepy with poor connection"),
    NO_INTERNET(5f, "Koni sad with no internet"),
    SWITCHED(6f, "Koni puzzled after network switch"),
    HOT_COLD(7f, "Koni sensing signal strength"),
    MINI_LOGO(0f, "Konek mini mascot badge"),
}

private object KoniPalette {
    val Navy = Color(0xFF182235)
    val Cheek = Color(0xFFF29D87)
    val Shadow = Color(0x1C182235)
    val PeachBody = Color(0xFFF8B890)
    val PeachAura = Color(0xFFFCE8DC)
    val GoodBody = Color(0xFFA8E3C6)
    val GoodAura = Color(0xFFE6F7EE)
    val CreamAura = Color(0xFFFAF6F0)
    val FairBody = Color(0xFFFBE192)
    val FairAura = Color(0xFFFBF2D8)
    val PoorBody = Color(0xFFF6B2A2)
    val PoorAura = Color(0xFFFCE4DE)
    val NoInternetBody = Color(0xFFDBD9EC)
    val NoInternetAura = Color(0xFFEAE8F5)
    val SwitchedBody = Color(0xFFFBE69B)
    val SwitchedAura = Color(0xFFFBF0CB)
    val HotColdBody = Color(0xFFF1BC9B)
    val HotColdAura = Color(0xFFF6DEC9)
    val MiniLogoOrange = Color(0xFFEB8046)
    val PrimaryTerracotta = Color(0xFFEE844B)
    val ColdSignalBlue = Color(0xFF74A9D8)
    val WarmSignalAmber = Color(0xFFE5A96F)
}

private val KoniPressEasing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/**
 * Renders Koni for the given [mood], automatically binding to `res/raw/koni.riv`
 * via [RiveAnimationView] when present or rendering a 60fps interactive Compose
 * vector rig with tactile press scale and spring squash-and-stretch on tap.
 */
@Composable
fun KoniAvatar(
    mood: KoniMood,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    signalLevel: Float = 75f,
    probeProgress: Float = 0f,
    interactive: Boolean = true,
    onTap: (() -> Unit)? = null,
) {
    val isInspection = LocalInspectionMode.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val riveResId = remember(context, isInspection) {
        if (isInspection) {
            0
        } else {
            runCatching {
                context.resources.getIdentifier(
                    KoniRiveContract.RAW_RESOURCE_NAME,
                    "raw",
                    context.packageName,
                )
            }.getOrDefault(0)
        }
    }

    var riveLoadFailed by remember(riveResId) { mutableStateOf(false) }
    var riveViewRef by remember(riveResId) { mutableStateOf<RiveAnimationView?>(null) }
    val tapImpulse = remember { Animatable(0f) }

    val canInteract = interactive && mood != KoniMood.MINI_LOGO
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (canInteract && isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 130, easing = KoniPressEasing),
        label = "koniPressScale",
    )

    val useRive = riveResId != 0 && !riveLoadFailed && !isInspection && mood != KoniMood.MINI_LOGO

    val clickModifier = if (canInteract) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (useRive) {
                runCatching {
                    riveViewRef?.fireState(
                        KoniRiveContract.STATE_MACHINE_NAME,
                        KoniRiveContract.INPUT_TAP,
                    )
                }
            } else {
                scope.launch {
                    tapImpulse.snapTo(1f)
                    tapImpulse.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            }
            onTap?.invoke()
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(clickModifier)
            .semantics {
                contentDescription = mood.contentDescriptionText
                role = Role.Image
            },
        contentAlignment = Alignment.Center,
    ) {
        if (useRive) {
            KoniRiveView(
                riveResId = riveResId,
                mood = mood,
                signalLevel = signalLevel,
                probeProgress = probeProgress,
                onViewReady = { riveViewRef = it },
                onError = { riveLoadFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            KoniAnimatedVectorRig(
                mood = mood,
                signalLevel = signalLevel.coerceIn(0f, 100f),
                probeProgress = probeProgress.coerceIn(0f, 100f),
                tapImpulse = tapImpulse.value,
                isInspection = isInspection,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Compact header mascot badge for the top-left Konek branding bar.
 */
@Composable
fun KoniMiniBadge(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    KoniAvatar(
        mood = KoniMood.MINI_LOGO,
        modifier = modifier,
        size = size,
        interactive = false,
    )
}

@Composable
private fun KoniRiveView(
    riveResId: Int,
    mood: KoniMood,
    signalLevel: Float,
    probeProgress: Float,
    onViewReady: (RiveAnimationView) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clampedSignal = signalLevel.coerceIn(0f, 100f)
    val clampedProgress = probeProgress.coerceIn(0f, 100f)

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            RiveAnimationView(ctx).apply {
                isOpaque = false
                isClickable = false
                isFocusable = false
                runCatching {
                    setRiveResource(
                        resId = riveResId,
                        artboardName = KoniRiveContract.ARTBOARD_NAME,
                        stateMachineName = KoniRiveContract.STATE_MACHINE_NAME,
                        autoplay = true,
                        fit = RiveFit.CONTAIN,
                        alignment = RiveAlignment.CENTER,
                    )
                    setNumberState(
                        KoniRiveContract.STATE_MACHINE_NAME,
                        KoniRiveContract.INPUT_MOOD,
                        mood.riveMoodIndex,
                    )
                    setNumberState(
                        KoniRiveContract.STATE_MACHINE_NAME,
                        KoniRiveContract.INPUT_SIGNAL_LEVEL,
                        clampedSignal,
                    )
                    setNumberState(
                        KoniRiveContract.STATE_MACHINE_NAME,
                        KoniRiveContract.INPUT_PROBE_PROGRESS,
                        clampedProgress,
                    )
                }.onFailure { onError() }
                onViewReady(this)
            }
        },
        update = { view ->
            onViewReady(view)
            runCatching {
                view.setNumberState(
                    KoniRiveContract.STATE_MACHINE_NAME,
                    KoniRiveContract.INPUT_MOOD,
                    mood.riveMoodIndex,
                )
                view.setNumberState(
                    KoniRiveContract.STATE_MACHINE_NAME,
                    KoniRiveContract.INPUT_SIGNAL_LEVEL,
                    clampedSignal,
                )
                view.setNumberState(
                    KoniRiveContract.STATE_MACHINE_NAME,
                    KoniRiveContract.INPUT_PROBE_PROGRESS,
                    clampedProgress,
                )
            }.onFailure { onError() }
        },
    )
}

@Composable
private fun KoniAnimatedVectorRig(
    mood: KoniMood,
    signalLevel: Float,
    probeProgress: Float,
    tapImpulse: Float,
    isInspection: Boolean,
    modifier: Modifier = Modifier,
) {
    val style = moodStyle(mood)
    val animatedBodyColor by animateColorAsState(
        targetValue = style.bodyColor,
        animationSpec = tween(durationMillis = 350),
        label = "koniBodyColor",
    )
    val animatedAuraColor by animateColorAsState(
        targetValue = style.auraColor,
        animationSpec = tween(durationMillis = 350),
        label = "koniAuraColor",
    )

    val primaryPhase: Float
    val ripplePhase: Float
    val blinkPhase: Float

    if (isInspection || mood == KoniMood.MINI_LOGO) {
        primaryPhase = 0.15f
        ripplePhase = 0.35f
        blinkPhase = 0.20f
    } else {
        val transition = rememberInfiniteTransition(label = "koniRigTransition")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "koniPrimaryPhase",
        )
        val r by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "koniRipplePhase",
        )
        val b by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "koniBlinkPhase",
        )
        primaryPhase = p
        ripplePhase = r
        blinkPhase = b
    }

    Canvas(modifier = modifier) {
        if (mood == KoniMood.MINI_LOGO) {
            drawMiniLogo()
            return@Canvas
        }

        val angle = (2.0 * PI * primaryPhase).toFloat()
        val sinA = sin(angle)
        val cosA = cos(angle)
        val isBlinking = blinkPhase in 0.91f..0.96f

        if (style.showAura) {
            val auraScale = when (mood) {
                KoniMood.CHECKING -> 1f + 0.025f * sinA
                KoniMood.HOT_COLD -> 1f + 0.02f * sinA
                else -> 1f + 0.01f * sinA
            }
            val auraRadius = size.minDimension * 0.47f * auraScale
            drawCircle(
                brush = Brush.radialGradient(
                    // Translucent halo (matches koni.riv AuraShape opacity 0.28) so Koni
                    // sits on light, dark and colored verdict fields without a pale plate.
                    colors = listOf(
                        animatedAuraColor.copy(alpha = 0.30f),
                        animatedAuraColor.copy(alpha = 0.24f),
                    ),
                    center = center,
                    radius = auraRadius,
                ),
                radius = auraRadius,
                center = center,
            )
        }

        if (mood == KoniMood.CHECKING) {
            drawCheckingProbeRings(
                ripplePhase = ripplePhase,
                probeProgress = probeProgress,
            )
        } else if (mood == KoniMood.HOT_COLD) {
            drawHotColdSignalRipples(
                ripplePhase = ripplePhase,
                signalLevel = signalLevel,
            )
        }

        val motion = computeBodyMotion(
            mood = mood,
            sinA = sinA,
            cosA = cosA,
            angle = angle,
            tapImpulse = tapImpulse,
            minDim = size.minDimension,
        )

        val baseRadius = size.minDimension * 0.335f
        val bodyCenter = Offset(
            x = center.x + motion.offsetX,
            y = center.y - size.minDimension * 0.015f + motion.offsetY,
        )

        // Ground shadow scales with elevation
        val shadowScale = (1f - (-motion.offsetY / (size.minDimension * 0.14f))).coerceIn(0.72f, 1.12f)
        drawOval(
            color = KoniPalette.Shadow,
            topLeft = Offset(
                bodyCenter.x - baseRadius * 0.70f * shadowScale,
                center.y + baseRadius * 1.05f,
            ),
            size = Size(
                baseRadius * 1.40f * shadowScale,
                baseRadius * 0.15f * shadowScale,
            ),
        )

        withTransform({
            rotate(degrees = motion.tiltDegrees, pivot = bodyCenter)
            scale(
                scaleX = motion.scaleX,
                scaleY = motion.scaleY,
                pivot = bodyCenter,
            )
        }) {
            if (mood == KoniMood.WAVE) {
                drawWavingArm(
                    bodyCenter = bodyCenter,
                    bodyRadius = baseRadius,
                    color = animatedBodyColor,
                    waveAngle = sin(angle * 2f) * 0.30f,
                )
            }

            drawKoniBody(
                bodyCenter = bodyCenter,
                bodyRadius = baseRadius,
                bodyColor = animatedBodyColor,
            )

            drawMoodExpression(
                mood = mood,
                bodyCenter = bodyCenter,
                bodyRadius = baseRadius,
                sinA = sinA,
                isBlinking = isBlinking,
            )
        }

        if (mood == KoniMood.POOR) {
            drawAnimatedSleepZs(
                bodyCenter = bodyCenter,
                bodyRadius = baseRadius,
                phase = primaryPhase,
                doubleZ = true,
            )
        } else if (mood == KoniMood.NO_INTERNET) {
            drawAnimatedSleepZs(
                bodyCenter = bodyCenter,
                bodyRadius = baseRadius,
                phase = primaryPhase,
                doubleZ = false,
            )
        }
    }
}

private data class BodyMotion(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val tiltDegrees: Float = 0f,
)

private fun computeBodyMotion(
    mood: KoniMood,
    sinA: Float,
    cosA: Float,
    angle: Float,
    tapImpulse: Float,
    minDim: Float,
): BodyMotion {
    val tapSquashX = 1f + 0.11f * sin(tapImpulse * PI.toFloat())
    val tapSquashY = 1f - 0.09f * sin(tapImpulse * PI.toFloat())
    val tapHopY = -minDim * 0.035f * sin(tapImpulse * PI.toFloat())

    val base = when (mood) {
        KoniMood.WAVE -> BodyMotion(
            offsetY = -sinA * minDim * 0.018f,
            scaleX = 1f - sinA * 0.015f,
            scaleY = 1f + sinA * 0.018f,
            tiltDegrees = sinA * 1.5f,
        )
        KoniMood.CHECKING -> BodyMotion(
            offsetY = -sinA * minDim * 0.010f,
            scaleX = 1f + sinA * 0.026f,
            scaleY = 1f + sinA * 0.030f,
        )
        KoniMood.GOOD -> {
            val bounce = abs(sinA)
            val squash = cos(angle * 2f) * 0.032f
            BodyMotion(
                offsetY = -bounce * minDim * 0.042f,
                scaleX = 1f - squash * 0.55f,
                scaleY = 1f + squash * 0.65f,
            )
        }
        KoniMood.FAIR -> BodyMotion(
            offsetX = sinA * minDim * 0.012f,
            offsetY = cos(angle * 2f) * minDim * 0.006f,
            tiltDegrees = sinA * 1.8f,
        )
        KoniMood.POOR -> BodyMotion(
            offsetX = sinA * minDim * 0.012f,
            offsetY = sinA * minDim * 0.010f,
            scaleX = 1f - sinA * 0.016f,
            scaleY = 1f + sinA * 0.018f,
            tiltDegrees = sinA * 2.2f,
        )
        KoniMood.NO_INTERNET -> BodyMotion(
            offsetY = (0.5f + 0.5f * sinA) * minDim * 0.018f,
            scaleX = 1f + sinA * 0.014f,
            scaleY = 1f - sinA * 0.016f,
        )
        KoniMood.SWITCHED -> BodyMotion(
            offsetX = sinA * minDim * 0.008f,
            tiltDegrees = sinA * 5.2f,
        )
        KoniMood.HOT_COLD -> BodyMotion(
            offsetY = -sinA * minDim * 0.012f,
            scaleX = 1f + sinA * 0.018f,
            scaleY = 1f + sinA * 0.018f,
        )
        KoniMood.MINI_LOGO -> BodyMotion()
    }

    return base.copy(
        offsetY = base.offsetY + tapHopY,
        scaleX = base.scaleX * tapSquashX,
        scaleY = base.scaleY * tapSquashY,
    )
}

private data class KoniStyleSpec(
    val bodyColor: Color,
    val auraColor: Color,
    val showAura: Boolean,
)

private fun moodStyle(mood: KoniMood): KoniStyleSpec = when (mood) {
    KoniMood.WAVE -> KoniStyleSpec(KoniPalette.PeachBody, KoniPalette.PeachAura, true)
    KoniMood.CHECKING -> KoniStyleSpec(KoniPalette.PeachBody, KoniPalette.PeachAura, true)
    KoniMood.GOOD -> KoniStyleSpec(KoniPalette.GoodBody, KoniPalette.GoodAura, true)
    KoniMood.FAIR -> KoniStyleSpec(KoniPalette.FairBody, KoniPalette.FairAura, true)
    KoniMood.POOR -> KoniStyleSpec(KoniPalette.PoorBody, KoniPalette.PoorAura, true)
    KoniMood.NO_INTERNET -> KoniStyleSpec(KoniPalette.NoInternetBody, KoniPalette.NoInternetAura, true)
    KoniMood.SWITCHED -> KoniStyleSpec(KoniPalette.SwitchedBody, KoniPalette.SwitchedAura, true)
    KoniMood.HOT_COLD -> KoniStyleSpec(KoniPalette.HotColdBody, KoniPalette.HotColdAura, true)
    KoniMood.MINI_LOGO -> KoniStyleSpec(KoniPalette.MiniLogoOrange, KoniPalette.CreamAura, false)
}

private fun DrawScope.drawCheckingProbeRings(
    ripplePhase: Float,
    probeProgress: Float,
) {
    val minDim = size.minDimension
    val ringRadius = minDim * (0.35f + 0.13f * ripplePhase)
    val ringAlpha = (1f - ripplePhase) * 0.35f
    drawCircle(
        color = KoniPalette.PrimaryTerracotta.copy(alpha = ringAlpha),
        radius = ringRadius,
        center = center,
        style = Stroke(width = minDim * 0.016f),
    )

    if (probeProgress > 0f) {
        val arcRadius = minDim * 0.455f
        val sweep = (probeProgress.coerceIn(0f, 100f) / 100f) * 360f
        drawArc(
            color = KoniPalette.PrimaryTerracotta.copy(alpha = 0.55f),
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
            size = Size(arcRadius * 2f, arcRadius * 2f),
            style = Stroke(width = minDim * 0.020f, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawHotColdSignalRipples(
    ripplePhase: Float,
    signalLevel: Float,
) {
    val minDim = size.minDimension
    val norm = (signalLevel.coerceIn(0f, 100f) / 100f)
    val rippleColor = if (norm < 0.5f) {
        lerp(KoniPalette.ColdSignalBlue, KoniPalette.WarmSignalAmber, norm * 2f)
    } else {
        lerp(KoniPalette.WarmSignalAmber, KoniPalette.PrimaryTerracotta, (norm - 0.5f) * 2f)
    }

    val maxExpansion = 0.11f + 0.06f * norm
    val baseStroke = minDim * (0.014f + 0.008f * norm)

    listOf(0f, 0.5f).forEach { offset ->
        val p = (ripplePhase + offset) % 1f
        val radius = minDim * (0.34f + maxExpansion * p)
        val alpha = (1f - p) * (0.28f + 0.25f * norm)
        drawCircle(
            color = rippleColor.copy(alpha = alpha),
            radius = radius,
            center = center,
            style = Stroke(width = baseStroke * (1.1f - 0.35f * p)),
        )
    }
}

private fun Path.quadToSafe(
    startX: Float,
    startY: Float,
    controlX: Float,
    controlY: Float,
    endX: Float,
    endY: Float,
) {
    cubicTo(
        startX + (2f / 3f) * (controlX - startX),
        startY + (2f / 3f) * (controlY - startY),
        endX + (2f / 3f) * (controlX - endX),
        endY + (2f / 3f) * (controlY - endY),
        endX,
        endY,
    )
}

private fun DrawScope.drawWavingArm(
    bodyCenter: Offset,
    bodyRadius: Float,
    color: Color,
    waveAngle: Float,
) {
    val armPath = Path().apply {
        val sx = bodyCenter.x + bodyRadius * 0.76f
        val sy = bodyCenter.y - bodyRadius * 0.16f
        val tipX = bodyCenter.x + bodyRadius * (1.14f + 0.12f * sin(waveAngle))
        val tipY = bodyCenter.y - bodyRadius * (0.62f - 0.10f * cos(waveAngle))
        moveTo(sx, sy)
        quadToSafe(
            startX = sx,
            startY = sy,
            controlX = bodyCenter.x + bodyRadius * 1.16f,
            controlY = bodyCenter.y - bodyRadius * (0.28f - 0.08f * sin(waveAngle)),
            endX = tipX,
            endY = tipY,
        )
    }
    drawPath(
        path = armPath,
        color = color,
        style = Stroke(width = bodyRadius * 0.24f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawKoniBody(
    bodyCenter: Offset,
    bodyRadius: Float,
    bodyColor: Color,
) {
    drawCircle(
        color = bodyColor,
        radius = bodyRadius,
        center = bodyCenter,
    )

    val highlightPivot = Offset(
        bodyCenter.x - bodyRadius * 0.36f,
        bodyCenter.y - bodyRadius * 0.56f,
    )
    rotate(degrees = -24f, pivot = highlightPivot) {
        drawOval(
            color = Color.White.copy(alpha = 0.44f),
            topLeft = Offset(
                highlightPivot.x - bodyRadius * 0.24f,
                highlightPivot.y - bodyRadius * 0.10f,
            ),
            size = Size(bodyRadius * 0.48f, bodyRadius * 0.20f),
        )
    }
}

private fun DrawScope.drawMoodExpression(
    mood: KoniMood,
    bodyCenter: Offset,
    bodyRadius: Float,
    sinA: Float,
    isBlinking: Boolean,
) {
    val eyeOffsetX = bodyRadius * 0.29f
    val eyeY = bodyCenter.y - bodyRadius * 0.08f
    val strokeW = bodyRadius * 0.088f

    when (mood) {
        KoniMood.WAVE, KoniMood.HOT_COLD -> {
            if (isBlinking) {
                drawClosedEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.13f, strokeW, upward = false)
            } else {
                drawOpenEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.108f, withGlint = true)
            }
            drawCheeks(bodyCenter, bodyRadius, alpha = 0.74f)
            drawSmile(bodyCenter, bodyRadius, strokeW, filled = false)
        }
        KoniMood.CHECKING -> {
            drawClosedEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.14f, strokeW, upward = false)
            drawCheeks(bodyCenter, bodyRadius, alpha = 0.72f)
            val oRadius = bodyRadius * (0.095f + 0.020f * (0.5f + 0.5f * sinA))
            drawOMouth(Offset(bodyCenter.x, bodyCenter.y + bodyRadius * 0.23f), oRadius)
        }
        KoniMood.GOOD -> {
            drawClosedEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.14f, strokeW, upward = true)
            drawCheeks(bodyCenter, bodyRadius, alpha = 0.78f + 0.12f * abs(sinA))
            drawSmile(bodyCenter, bodyRadius, strokeW, filled = true)
        }
        KoniMood.FAIR -> {
            if (isBlinking) {
                drawClosedEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.12f, strokeW, upward = false)
            } else {
                drawOpenEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.098f, withGlint = false)
            }
            val mouthY = bodyCenter.y + bodyRadius * 0.22f
            drawLine(
                color = KoniPalette.Navy,
                start = Offset(bodyCenter.x - bodyRadius * 0.16f, mouthY),
                end = Offset(bodyCenter.x + bodyRadius * 0.16f, mouthY),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }
        KoniMood.POOR -> {
            drawClosedEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.14f, strokeW, upward = false)
            drawCheeks(bodyCenter, bodyRadius, alpha = 0.68f)
            val oRadius = bodyRadius * (0.088f + 0.016f * (0.5f + 0.5f * sinA))
            drawOMouth(Offset(bodyCenter.x, bodyCenter.y + bodyRadius * 0.23f), oRadius)
        }
        KoniMood.NO_INTERNET -> {
            drawClosedEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.14f, strokeW, upward = false)
            drawFrown(bodyCenter, bodyRadius, strokeW)
        }
        KoniMood.SWITCHED -> {
            drawSwitchedEyebrows(
                centerX = bodyCenter.x,
                eyeOffsetX = eyeOffsetX,
                eyeY = eyeY,
                bodyRadius = bodyRadius,
                strokeWidth = strokeW * 0.85f,
                raiseShift = sinA * bodyRadius * 0.025f,
            )
            val glanceX = sinA * bodyRadius * 0.028f
            if (isBlinking) {
                drawClosedEyes(bodyCenter.x + glanceX, eyeOffsetX, eyeY, bodyRadius * 0.12f, strokeW, upward = false)
            } else {
                drawOpenEyes(bodyCenter.x + glanceX, eyeOffsetX, eyeY, bodyRadius * 0.105f, withGlint = true)
            }
            drawSquiggleMouth(bodyCenter, bodyRadius, strokeW)
        }
        KoniMood.MINI_LOGO -> Unit
    }
}

private fun DrawScope.drawAnimatedSleepZs(
    bodyCenter: Offset,
    bodyRadius: Float,
    phase: Float,
    doubleZ: Boolean,
) {
    val strokeW = bodyRadius * 0.062f
    val floatY = sin((2.0 * PI * phase).toFloat()) * bodyRadius * 0.06f
    val primaryAlpha = (0.78f + 0.22f * sin((2.0 * PI * phase).toFloat())).coerceIn(0.4f, 1f)

    drawSleepZ(
        origin = Offset(
            bodyCenter.x + bodyRadius * 0.82f,
            bodyCenter.y - bodyRadius * 0.94f + floatY,
        ),
        sizePx = bodyRadius * 0.22f,
        strokeWidth = strokeW,
        alpha = primaryAlpha,
    )

    if (doubleZ) {
        val secondaryAlpha = (0.65f + 0.25f * cos((2.0 * PI * phase).toFloat())).coerceIn(0.35f, 1f)
        drawSleepZ(
            origin = Offset(
                bodyCenter.x + bodyRadius * 1.08f,
                bodyCenter.y - bodyRadius * 1.18f - floatY * 0.75f,
            ),
            sizePx = bodyRadius * 0.16f,
            strokeWidth = strokeW * 0.85f,
            alpha = secondaryAlpha,
        )
    }
}

private fun DrawScope.drawOpenEyes(
    centerX: Float,
    eyeOffsetX: Float,
    eyeY: Float,
    eyeRadius: Float,
    withGlint: Boolean,
) {
    listOf(-1f, 1f).forEach { dir ->
        val eyeCenter = Offset(centerX + dir * eyeOffsetX, eyeY)
        drawCircle(color = KoniPalette.Navy, radius = eyeRadius, center = eyeCenter)
        if (withGlint) {
            drawCircle(
                color = Color.White,
                radius = eyeRadius * 0.34f,
                center = Offset(eyeCenter.x - eyeRadius * 0.28f, eyeCenter.y - eyeRadius * 0.28f),
            )
        }
    }
}

private fun DrawScope.drawClosedEyes(
    centerX: Float,
    eyeOffsetX: Float,
    eyeY: Float,
    halfWidth: Float,
    strokeWidth: Float,
    upward: Boolean,
) {
    val curveDelta = if (upward) -halfWidth * 0.85f else halfWidth * 0.70f
    listOf(-1f, 1f).forEach { dir ->
        val cx = centerX + dir * eyeOffsetX
        val path = Path().apply {
            moveTo(cx - halfWidth, eyeY)
            quadToSafe(cx - halfWidth, eyeY, cx, eyeY + curveDelta, cx + halfWidth, eyeY)
        }
        drawPath(
            path = path,
            color = KoniPalette.Navy,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawCheeks(
    bodyCenter: Offset,
    bodyRadius: Float,
    alpha: Float = 0.72f,
) {
    val cheekY = bodyCenter.y + bodyRadius * 0.08f
    val cheekOffsetX = bodyRadius * 0.48f
    val cheekW = bodyRadius * 0.22f
    val cheekH = bodyRadius * 0.12f
    listOf(-1f, 1f).forEach { dir ->
        drawOval(
            color = KoniPalette.Cheek.copy(alpha = alpha.coerceIn(0f, 1f)),
            topLeft = Offset(bodyCenter.x + dir * cheekOffsetX - cheekW / 2f, cheekY - cheekH / 2f),
            size = Size(cheekW, cheekH),
        )
    }
}

private fun DrawScope.drawSmile(
    bodyCenter: Offset,
    bodyRadius: Float,
    strokeWidth: Float,
    filled: Boolean,
) {
    val mouthY = bodyCenter.y + bodyRadius * 0.16f
    val halfW = bodyRadius * 0.22f
    val path = Path().apply {
        moveTo(bodyCenter.x - halfW, mouthY)
        quadToSafe(
            bodyCenter.x - halfW,
            mouthY,
            bodyCenter.x,
            mouthY + bodyRadius * 0.22f,
            bodyCenter.x + halfW,
            mouthY,
        )
        if (filled) close()
    }
    if (filled) {
        drawPath(path = path, color = KoniPalette.Navy)
    } else {
        drawPath(
            path = path,
            color = KoniPalette.Navy,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawFrown(bodyCenter: Offset, bodyRadius: Float, strokeWidth: Float) {
    val mouthY = bodyCenter.y + bodyRadius * 0.28f
    val halfW = bodyRadius * 0.18f
    val path = Path().apply {
        moveTo(bodyCenter.x - halfW, mouthY)
        quadToSafe(
            bodyCenter.x - halfW,
            mouthY,
            bodyCenter.x,
            mouthY - bodyRadius * 0.14f,
            bodyCenter.x + halfW,
            mouthY,
        )
    }
    drawPath(
        path = path,
        color = KoniPalette.Navy,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawOMouth(center: Offset, radius: Float) {
    drawOval(
        color = KoniPalette.Navy,
        topLeft = Offset(center.x - radius, center.y - radius * 0.88f),
        size = Size(radius * 2f, radius * 1.76f),
    )
}

private fun DrawScope.drawSwitchedEyebrows(
    centerX: Float,
    eyeOffsetX: Float,
    eyeY: Float,
    bodyRadius: Float,
    strokeWidth: Float,
    raiseShift: Float = 0f,
) {
    val halfBrow = bodyRadius * 0.15f
    val leftCx = centerX - eyeOffsetX
    drawLine(
        color = KoniPalette.Navy,
        start = Offset(leftCx - halfBrow, eyeY - bodyRadius * 0.23f - raiseShift),
        end = Offset(leftCx + halfBrow, eyeY - bodyRadius * 0.28f - raiseShift),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )
    val rightCx = centerX + eyeOffsetX
    drawLine(
        color = KoniPalette.Navy,
        start = Offset(rightCx - halfBrow, eyeY - bodyRadius * 0.16f + raiseShift * 0.4f),
        end = Offset(rightCx + halfBrow, eyeY - bodyRadius * 0.24f + raiseShift * 0.4f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawSquiggleMouth(
    bodyCenter: Offset,
    bodyRadius: Float,
    strokeWidth: Float,
) {
    val y = bodyCenter.y + bodyRadius * 0.22f
    val w = bodyRadius * 0.24f
    val h = bodyRadius * 0.08f
    val path = Path().apply {
        moveTo(bodyCenter.x - w, y + h * 0.4f)
        cubicTo(
            bodyCenter.x - w * 0.4f, y - h,
            bodyCenter.x + w * 0.4f, y + h,
            bodyCenter.x + w, y - h * 0.4f,
        )
    }
    drawPath(
        path = path,
        color = KoniPalette.Navy,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawSleepZ(
    origin: Offset,
    sizePx: Float,
    strokeWidth: Float,
    alpha: Float = 1f,
) {
    val path = Path().apply {
        moveTo(origin.x, origin.y)
        lineTo(origin.x + sizePx, origin.y)
        lineTo(origin.x, origin.y + sizePx)
        lineTo(origin.x + sizePx, origin.y + sizePx)
    }
    drawPath(
        path = path,
        color = KoniPalette.Navy.copy(alpha = alpha),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawMiniLogo() {
    val minDim = size.minDimension
    val badgeRadius = minDim * 0.35f
    val badgeCenter = Offset(minDim * 0.42f, minDim * 0.57f)

    drawCircle(
        color = KoniPalette.MiniLogoOrange,
        radius = badgeRadius,
        center = badgeCenter,
    )

    val eyeRadius = badgeRadius * 0.135f
    val eyeOffsetX = badgeRadius * 0.28f
    val eyeY = badgeCenter.y + badgeRadius * 0.02f
    drawCircle(KoniPalette.Navy, eyeRadius, Offset(badgeCenter.x - eyeOffsetX, eyeY))
    drawCircle(KoniPalette.Navy, eyeRadius, Offset(badgeCenter.x + eyeOffsetX, eyeY))

    val arcOrigin = Offset(minDim * 0.56f, minDim * 0.40f)
    val arcStroke = minDim * 0.068f
    listOf(0.22f, 0.36f).forEach { factor ->
        val r = minDim * factor
        drawArc(
            color = KoniPalette.Navy,
            startAngle = -85f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = Offset(arcOrigin.x - r, arcOrigin.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = arcStroke, cap = StrokeCap.Round),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun KoniAvatarPreview() {
    KoniAvatar(mood = KoniMood.WAVE, size = 140.dp)
}
