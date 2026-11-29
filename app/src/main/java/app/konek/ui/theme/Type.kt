package app.konek.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp
import app.konek.R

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

/**
 * Balanced line breaking: a two- or three-line block breaks into even lines instead of
 * leaving one orphan word at the end. Display, headline and title roles already carry it;
 * apply it to short centered or supporting body copy.
 */
fun TextStyle.balanced(): TextStyle = copy(lineBreak = LineBreak.Heading)

/**
 * Joins metadata parts with " · ". The dot stays on the line it ends and numbers stay with
 * their neighbours ([glueNumbers]), so a wrapped line reads "10:54 PM · 1240 ms ·" /
 * "18.4 KB · 12.4 s" and never splits "1240 ms" or starts with a dot.
 */
fun metaLine(vararg parts: String?): String =
    parts.filterNot { it.isNullOrBlank() }.joinToString(MetaSeparator) { glueNumbers(it!!) }

/** No-break space before the dot, normal space after it: lines break after a separator. */
private const val MetaSeparator = "\u00A0· "

private val SpaceNextToDigit = Regex("(?<=\\d) | (?=\\d)")

/**
 * Turns the spaces on either side of a number into no-break spaces ("Score 44", "96 ms",
 * "11:58 PM"), so a wrap never strands a number away from its label or unit.
 */
fun glueNumbers(text: String): String = text.replace(SpaceNextToDigit, "\u00A0")

/** Replaces ordinary spaces with no-break spaces so the phrase never wraps internally. */
fun keepTogether(text: String): String = text.replace(' ', '\u00A0')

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

/** Same as [jakarta] with balanced line breaking, for roles that are headings. */
private fun heading(
    weight: FontWeight,
    size: Int,
    line: Int,
    tracking: Double = 0.0,
    tnum: Boolean = false
) = jakarta(weight, size, line, tracking, tnum).balanced()

/**
 * Material 3 type roles. Styles carry no color: text inherits `LocalContentColor`
 * (ink on neutral layers, `on*Field` on verdict fields) so dark mode works.
 *
 * - display*: score and dBm numerals (tabular).
 * - headlineLarge: the verdict sentence. headlineMedium: screen titles.
 * - title*: section and row titles. body*: reading text. label*: buttons, chips, captions.
 *
 * Display, headline and title roles use balanced line breaking (`LineBreak.Heading`) so a
 * wrapped heading never strands a single word on its last line.
 */
val KonekTypography = Typography(
    displayLarge = heading(FontWeight.ExtraBold, 64, 64, -2.0, tnum = true),
    displayMedium = heading(FontWeight.ExtraBold, 48, 52, -1.4, tnum = true),
    displaySmall = heading(FontWeight.ExtraBold, 36, 40, -0.8, tnum = true),
    headlineLarge = heading(FontWeight.ExtraBold, 30, 36, -0.6),
    headlineMedium = heading(FontWeight.ExtraBold, 26, 32, -0.5),
    headlineSmall = heading(FontWeight.Bold, 22, 28, -0.2),
    titleLarge = heading(FontWeight.Bold, 19, 26, -0.2),
    titleMedium = heading(FontWeight.SemiBold, 16, 22),
    titleSmall = heading(FontWeight.SemiBold, 14, 20),
    bodyLarge = jakarta(FontWeight.Normal, 16, 24),
    bodyMedium = jakarta(FontWeight.Normal, 14, 20),
    bodySmall = jakarta(FontWeight.Normal, 12, 16),
    labelLarge = jakarta(FontWeight.Bold, 15, 20),
    labelMedium = jakarta(FontWeight.SemiBold, 13, 18),
    labelSmall = jakarta(FontWeight.SemiBold, 11, 14, 0.3)
)
