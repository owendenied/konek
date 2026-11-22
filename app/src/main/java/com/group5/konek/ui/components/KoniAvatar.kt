package com.group5.konek.ui.components

import android.content.Context
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest

/**
 * Visual states of Koni, the Konek mascot, backed by animated GIF and PNG
 * assets in `app/src/main/assets/koni/`.
 */
enum class KoniMood(
    val assetFileName: String,
    val contentDescriptionText: String,
) {
    WAVE("koni_wave.gif", "Koni waving cheerfully"),
    CHECKING("koni_checking.gif", "Koni checking connection"),
    GOOD("koni_good.gif", "Koni happy with good connection"),
    FAIR("koni_fair.gif", "Koni neutral with fair connection"),
    POOR("koni_poor.gif", "Koni sleepy with poor connection"),
    NO_INTERNET("koni_no_internet.gif", "Koni sad with no internet"),
    SWITCHED("koni_switched.gif", "Koni puzzled after network switch"),
    HOT_COLD("koni_hot_cold.gif", "Koni sensing signal strength"),
    MINI_LOGO("koni_mini_logo.png", "Konek mini mascot badge"),
    ;

    val assetUri: String
        get() = "file:///android_asset/koni/$assetFileName"
}

private object KoniPalette {
    val Navy = Color(0xFF182235)
    val Cheek = Color(0xFFF29D87)
    val Shadow = Color(0x18182235)
    val PeachBody = Color(0xFFF8B890)
    val PeachAura = Color(0xFFFCE8DC)
    val GoodBody = Color(0xFFA8E3C6)
    val CreamAura = Color(0xFFFAF6F0)
    val FairBody = Color(0xFFFBE192)
    val PoorBody = Color(0xFFF6B2A2)
    val NoInternetBody = Color(0xFFDBD9EC)
    val NoInternetAura = Color(0xFFEAE8F5)
    val SwitchedBody = Color(0xFFFBE69B)
    val SwitchedAura = Color(0xFFFBF0CB)
    val HotColdBody = Color(0xFFF1BC9B)
    val HotColdAura = Color(0xFFF6DEC9)
    val MiniLogoOrange = Color(0xFFEB8046)
}

private object KoniImageLoaderHolder {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: buildImageLoader(context.applicationContext).also { instance = it }
        }
    }

    private fun buildImageLoader(appContext: Context): ImageLoader {
        return ImageLoader.Builder(appContext)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }
}

/**
 * Renders Koni for the requested [mood] using Coil `AsyncImage` from
 * `file:///android_asset/koni/` with animated GIF support, falling back to a
 * Compose `Canvas` illustration in inspection mode or while loading/on error.
 */
@Composable
fun KoniAvatar(
    mood: KoniMood,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
) {
    val isInspection = LocalInspectionMode.current
    val shape = if (mood == KoniMood.MINI_LOGO) RectangleShape else RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .semantics {
                contentDescription = mood.contentDescriptionText
                role = Role.Image
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isInspection) {
            KoniCanvasFallback(mood = mood, modifier = Modifier.fillMaxSize())
            return@Box
        }

        val context = LocalContext.current
        val imageLoader = remember(context) { KoniImageLoaderHolder.get(context) }
        val request = remember(context, mood) {
            ImageRequest.Builder(context)
                .data(mood.assetUri)
                .crossfade(true)
                .build()
        }
        var imageState by remember(mood) {
            mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
        }

        val showFallback = imageState !is AsyncImagePainter.State.Success
        if (showFallback) {
            KoniCanvasFallback(mood = mood, modifier = Modifier.fillMaxSize())
        }

        AsyncImage(
            model = request,
            imageLoader = imageLoader,
            contentDescription = mood.contentDescriptionText,
            contentScale = ContentScale.Fit,
            onState = { state -> imageState = state },
            modifier = Modifier.fillMaxSize(),
        )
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
    )
}

@Composable
private fun KoniCanvasFallback(
    mood: KoniMood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (mood == KoniMood.MINI_LOGO) {
            drawMiniLogo()
            return@Canvas
        }

        val spec = moodStyle(mood)
        if (spec.showAura) {
            drawCircle(
                color = spec.auraColor,
                radius = size.minDimension * 0.48f,
                center = center,
            )
        }
        if (mood == KoniMood.HOT_COLD) {
            drawHotColdRipples()
        }

        val bodyRadius = size.minDimension * 0.34f
        val bodyCenter = Offset(center.x, center.y - size.minDimension * 0.02f)

        if (mood == KoniMood.WAVE) {
            drawWavingArm(bodyCenter = bodyCenter, bodyRadius = bodyRadius, color = spec.bodyColor)
        }

        drawKoniBody(bodyCenter = bodyCenter, bodyRadius = bodyRadius, bodyColor = spec.bodyColor)
        drawMoodExpression(mood = mood, bodyCenter = bodyCenter, bodyRadius = bodyRadius)
    }
}

