package com.radioleonida.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.radioleonida.app.R

object DeckColors {
    val ChassisDark = Color(0xFF131519)
    val ChassisPanel = Color(0xFF1C1F26)
    val ChassisHighlight = Color(0xFF333944)
    val GlassBg = Color(0xFF0A0D10)
    val GlassBezel = Color(0xFF282D37)
    val VfdAmber = Color(0xFFFFB347)
    val VfdMint = Color(0xFF38E8C6)
    val NeedleCoral = Color(0xFFFF4B3E)
    val Ivory = Color(0xFFEAE4D7)
    val LabelMuted = Color(0xFF9EA4B0)
    val Screw = Color(0xFF454C59)
    val KeyFace = Color(0xFF22262E)
    val KeyFacePressed = Color(0xFF171A20)
    val ErrorBg = Color(0xFF291412)
}

val FontChakra = FontFamily(
    Font(R.font.chakra_petch_semibold, FontWeight.SemiBold),
    Font(R.font.chakra_petch_bold, FontWeight.Bold)
)

val FontCondensed = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold)
)

val FontMono = FontFamily(
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_mono_bold, FontWeight.Bold)
)

val FontBody = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold)
)

private val RadioColorScheme = darkColorScheme(
    primary = DeckColors.NeedleCoral,
    secondary = DeckColors.VfdAmber,
    tertiary = DeckColors.VfdMint,
    background = DeckColors.ChassisDark,
    surface = DeckColors.ChassisPanel,
    onPrimary = Color.White,
    onSecondary = DeckColors.GlassBg,
    onBackground = DeckColors.Ivory,
    onSurface = DeckColors.Ivory
)

@Composable
fun RadioLeonidaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RadioColorScheme,
        content = content
    )
}
