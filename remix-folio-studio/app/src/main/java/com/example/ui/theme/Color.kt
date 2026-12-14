package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.model.DocumentFormat

// Warm Editorial Studio - Light
val AlabasterBg = Color(0xFFFAF8F5)
val BondPaperSurface = Color(0xFFFFFFFF)
val WarmLinenSurfaceVar = Color(0xFFF2EDE4)
val VermilionPrimary = Color(0xFFD9381E)
val VermilionContainer = Color(0xFFFCE6E1)
val OnVermilionContainer = Color(0xFF7A190A)
val DraftingCobalt = Color(0xFF1D4ED8)
val CobaltContainer = Color(0xFFE0E7FF)
val OchreTertiary = Color(0xFFB45309)
val OchreContainer = Color(0xFFFEF3C7)
val CharcoalInk = Color(0xFF18181B)
val WarmStone = Color(0xFF57534E)
val PaperOutline = Color(0xFFD6CFC4)
val HairlineOutline = Color(0xFFE8E2D8)

// Drafting Darkroom - Dark
val DarkroomBg = Color(0xFF121215)
val ObsidianSurface = Color(0xFF1B1B20)
val SlateSurfaceVar = Color(0xFF26262E)
val CoralPrimaryDark = Color(0xFFFF6347)
val CoralContainerDark = Color(0xFF4D1A12)
val OnCoralContainerDark = Color(0xFFFFDAD2)
val CobaltDark = Color(0xFF93B4FF)
val CobaltContainerDark = Color(0xFF1C2D63)
val AmberDark = Color(0xFFF5B74C)
val AmberContainerDark = Color(0xFF4A3208)
val IvoryInk = Color(0xFFF4F1EA)
val MutedStoneDark = Color(0xFFA8A29E)
val DarkOutline = Color(0xFF3E3D46)
val DarkHairline = Color(0xFF2B2B33)

// Semantic Format Badge Palette
fun formatBadgeColor(format: DocumentFormat): Color = when (format) {
    DocumentFormat.PDF -> Color(0xFFD9381E)
    DocumentFormat.RICH_DOC -> Color(0xFF9A3412)
    DocumentFormat.DOCX -> Color(0xFF1D4ED8)
    DocumentFormat.MARKDOWN -> Color(0xFF047857)
    DocumentFormat.CSV -> Color(0xFF0F766E)
    DocumentFormat.HTML -> Color(0xFFB45309)
    DocumentFormat.TEXT -> Color(0xFF475569)
}

fun formatBadgeContainer(format: DocumentFormat): Color = when (format) {
    DocumentFormat.PDF -> Color(0xFFFCE6E1)
    DocumentFormat.RICH_DOC -> Color(0xFFFFEDD5)
    DocumentFormat.DOCX -> Color(0xFFDBEAFE)
    DocumentFormat.MARKDOWN -> Color(0xFFD1FAE5)
    DocumentFormat.CSV -> Color(0xFFCCFBF1)
    DocumentFormat.HTML -> Color(0xFFFEF3C7)
    DocumentFormat.TEXT -> Color(0xFFE2E8F0)
}