private data class KoniStyleSpec(
    val bodyColor: Color,
    val auraColor: Color,
    val showAura: Boolean,
)

private fun moodStyle(mood: KoniMood): KoniStyleSpec = when (mood) {
    KoniMood.WAVE -> KoniStyleSpec(KoniPalette.PeachBody, KoniPalette.PeachAura, true)
    KoniMood.CHECKING -> KoniStyleSpec(KoniPalette.PeachBody, KoniPalette.PeachAura, true)
    KoniMood.GOOD -> KoniStyleSpec(KoniPalette.GoodBody, KoniPalette.CreamAura, false)
    KoniMood.FAIR -> KoniStyleSpec(KoniPalette.FairBody, KoniPalette.CreamAura, false)
    KoniMood.POOR -> KoniStyleSpec(KoniPalette.PoorBody, KoniPalette.CreamAura, false)
    KoniMood.NO_INTERNET -> KoniStyleSpec(KoniPalette.NoInternetBody, KoniPalette.NoInternetAura, true)
    KoniMood.SWITCHED -> KoniStyleSpec(KoniPalette.SwitchedBody, KoniPalette.SwitchedAura, true)
    KoniMood.HOT_COLD -> KoniStyleSpec(KoniPalette.HotColdBody, KoniPalette.HotColdAura, true)
    KoniMood.MINI_LOGO -> KoniStyleSpec(KoniPalette.MiniLogoOrange, KoniPalette.CreamAura, false)
}

private fun DrawScope.drawHotColdRipples() {
    val strokeWidth = size.minDimension * 0.015f
    drawCircle(
        color = KoniPalette.HotColdBody.copy(alpha = 0.25f),
        radius = size.minDimension * 0.42f,
        center = center,
        style = Stroke(width = strokeWidth),
    )
    drawCircle(
        color = KoniPalette.HotColdBody.copy(alpha = 0.14f),
        radius = size.minDimension * 0.47f,
        center = center,
        style = Stroke(width = strokeWidth),
    )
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
) {
    val armPath = Path().apply {
        val sx = bodyCenter.x + bodyRadius * 0.80f
        val sy = bodyCenter.y - bodyRadius * 0.18f
        moveTo(sx, sy)
        quadToSafe(
            startX = sx,
            startY = sy,
            controlX = bodyCenter.x + bodyRadius * 1.18f,
            controlY = bodyCenter.y - bodyRadius * 0.30f,
            endX = bodyCenter.x + bodyRadius * 1.16f,
            endY = bodyCenter.y - bodyRadius * 0.62f,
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
    drawOval(
        color = KoniPalette.Shadow,
        topLeft = Offset(
            bodyCenter.x - bodyRadius * 0.72f,
            bodyCenter.y + bodyRadius * 1.06f,
        ),
        size = Size(bodyRadius * 1.44f, bodyRadius * 0.16f),
    )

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
            color = Color.White.copy(alpha = 0.42f),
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
) {
    val eyeOffsetX = bodyRadius * 0.30f
    val eyeY = bodyCenter.y - bodyRadius * 0.08f
    val strokeW = bodyRadius * 0.09f

    when (mood) {
        KoniMood.WAVE, KoniMood.HOT_COLD -> {
            drawOpenEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.11f, withGlint = true)
            drawCheeks(bodyCenter, bodyRadius)
            drawSmile(bodyCenter, bodyRadius, strokeW, filled = false)
        }
        KoniMood.CHECKING -> {
            drawClosedEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.14f, strokeW, upward = false)
            drawCheeks(bodyCenter, bodyRadius)
            drawOMouth(Offset(bodyCenter.x, bodyCenter.y + bodyRadius * 0.24f), bodyRadius * 0.11f)
        }
        KoniMood.GOOD -> {
            drawClosedEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.14f, strokeW, upward = true)
            drawCheeks(bodyCenter, bodyRadius)
            drawSmile(bodyCenter, bodyRadius, strokeW, filled = true)
        }
        KoniMood.FAIR -> {
            drawOpenEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.10f, withGlint = false)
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
            drawCheeks(bodyCenter, bodyRadius)
            drawOMouth(Offset(bodyCenter.x, bodyCenter.y + bodyRadius * 0.24f), bodyRadius * 0.10f)
            drawSleepZ(
                origin = Offset(bodyCenter.x + bodyRadius * 0.85f, bodyCenter.y - bodyRadius * 0.92f),
                sizePx = bodyRadius * 0.22f,
                strokeWidth = strokeW * 0.65f,
            )
            drawSleepZ(
                origin = Offset(bodyCenter.x + bodyRadius * 1.10f, bodyCenter.y - bodyRadius * 1.15f),
                sizePx = bodyRadius * 0.16f,
                strokeWidth = strokeW * 0.55f,
            )
        }
        KoniMood.NO_INTERNET -> {
            drawClosedEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.14f, strokeW, upward = false)
            drawFrown(bodyCenter, bodyRadius, strokeW)
            drawSleepZ(
                origin = Offset(bodyCenter.x + bodyRadius * 0.88f, bodyCenter.y - bodyRadius * 0.98f),
                sizePx = bodyRadius * 0.24f,
                strokeWidth = strokeW * 0.7f,
            )
        }
        KoniMood.SWITCHED -> {
            drawSwitchedEyebrows(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius, strokeW * 0.85f)
            drawOpenEyes(bodyCenter.x, eyeOffsetX, eyeY, bodyRadius * 0.105f, withGlint = true)
            drawSquiggleMouth(bodyCenter, bodyRadius, strokeW)
        }
        KoniMood.MINI_LOGO -> Unit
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

