package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TraomColorPalette(
  val isDark: Boolean,
  val background: Color,
  val surface: Color,
  val surfaceElevated: Color,
  val border: Color,
  val gold: Color,
  val goldSoft: Color,
  val onGold: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val disabledFill: Color,
  val disabledText: Color,
  val success: Color,
  val error: Color,
  val warning: Color,
  val info: Color,
  val liquidObsidian: Color,
  val liquidOrbGold: Color,
  val liquidOrbAmber: Color,
  val liquidOrbChampagne: Color,
  val liquidOrbViolet: Color,
  val liquidOrbTwilight: Color,
  val liquidGlassTop: Color,
  val liquidGlassMid: Color,
  val liquidGlassBottom: Color,
  val liquidGlassPhotoOverlayTop: Color,
  val liquidGlassPhotoOverlayMid: Color,
  val liquidGlassPhotoOverlayBottom: Color,
  val liquidSheenHighlight: Color,
  val liquidSpecularBright: Color,
  val liquidSpecularGold: Color,
  val liquidSpecularMuted: Color,
  val liquidPillFill: Color,
  val liquidGoldPillFill: Color,
  val liquidIconWellTop: Color,
  val liquidIconWellBottom: Color,
  val liquidNavFillTop: Color,
  val liquidNavFillBottom: Color,
  val liquidActiveLensTop: Color,
  val liquidActiveLensBottom: Color,
  val liquidRingAmber: Color,
  val liquidRingChampagne: Color,
)

/**
 * Obsidian Black & Champagne Gold dark palette matching the luxury dark Travel Tools design.
 */
val TraomDarkPalette =
  TraomColorPalette(
    isDark = true,
    background = Color(0xFF0A0906),
    surface = Color(0xFF14120D),
    surfaceElevated = Color(0xFF1D1A12),
    border = Color(0xFF312817),
    gold = Color(0xFFF2C14E),
    goldSoft = Color(0x28F2C14E),
    onGold = Color(0xFF0C0A06),
    textPrimary = Color(0xFFF8F5EE),
    textSecondary = Color(0xFFA29A88),
    disabledFill = Color(0xFF262219),
    disabledText = Color(0xFF635B4A),
    success = Color(0xFFF2C14E),
    error = Color(0xFFD97706),
    warning = Color(0xFFF59E0B),
    info = Color(0xFFFFDE7A),
    liquidObsidian = Color(0xFF0A0906),
    liquidOrbGold = Color(0xB39E7416),
    liquidOrbAmber = Color(0xA37D550C),
    liquidOrbChampagne = Color(0xECF5CF6B),
    liquidOrbViolet = Color(0x9E6B4B0E),
    liquidOrbTwilight = Color(0x854F3709),
    liquidGlassTop = Color(0xEB17140E),
    liquidGlassMid = Color(0xF013110C),
    liquidGlassBottom = Color(0xF5100E09),
    liquidGlassPhotoOverlayTop = Color(0x480A0906),
    liquidGlassPhotoOverlayMid = Color(0x8A070604),
    liquidGlassPhotoOverlayBottom = Color(0xDB050504),
    liquidSheenHighlight = Color(0x1CFFE8A3),
    liquidSpecularBright = Color(0x52FFE299),
    liquidSpecularGold = Color(0xA6F2C14E),
    liquidSpecularMuted = Color(0x2BF2C14E),
    liquidPillFill = Color(0xD91A160F),
    liquidGoldPillFill = Color(0x33F2C14E),
    liquidIconWellTop = Color(0xFF241E11),
    liquidIconWellBottom = Color(0xFF1B160C),
    liquidNavFillTop = Color(0xEA1A1710),
    liquidNavFillBottom = Color(0xF50E0C08),
    liquidActiveLensTop = Color(0x40F2C14E),
    liquidActiveLensBottom = Color(0x22F2C14E),
    liquidRingAmber = Color(0xFFD99B26),
    liquidRingChampagne = Color(0xFFFFE58F),
  )

/**
 * Warm Luxury Cream / Ivory & Burnished Antique Gold light palette matching the Cream & Gold design.
 */
