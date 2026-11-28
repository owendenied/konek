package com.group5.konek.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** Corner and spacing scale shared by every Konek screen. */
object KonekShape {
    /** Full-bleed verdict and thermal fields. */
    val Field = RoundedCornerShape(32.dp)
    /** Grouped list surfaces and sheets. */
    val Group = RoundedCornerShape(24.dp)
    /** Metric tiles, inputs, small cards. */
    val Tile = RoundedCornerShape(18.dp)
    /** Buttons, chips, pills. */
    val Pill = RoundedCornerShape(percent = 50)
}

object KonekSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
    /** Horizontal screen gutter. */
    val gutter = 20.dp
}

object KonekTheme {
    val colors: KonekColors
        @Composable @ReadOnlyComposable get() = LocalKonekColors.current
}

private fun KonekColors.toMaterial(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryField,
        onPrimaryContainer = onPrimaryField,
        secondary = ink,
        onSecondary = background,
        secondaryContainer = surfaceHigh,
        onSecondaryContainer = ink,
        tertiary = cold,
        background = background,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = muted,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surfaceHigh,
        inverseSurface = inverse,
        inverseOnSurface = onInverse,
        outline = outline,
        outlineVariant = outline,
        error = poor,
        onError = if (isDark) onInverse else surface,
        errorContainer = poorField,
        onErrorContainer = onPoorField,
        scrim = scrim
    )
}

private val KonekMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KonekTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) KonekDarkColors else KonekLightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalKonekColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toMaterial(),
            typography = KonekTypography,
            shapes = KonekMaterialShapes,
            content = content
        )
    }
}