private fun DrawScope.drawCheeks(bodyCenter: Offset, bodyRadius: Float) {
    val cheekY = bodyCenter.y + bodyRadius * 0.08f
    val cheekOffsetX = bodyRadius * 0.48f
    val cheekW = bodyRadius * 0.22f
    val cheekH = bodyRadius * 0.12f
    listOf(-1f, 1f).forEach { dir ->
        drawOval(
            color = KoniPalette.Cheek.copy(alpha = 0.72f),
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
        topLeft = Offset(center.x - radius, center.y - radius * 0.85f),
        size = Size(radius * 2f, radius * 1.7f),
    )
}

private fun DrawScope.drawSwitchedEyebrows(
    centerX: Float,
    eyeOffsetX: Float,
    eyeY: Float,
    bodyRadius: Float,
    strokeWidth: Float,
) {
    val halfBrow = bodyRadius * 0.15f
    val leftCx = centerX - eyeOffsetX
    drawLine(
        color = KoniPalette.Navy,
        start = Offset(leftCx - halfBrow, eyeY - bodyRadius * 0.24f),
        end = Offset(leftCx + halfBrow, eyeY - bodyRadius * 0.28f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )
    val rightCx = centerX + eyeOffsetX
    drawLine(
        color = KoniPalette.Navy,
        start = Offset(rightCx - halfBrow, eyeY - bodyRadius * 0.16f),
        end = Offset(rightCx + halfBrow, eyeY - bodyRadius * 0.24f),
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

private fun DrawScope.drawSleepZ(origin: Offset, sizePx: Float, strokeWidth: Float) {
    val path = Path().apply {
        moveTo(origin.x, origin.y)
        lineTo(origin.x + sizePx, origin.y)
        lineTo(origin.x, origin.y + sizePx)
        lineTo(origin.x + sizePx, origin.y + sizePx)
    }
    drawPath(
        path = path,
        color = KoniPalette.Navy,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawMiniLogo() {
    val minDim = size.minDimension
    val badgeRadius = minDim * 0.36f
    val badgeCenter = Offset(minDim * 0.42f, minDim * 0.56f)

    drawCircle(
        color = KoniPalette.MiniLogoOrange,
        radius = badgeRadius,
        center = badgeCenter,
    )

    val eyeRadius = badgeRadius * 0.13f
    val eyeOffsetX = badgeRadius * 0.28f
    val eyeY = badgeCenter.y + badgeRadius * 0.02f
    drawCircle(KoniPalette.Navy, eyeRadius, Offset(badgeCenter.x - eyeOffsetX, eyeY))
    drawCircle(KoniPalette.Navy, eyeRadius, Offset(badgeCenter.x + eyeOffsetX, eyeY))

    val arcOrigin = Offset(minDim * 0.56f, minDim * 0.40f)
    val arcStroke = minDim * 0.07f
    listOf(0.24f, 0.39f).forEach { factor ->
        val r = minDim * factor
        drawArc(
            color = KoniPalette.Navy,
            startAngle = -85f,
            sweepAngle = 75f,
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