val TraomLightPalette =
  TraomColorPalette(
    isDark = false,
    background = Color(0xFFF6F0E2),
    surface = Color(0xFFFFFCF6),
    surfaceElevated = Color(0xFFF1E8D5),
    border = Color(0xFFD9CBAE),
    gold = Color(0xFF9E7006),
    goldSoft = Color(0x28B8860B),
    onGold = Color(0xFFFFFCF6),
    textPrimary = Color(0xFF1C1810),
    textSecondary = Color(0xFF6E6553),
    disabledFill = Color(0xFFEAE1CE),
    disabledText = Color(0xFF9C927E),
    success = Color(0xFF2E7D4F),
    error = Color(0xFFB45309),
    warning = Color(0xFFD97706),
    info = Color(0xFF9A6F0C),
    liquidObsidian = Color(0xFFF6F0E2),
    liquidOrbGold = Color(0x38D4A73A),
    liquidOrbAmber = Color(0x29C79728),
    liquidOrbChampagne = Color(0x52F6E4B8),
    liquidOrbViolet = Color(0x24DEC78A),
    liquidOrbTwilight = Color(0x1AC8B07A),
    liquidGlassTop = Color(0xFCFFFDFA),
    liquidGlassMid = Color(0xFAFFFCF6),
    liquidGlassBottom = Color(0xF7FAF4E8),
    liquidGlassPhotoOverlayTop = Color(0x380A0906),
    liquidGlassPhotoOverlayMid = Color(0x78070604),
    liquidGlassPhotoOverlayBottom = Color(0xCC050504),
    liquidSheenHighlight = Color(0x4DFFFFFF),
    liquidSpecularBright = Color(0xCCD4B876),
    liquidSpecularGold = Color(0xCC9E7006),
    liquidSpecularMuted = Color(0x88CEBE98),
    liquidPillFill = Color(0xFFF3EBD8),
    liquidGoldPillFill = Color(0xFFF2E6C9),
    liquidIconWellTop = Color(0xFFF6ECD4),
    liquidIconWellBottom = Color(0xFFEDE0C2),
    liquidNavFillTop = Color(0xFAFFFCF6),
    liquidNavFillBottom = Color(0xF5F5EDDC),
    liquidActiveLensTop = Color(0x33C89A24),
    liquidActiveLensBottom = Color(0x1FC89A24),
    liquidRingAmber = Color(0xFFB58610),
    liquidRingChampagne = Color(0xFFE6C973),
  )

/**
 * Shared Compose-observable theme state so existing Traom* color references across all screens
 * seamlessly recompose when switching between Obsidian Black & Gold and Warm Cream & Gold.
 */
object TraomThemeState {
  var isDark by mutableStateOf(true)
    private set
  private val _isDarkFlow = MutableStateFlow(true)
  val isDarkFlow: StateFlow<Boolean> = _isDarkFlow.asStateFlow()

  val palette: TraomColorPalette
    get() = if (isDark) TraomDarkPalette else TraomLightPalette

  fun applyDark(dark: Boolean) {
    isDark = dark
    _isDarkFlow.value = dark
  }

  fun toggle(): Boolean {
    val next = !isDark
    applyDark(next)
    return next
  }
}

object TraomThemePreferences {
  private const val PREFS_NAME = "traom_theme_prefs"
  private const val KEY_IS_DARK = "is_dark_theme"

  fun loadIsDark(context: Context): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_IS_DARK, true)

  fun saveIsDark(context: Context, isDark: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_IS_DARK, isDark)
      .apply()
  }
}

// Dynamic theme-backed tokens (compatible with all existing call sites across the app)
val TraomBackground: Color
  get() = TraomThemeState.palette.background
val TraomSurface: Color
  get() = TraomThemeState.palette.surface
val TraomSurfaceElevated: Color
  get() = TraomThemeState.palette.surfaceElevated
val TraomBorder: Color
  get() = TraomThemeState.palette.border
val TraomGold: Color
  get() = TraomThemeState.palette.gold
val TraomGoldSoft: Color
  get() = TraomThemeState.palette.goldSoft
val TraomOnGold: Color
  get() = TraomThemeState.palette.onGold
val TraomTextPrimary: Color
  get() = TraomThemeState.palette.textPrimary
val TraomTextSecondary: Color
  get() = TraomThemeState.palette.textSecondary
val TraomDisabledFill: Color
  get() = TraomThemeState.palette.disabledFill
val TraomDisabledText: Color
  get() = TraomThemeState.palette.disabledText
val TraomSuccess: Color
  get() = TraomThemeState.palette.success
val TraomError: Color
  get() = TraomThemeState.palette.error
val TraomWarning: Color
  get() = TraomThemeState.palette.warning
val TraomInfo: Color
  get() = TraomThemeState.palette.info

val TraomLiquidObsidian: Color
  get() = TraomThemeState.palette.liquidObsidian
val TraomLiquidOrbGold: Color
  get() = TraomThemeState.palette.liquidOrbGold
val TraomLiquidOrbAmber: Color
  get() = TraomThemeState.palette.liquidOrbAmber
val TraomLiquidOrbChampagne: Color
  get() = TraomThemeState.palette.liquidOrbChampagne
val TraomLiquidOrbViolet: Color
  get() = TraomThemeState.palette.liquidOrbViolet
val TraomLiquidOrbTwilight: Color
  get() = TraomThemeState.palette.liquidOrbTwilight

val TraomLiquidGlassTop: Color
  get() = TraomThemeState.palette.liquidGlassTop
val TraomLiquidGlassMid: Color
  get() = TraomThemeState.palette.liquidGlassMid
val TraomLiquidGlassBottom: Color
  get() = TraomThemeState.palette.liquidGlassBottom
val TraomLiquidGlassPhotoOverlayTop: Color
  get() = TraomThemeState.palette.liquidGlassPhotoOverlayTop
