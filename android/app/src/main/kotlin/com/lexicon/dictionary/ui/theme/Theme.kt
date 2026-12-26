package com.lexicon.dictionary.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.lexicon.dictionary.model.AppAppearance
import com.lexicon.dictionary.model.PartOfSpeech

object LexiconColors {
    val SlateIndigoLight = Color(0xFF2C4A6E)
    val SlateIndigoDark = Color(0xFF7CA6D8)
    val Gold = Color(0xFFB88A47)

    fun posColor(pos: PartOfSpeech): Color = when (pos) {
        PartOfSpeech.NOUN -> Color(0xFF335C8C)
        PartOfSpeech.VERB -> Color(0xFF307A63)
        PartOfSpeech.ADJECTIVE -> Color(0xFF8F5473)
        PartOfSpeech.ADVERB -> Color(0xFF946B38)
    }

    fun headwordFamily(useSerif: Boolean): FontFamily =
        if (useSerif) FontFamily.Serif else FontFamily.SansSerif
}

private val LightColors = lightColorScheme(
    primary = LexiconColors.SlateIndigoLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E3F0),
    onPrimaryContainer = Color(0xFF15283D),
    secondary = Color(0xFF53657A),
    onSecondary = Color.White,
    background = Color(0xFFF3F4F6),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE9ECEF),
    onSurfaceVariant = Color(0xFF4B5563),
    outlineVariant = Color(0xFFD5DAE1)
)

private val DarkColors = darkColorScheme(
    primary = LexiconColors.SlateIndigoDark,
    onPrimary = Color(0xFF0C1D30),
    primaryContainer = Color(0xFF223750),
    onPrimaryContainer = Color(0xFFD4E4F7),
    secondary = Color(0xFFA7B8CC),
    onSecondary = Color(0xFF162436),
    background = Color(0xFF0A0D12),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF151921),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF1F2530),
    onSurfaceVariant = Color(0xFFA3ABB8),
    outlineVariant = Color(0xFF2A313E)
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
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content
    )
}
