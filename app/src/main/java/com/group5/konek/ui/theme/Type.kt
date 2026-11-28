package com.group5.konek.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.group5.konek.R

/** Bundled Plus Jakarta Sans across all five UI weights. */
val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold)
)

/** Applies OpenType tabular numerals (`tnum`) so live metrics never jitter horizontally. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

private fun jakarta(
    weight: FontWeight,
    size: Int,
    line: Int,
    tracking: Double = 0.0,
    tnum: Boolean = false
) = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
    fontFeatureSettings = if (tnum) "tnum" else null
)

/**
 * Material 3 type roles. Styles carry no color: text inherits `LocalContentColor`
 * (ink on neutral layers, `on*Field` on verdict fields) so dark mode works.
 *
 * - display*: score and dBm numerals (tabular).
 * - headlineLarge: the verdict sentence. headlineMedium: screen titles.
 * - title*: section and row titles. body*: reading text. label*: buttons, chips, captions.
 */
val KonekTypography = Typography(
    displayLarge = jakarta(FontWeight.ExtraBold, 64, 64, -2.0, tnum = true),
    displayMedium = jakarta(FontWeight.ExtraBold, 48, 52, -1.4, tnum = true),
    displaySmall = jakarta(FontWeight.ExtraBold, 36, 40, -0.8, tnum = true),
    headlineLarge = jakarta(FontWeight.ExtraBold, 30, 36, -0.6),
    headlineMedium = jakarta(FontWeight.ExtraBold, 26, 32, -0.5),
    headlineSmall = jakarta(FontWeight.Bold, 22, 28, -0.2),
    titleLarge = jakarta(FontWeight.Bold, 19, 26, -0.2),
    titleMedium = jakarta(FontWeight.SemiBold, 16, 22),
    titleSmall = jakarta(FontWeight.SemiBold, 14, 20),
    bodyLarge = jakarta(FontWeight.Normal, 16, 24),
    bodyMedium = jakarta(FontWeight.Normal, 14, 20),
    bodySmall = jakarta(FontWeight.Normal, 12, 16),
    labelLarge = jakarta(FontWeight.Bold, 15, 20),
    labelMedium = jakarta(FontWeight.SemiBold, 13, 18),
    labelSmall = jakarta(FontWeight.SemiBold, 11, 14, 0.3)
)
