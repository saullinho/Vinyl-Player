package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.TurntableTheme

@Immutable
data class TurntablePalette(
  val theme: TurntableTheme,
  val isLightTheme: Boolean,
  val studioBackground: Color,
  val studioBackgroundBottom: Color,
  val cardSurface: Color,
  val cardSurfaceElevated: Color,
  val cardBorder: Color,
  val primaryText: Color,
  val secondaryText: Color,
  val accent: Color,
  val onAccent: Color,
  val secondaryAccent: Color,
  val controlPillContainer: Color,
  val controlPillContent: Color,
  val controlPillSecondary: Color,
  val platterShadow: Color,
  val tonearmBase: Color,
  val tonearmMetalLight: Color,
  val tonearmMetalDark: Color,
  val headshellColor: Color,
  val stylusGlow: Color,
  val heartFavoriteColor: Color,
  val themeDotColor: Color,
  val paperLabelBg: Color = Color(0xFFD5DCE1),
  val paperLabelText: Color = Color(0xFF17181B),
  val paperLabelSecondary: Color = Color(0xFF535961),
  val isEink: Boolean = false,
)

/**
 * Converts any RGB color into calibrated warm monochrome e-ink luminance while preserving alpha.
 */
fun Color.toEinkGrayscale(): Color {
  val lum = (red * 0.299f + green * 0.587f + blue * 0.114f).coerceIn(0f, 1f)
  // Slight warm e-ink paper tint matching #D9D8D1 highlights and #1A1A1A ink
  val r = (lum * 0.96f + 0.04f * lum).coerceIn(0f, 1f)
  val g = (lum * 0.955f + 0.04f * lum).coerceIn(0f, 1f)
  val b = (lum * 0.92f + 0.035f * lum).coerceIn(0f, 1f)
  return Color(red = r, green = g, blue = b, alpha = alpha)
}