val TraomLiquidGlassPhotoOverlayMid: Color
  get() = TraomThemeState.palette.liquidGlassPhotoOverlayMid
val TraomLiquidGlassPhotoOverlayBottom: Color
  get() = TraomThemeState.palette.liquidGlassPhotoOverlayBottom

val TraomLiquidSheenHighlight: Color
  get() = TraomThemeState.palette.liquidSheenHighlight
val TraomLiquidSpecularBright: Color
  get() = TraomThemeState.palette.liquidSpecularBright
val TraomLiquidSpecularGold: Color
  get() = TraomThemeState.palette.liquidSpecularGold
val TraomLiquidSpecularMuted: Color
  get() = TraomThemeState.palette.liquidSpecularMuted

val TraomLiquidPillFill: Color
  get() = TraomThemeState.palette.liquidPillFill
val TraomLiquidGoldPillFill: Color
  get() = TraomThemeState.palette.liquidGoldPillFill
val TraomLiquidIconWellTop: Color
  get() = TraomThemeState.palette.liquidIconWellTop
val TraomLiquidIconWellBottom: Color
  get() = TraomThemeState.palette.liquidIconWellBottom

val TraomLiquidNavFillTop: Color
  get() = TraomThemeState.palette.liquidNavFillTop
val TraomLiquidNavFillBottom: Color
  get() = TraomThemeState.palette.liquidNavFillBottom
val TraomLiquidActiveLensTop: Color
  get() = TraomThemeState.palette.liquidActiveLensTop
val TraomLiquidActiveLensBottom: Color
  get() = TraomThemeState.palette.liquidActiveLensBottom
val TraomLiquidRingAmber: Color
  get() = TraomThemeState.palette.liquidRingAmber
val TraomLiquidRingChampagne: Color
  get() = TraomThemeState.palette.liquidRingChampagne

// Semantic surface insets & status tint fills that automatically adapt to Black & Gold and Cream & Gold
val TraomSurfaceInset: Color
  get() = if (TraomThemeState.isDark) Color(0xFF11100C) else Color(0xFFF3ECDC)
val TraomSurfaceCardAlt: Color
  get() = if (TraomThemeState.isDark) Color(0xFF14130F) else Color(0xFFFFFCF6)
val TraomSurfaceMutedFill: Color
  get() = if (TraomThemeState.isDark) Color(0xFF25252C) else Color(0xFFEBE2CE)
val TraomGoldTintBg: Color
  get() = if (TraomThemeState.isDark) Color(0xFF241D0E) else Color(0xFFF4E8CB)
val TraomGoldTintBgDeep: Color
  get() = if (TraomThemeState.isDark) Color(0xFF1E190C) else Color(0xFFF8EED8)
val TraomGreenTintBg: Color
  get() = if (TraomThemeState.isDark) Color(0xFF0E251A) else Color(0xFFE2F3E9)
val TraomGreenAccent: Color
  get() = if (TraomThemeState.isDark) Color(0xFF34D399) else Color(0xFF1B7F50)
val TraomRedTintBg: Color
  get() = if (TraomThemeState.isDark) Color(0xFF2B1313) else Color(0xFFFCE6E6)
val TraomBlueTintBg: Color
  get() = if (TraomThemeState.isDark) Color(0xFF1A2030) else Color(0xFFE4ECF9)
val TraomHeroGoldStart: Color
  get() = if (TraomThemeState.isDark) Color(0xFF282010) else Color(0xFFF7ECCD)
val TraomHeroGoldMid: Color
  get() = if (TraomThemeState.isDark) Color(0xFF16130C) else Color(0xFFFFFCF6)
val TraomHeroGoldEnd: Color
  get() = if (TraomThemeState.isDark) Color(0xFF1C170D) else Color(0xFFF2E6C8)

// High-contrast theme-adaptive gold & status text tokens (bright champagne on Black, deep antique gold on Cream)
val TraomGoldText: Color
  get() = if (TraomThemeState.isDark) Color(0xFFF3D58D) else Color(0xFF8A6000)
val TraomGoldTextBright: Color
  get() = if (TraomThemeState.isDark) Color(0xFFF6D98B) else Color(0xFF6E4B00)
val TraomGoldTextMuted: Color
  get() = if (TraomThemeState.isDark) Color(0xFFD8BC7B) else Color(0xFF8C6920)
val TraomGoldHighlight: Color
  get() = if (TraomThemeState.isDark) Color(0xFFF4CA54) else Color(0xFF966600)
val TraomErrorText: Color
  get() = if (TraomThemeState.isDark) Color(0xFFFF8F8F) else Color(0xFFB3261E)
val TraomBlueText: Color
  get() = if (TraomThemeState.isDark) Color(0xFFD6E3FF) else Color(0xFF1D4ED8)
val TraomMutedTextAlt: Color
  get() = if (TraomThemeState.isDark) Color(0xFFD5CCB8) else Color(0xFF5A5140)
val TraomAmberText: Color
  get() = if (TraomThemeState.isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
