package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FolioLightColors = lightColorScheme(
    primary = VermilionPrimary,
    onPrimary = Color.White,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = OnVermilionContainer,
    secondary = DraftingCobalt,
    onSecondary = Color.White,
    secondaryContainer = CobaltContainer,
    onSecondaryContainer = Color(0xFF102A7A),
    tertiary = OchreTertiary,
    onTertiary = Color.White,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = Color(0xFF632B03),
    background = AlabasterBg,
    onBackground = CharcoalInk,
    surface = BondPaperSurface,
    onSurface = CharcoalInk,
    surfaceVariant = WarmLinenSurfaceVar,
    onSurfaceVariant = WarmStone,
    outline = PaperOutline,
    outlineVariant = HairlineOutline
)

private val FolioDarkColors = darkColorScheme(
    primary = CoralPrimaryDark,
    onPrimary = Color(0xFF2B0702),
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = OnCoralContainerDark,
    secondary = CobaltDark,
    onSecondary = Color(0xFF0A1D54),
    secondaryContainer = CobaltContainerDark,
    onSecondaryContainer = Color(0xFFDCE6FF),
    tertiary = AmberDark,
    onTertiary = Color(0xFF311D00),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFFE5B4),
    background = DarkroomBg,
    onBackground = IvoryInk,
    surface = ObsidianSurface,
    onSurface = IvoryInk,
    surfaceVariant = SlateSurfaceVar,
    onSurfaceVariant = MutedStoneDark,
    outline = DarkOutline,
    outlineVariant = DarkHairline
)

private val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun FolioStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) FolioDarkColors else FolioLightColors,
        typography = Typography,
        shapes = FolioShapes,
        content = content
    )
}
