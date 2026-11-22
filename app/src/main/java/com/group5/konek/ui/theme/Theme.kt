package com.group5.konek.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val KonekColorScheme = lightColorScheme(
    primary = KonekPrimaryOrange,
    onPrimary = KonekNavy,
    secondary = KonekNavy,
    onSecondary = KonekSurface,
    background = KonekBackground,
    onBackground = KonekNavy,
    surface = KonekSurface,
    onSurface = KonekNavy,
    surfaceVariant = KonekSoftWarmChip,
    onSurfaceVariant = KonekTextMuted,
    outline = KonekBorder,
    error = KonekPoorCoral,
    onError = KonekSurface
)

@Composable
fun KonekTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = KonekColorScheme,
        typography = KonekTypography,
        content = content
    )
}