fun paletteFor(theme: TurntableTheme): TurntablePalette =
  when (theme) {
    // 1. Preto moderno (padrão): fundo cinza-chumbo liso e minimalista (#2B2B2D)
    TurntableTheme.MODERN_BLACK ->
      TurntablePalette(
        theme = theme,
        isLightTheme = false,
        studioBackground = Color(0xFF2E2E31),
        studioBackgroundBottom = Color(0xFF232325),
        cardSurface = Color(0xFF343438),
        cardSurfaceElevated = Color(0xFF404045),
        cardBorder = Color(0xFF4C4C52),
        primaryText = Color(0xFFF3F3F5),
        secondaryText = Color(0xFFA2A3A8),
        accent = Color(0xFFF0F0F2),
        onAccent = Color(0xFF1E1E20),
        secondaryAccent = Color(0xFFB5B6BC),
        controlPillContainer = Color(0xFF38383C),
        controlPillContent = Color(0xFFF3F3F5),
        controlPillSecondary = Color(0xFF2B2B2E),
        platterShadow = Color(0x99000000),
        tonearmBase = Color(0xFF202022),
        tonearmMetalLight = Color(0xFFE0E3E8),
        tonearmMetalDark = Color(0xFF91969F),
        headshellColor = Color(0xFF1D1D20),
        stylusGlow = Color(0xFFD8DCE3),
        heartFavoriteColor = Color(0xFFFF5C6C),
        themeDotColor = Color(0xFF444449),
      )

    // 2. Branco minimalista: fundo cinza muito claro liso, disco preto, textos escuros
    TurntableTheme.MINIMAL_WHITE ->
      TurntablePalette(
        theme = theme,
        isLightTheme = true,
        studioBackground = Color(0xFFF0F0F3),
        studioBackgroundBottom = Color(0xFFE3E3E7),
        cardSurface = Color(0xFFFFFFFF),
        cardSurfaceElevated = Color(0xFFE8E8ED),
        cardBorder = Color(0xFFD3D3DA),
        primaryText = Color(0xFF18181B),
        secondaryText = Color(0xFF666770),
        accent = Color(0xFF1D1D20),
        onAccent = Color(0xFFFFFFFF),
        secondaryAccent = Color(0xFF4A4B53),
        controlPillContainer = Color(0xFFFFFFFF),
        controlPillContent = Color(0xFF18181B),
        controlPillSecondary = Color(0xFFE5E5EA),
        platterShadow = Color(0x45000000),
        tonearmBase = Color(0xFF2E2F34),
        tonearmMetalLight = Color(0xFFD9DCE2),
        tonearmMetalDark = Color(0xFF7D828C),
        headshellColor = Color(0xFF232428),
        stylusGlow = Color(0xFF35373E),
        heartFavoriteColor = Color(0xFFE5485A),
        themeDotColor = Color(0xFFD4D5DC),
      )

    // 3. Madeira clássico: apenas cor de fundo marrom-escuro plano e acentos amadeirados (sem textura)
    TurntableTheme.CLASSIC_WOOD ->
      TurntablePalette(
        theme = theme,
        isLightTheme = false,
        studioBackground = Color(0xFF312017),
        studioBackgroundBottom = Color(0xFF23160F),
        cardSurface = Color(0xFF3B271C),
        cardSurfaceElevated = Color(0xFF4A3224),
        cardBorder = Color(0xFF5D4030),
        primaryText = Color(0xFFF6EFE8),
        secondaryText = Color(0xFFC7AD9B),
        accent = Color(0xFFD4975E),
        onAccent = Color(0xFF211309),
        secondaryAccent = Color(0xFFB87846),
        controlPillContainer = Color(0xFF422C20),
        controlPillContent = Color(0xFFF6EFE8),
        controlPillSecondary = Color(0xFF322017),
        platterShadow = Color(0xAA0C0603),
        tonearmBase = Color(0xFF1E130D),
        tonearmMetalLight = Color(0xFFE5C9A8),
        tonearmMetalDark = Color(0xFF9C7B5C),
        headshellColor = Color(0xFF23160E),
        stylusGlow = Color(0xFFD4975E),
        heartFavoriteColor = Color(0xFFFF6D5E),
        themeDotColor = Color(0xFFD4975E),
      )

    // 4. Retrô anos 70: fundo laranja-queimado/mostarda liso e acentos creme (sem textura)
    TurntableTheme.RETRO_70S ->
      TurntablePalette(
        theme = theme,
        isLightTheme = false,
        studioBackground = Color(0xFFB95A27),
        studioBackgroundBottom = Color(0xFF9A461B),
        cardSurface = Color(0xFF924319),
        cardSurfaceElevated = Color(0xFFA64F20),
        cardBorder = Color(0xFFD17746),
        primaryText = Color(0xFFFAF0DE),
        secondaryText = Color(0xFFEED3B4),
        accent = Color(0xFFF6E7C8),
        onAccent = Color(0xFF2E170A),
        secondaryAccent = Color(0xFFE5B869),
        controlPillContainer = Color(0xFF833A14),
        controlPillContent = Color(0xFFFAF0DE),
        controlPillSecondary = Color(0xFF72310F),
        platterShadow = Color(0x881C0B04),
        tonearmBase = Color(0xFF2C170C),
        tonearmMetalLight = Color(0xFFEAE1D0),
        tonearmMetalDark = Color(0xFF9F8F79),
        headshellColor = Color(0xFF28150C),
        stylusGlow = Color(0xFFF6E7C8),
        heartFavoriteColor = Color(0xFFFFD8A8),
        themeDotColor = Color(0xFFF6E7C8),
      )

    // 5. Painel E-ink: papel eletrônico quente (#D9D8D1), tinta fosca (#1A1A1A) e 3 tons de cinza
    TurntableTheme.EINK_PANEL ->
      TurntablePalette(
        theme = theme,
        isLightTheme = true,
        isEink = true,
        studioBackground = Color(0xFFD9D8D1),
        studioBackgroundBottom = Color(0xFFD9D8D1),
        cardSurface = Color(0xFFE3E2DB),
        cardSurfaceElevated = Color(0xFFCECDC5),
        cardBorder = Color(0xFF1A1A1A),
        primaryText = Color(0xFF1A1A1A),
        secondaryText = Color(0xFF4A4A46),
        accent = Color(0xFF1A1A1A),
        onAccent = Color(0xFFD9D8D1),
        secondaryAccent = Color(0xFF6E6E68),
        controlPillContainer = Color(0xFFE3E2DB),
        controlPillContent = Color(0xFF1A1A1A),
        controlPillSecondary = Color(0xFFCBCAC2),
        platterShadow = Color.Transparent,
        tonearmBase = Color(0xFF1A1A1A),
        tonearmMetalLight = Color(0xFF7D7C76),
        tonearmMetalDark = Color(0xFF1A1A1A),
        headshellColor = Color(0xFF1A1A1A),
        stylusGlow = Color.Transparent,
        heartFavoriteColor = Color(0xFF1A1A1A),
        themeDotColor = Color(0xFF1A1A1A),
        paperLabelBg = Color(0xFFE8E7E0),
        paperLabelText = Color(0xFF1A1A1A),
        paperLabelSecondary = Color(0xFF4A4A46),
      )

    // 6. Painel E-ink Escuro: fundo grafite fosco (#171715), tinta papel claro (#E6E5DF) e bordas nítidas
    TurntableTheme.EINK_DARK ->
      TurntablePalette(
        theme = theme,
        isLightTheme = false,
        isEink = true,
        studioBackground = Color(0xFF171715),
        studioBackgroundBottom = Color(0xFF171715),
        cardSurface = Color(0xFF21211E),
        cardSurfaceElevated = Color(0xFF2D2D29),
        cardBorder = Color(0xFFD9D8D1),
        primaryText = Color(0xFFE6E5DF),
        secondaryText = Color(0xFFA7A69E),
        accent = Color(0xFFE6E5DF),
        onAccent = Color(0xFF171715),
        secondaryAccent = Color(0xFF7A7972),
        controlPillContainer = Color(0xFF21211E),
        controlPillContent = Color(0xFFE6E5DF),
        controlPillSecondary = Color(0xFF2C2C28),
        platterShadow = Color.Transparent,
        tonearmBase = Color(0xFFE6E5DF),
        tonearmMetalLight = Color(0xFF8C8B84),
        tonearmMetalDark = Color(0xFFE6E5DF),
        headshellColor = Color(0xFFE6E5DF),
        stylusGlow = Color.Transparent,
        heartFavoriteColor = Color(0xFFE6E5DF),
        themeDotColor = Color(0xFFE6E5DF),
        paperLabelBg = Color(0xFFE8E7E0),
        paperLabelText = Color(0xFF1A1A1A),
        paperLabelSecondary = Color(0xFF4A4A46),
      )
  }
