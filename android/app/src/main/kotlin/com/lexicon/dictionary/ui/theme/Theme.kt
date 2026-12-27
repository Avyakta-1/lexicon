package com.lexicon.dictionary.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lexicon.dictionary.model.AppAppearance
import com.lexicon.dictionary.model.PartOfSpeech

data class IosPalette(
    val isDark: Boolean,
    val background: Color,          // systemGroupedBackground (#F2F2F7 / #000000)
    val card: Color,                // secondarySystemGroupedBackground (#FFFFFF / #1C1C1E)
    val tertiaryFill: Color,        // tertiarySystemFill (#7676801F / #7676803D)
    val separator: Color,           // opaque-like hairline separator
    val glassSurface: Color,        // translucent floating tab bar / pill fill
    val glassBorder: Color,         // subtle glass rim highlight
    val segmentTrack: Color,        // UISegmentedControl background track
    val segmentThumb: Color,        // UISegmentedControl active thumb
    val accent: Color,              // Slate Indigo
    val gold: Color,                // Editorial warm brass
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color
)

private val LightIosPalette = IosPalette(
    isDark = false,
    background = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    tertiaryFill = Color(0x1F767680),
    separator = Color(0x213C3C43),
    glassSurface = Color(0xEBFFFFFF),
    glassBorder = Color(0x1A000000),
    segmentTrack = Color(0x1F767680),
    segmentThumb = Color(0xFFFFFFFF),
    accent = Color(0xFF2C4A6E),
    gold = Color(0xFFB88A47),
    label = Color(0xFF000000),
    secondaryLabel = Color(0x993C3C43),
    tertiaryLabel = Color(0x4D3C3C43)
)

private val DarkIosPalette = IosPalette(
    isDark = true,
    background = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    tertiaryFill = Color(0x3D767680),
    separator = Color(0x2E545458),
    glassSurface = Color(0xE01C1C1E),
    glassBorder = Color(0x26FFFFFF),
    segmentTrack = Color(0x3D767680),
    segmentThumb = Color(0xFF636366),
    accent = Color(0xFF7CA6D8),
    gold = Color(0xFFD1A45E),
    label = Color(0xFFFFFFFF),
    secondaryLabel = Color(0x99EBEBF5),
    tertiaryLabel = Color(0x52EBEBF5)
)

val LocalIosPalette = staticCompositionLocalOf { LightIosPalette }

object LexiconColors {
    val SlateIndigoLight = Color(0xFF2C4A6E)
    val SlateIndigoDark = Color(0xFF7CA6D8)
    val Gold = Color(0xFFB88A47)

    fun posColor(pos: PartOfSpeech, isDark: Boolean = false): Color = when (pos) {
        PartOfSpeech.NOUN -> if (isDark) Color(0xFF7AA7DB) else Color(0xFF335C8C)
        PartOfSpeech.VERB -> if (isDark) Color(0xFF6BC4A6) else Color(0xFF307A63)
        PartOfSpeech.ADJECTIVE -> if (isDark) Color(0xFFC98BA8) else Color(0xFF8F5473)
        PartOfSpeech.ADVERB -> if (isDark) Color(0xFFD1A46B) else Color(0xFF946B38)
    }

    fun headwordFamily(useSerif: Boolean): FontFamily =
        if (useSerif) FontFamily.Serif else FontFamily.SansSerif
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF2C4A6E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E3F0),
    onPrimaryContainer = Color(0xFF15283D),
    secondary = Color(0xFF53657A),
    onSecondary = Color.White,
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF6E6E73),
    outlineVariant = Color(0xFFC6C6C8),
    error = Color(0xFFFF3B30)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7CA6D8),
    onPrimary = Color(0xFF0A1929),
    primaryContainer = Color(0xFF1E3249),
    onPrimaryContainer = Color(0xFFD6E6F8),
    secondary = Color(0xFF9FB4CC),
    onSecondary = Color(0xFF102033),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989F),
    outlineVariant = Color(0xFF38383A),
    error = Color(0xFFFF453A)
)

private val LexiconTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun LexiconTheme(
    appearance: AppAppearance = AppAppearance.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (appearance) {
        AppAppearance.SYSTEM -> isSystemInDarkTheme()
        AppAppearance.LIGHT -> false
        AppAppearance.DARK -> true
    }
    val palette = if (dark) DarkIosPalette else LightIosPalette
    CompositionLocalProvider(LocalIosPalette provides palette) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = LexiconTypography,
            content = content
        )
    }
}
