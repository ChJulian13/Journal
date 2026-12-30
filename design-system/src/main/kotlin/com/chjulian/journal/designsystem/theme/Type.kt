@file:OptIn(ExperimentalTextApi::class)

package com.chjulian.journal.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.R

private const val ExpressiveFeatures = "ss02, dlig"
private const val NumericFeatures = "ss02, dlig, tnum"

private fun googleSansFlex(
    weight: Int,
    fontWeight: FontWeight,
    roundness: Float,
    width: Float = 100f,
    opticalSize: Float = 16f,
): FontFamily = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = fontWeight,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.width(width),
            FontVariation.Setting("ROND", roundness),
            FontVariation.Setting("opsz", opticalSize),
        ),
    ),
)

private val DisplayLargeFamily = googleSansFlex(800, FontWeight.ExtraBold, roundness = 100f, width = 102f, opticalSize = 57f)
private val DisplayMediumFamily = googleSansFlex(750, FontWeight.Bold, roundness = 100f, width = 100f, opticalSize = 45f)
private val DisplaySmallFamily = googleSansFlex(700, FontWeight.Bold, roundness = 100f, width = 100f, opticalSize = 36f)

private val HeadlineLargeFamily = googleSansFlex(700, FontWeight.Bold, roundness = 100f, opticalSize = 32f)
private val HeadlineMediumFamily = googleSansFlex(700, FontWeight.Bold, roundness = 90f, opticalSize = 28f)
private val HeadlineSmallFamily = googleSansFlex(700, FontWeight.Bold, roundness = 80f, opticalSize = 24f)

private val TitleLargeFamily = googleSansFlex(600, FontWeight.SemiBold, roundness = 70f, opticalSize = 22f)
private val TitleMediumFamily = googleSansFlex(600, FontWeight.SemiBold, roundness = 60f, opticalSize = 16f)
private val TitleSmallFamily = googleSansFlex(600, FontWeight.SemiBold, roundness = 60f, opticalSize = 14f)

private val BodyFamily = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.width(100f),
            FontVariation.Setting("ROND", 0f),
            FontVariation.Setting("opsz", 16f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(450),
            FontVariation.width(100f),
            FontVariation.Setting("ROND", 0f),
            FontVariation.Setting("opsz", 16f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.width(100f),
            FontVariation.Setting("ROND", 10f),
            FontVariation.Setting("opsz", 16f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.width(100f),
            FontVariation.Setting("ROND", 15f),
            FontVariation.Setting("opsz", 16f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Normal,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.width(100f),
            FontVariation.Setting("ROND", 0f),
            FontVariation.Setting("opsz", 16f),
            FontVariation.Setting("slnt", -10f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Medium,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(450),
            FontVariation.width(100f),
            FontVariation.Setting("ROND", 0f),
            FontVariation.Setting("opsz", 16f),
            FontVariation.Setting("slnt", -10f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.SemiBold,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.width(100f),
            FontVariation.Setting("ROND", 10f),
            FontVariation.Setting("opsz", 16f),
            FontVariation.Setting("slnt", -10f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Bold,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.width(100f),
            FontVariation.Setting("ROND", 15f),
            FontVariation.Setting("opsz", 16f),
            FontVariation.Setting("slnt", -10f),
        ),
    ),
)

private val LabelFamily = googleSansFlex(600, FontWeight.SemiBold, roundness = 80f, opticalSize = 14f)
private val TopBarBrandFamily = googleSansFlex(750, FontWeight.Bold, roundness = 100f, width = 104f, opticalSize = 26f)
private val HeroMetricFamily = googleSansFlex(800, FontWeight.ExtraBold, roundness = 90f, width = 95f, opticalSize = 44f)
private val EditorialDateFamily = googleSansFlex(600, FontWeight.SemiBold, roundness = 50f, width = 102f, opticalSize = 13f)

data class JournalFonts(
    val topBarBrand: TextStyle,
    val heroMetric: TextStyle,
    val entryTitle: TextStyle,
    val entryBody: TextStyle,
    val entryBodyBold: TextStyle,
    val editorialDate: TextStyle,
    val chipLabel: TextStyle,
)

val DefaultJournalFonts = JournalFonts(
    topBarBrand = TextStyle(
        fontFamily = TopBarBrandFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    heroMetric = TextStyle(
        fontFamily = HeroMetricFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = NumericFeatures,
    ),
    entryTitle = TextStyle(
        fontFamily = HeadlineSmallFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    entryBody = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    entryBodyBold = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.05.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    editorialDate = TextStyle(
        fontFamily = EditorialDateFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.6.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    chipLabel = TextStyle(
        fontFamily = LabelFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
)

val LocalJournalFonts = staticCompositionLocalOf { DefaultJournalFonts }

val JournalTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DisplayLargeFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayMediumFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    displaySmall = TextStyle(
        fontFamily = DisplaySmallFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    headlineLarge = TextStyle(
        fontFamily = HeadlineLargeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    headlineMedium = TextStyle(
        fontFamily = HeadlineMediumFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    headlineSmall = TextStyle(
        fontFamily = HeadlineSmallFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    titleLarge = TextStyle(
        fontFamily = TitleLargeFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    titleMedium = TextStyle(
        fontFamily = TitleMediumFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    titleSmall = TextStyle(
        fontFamily = TitleSmallFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    labelLarge = TextStyle(
        fontFamily = LabelFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    labelMedium = TextStyle(
        fontFamily = LabelFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
    labelSmall = TextStyle(
        fontFamily = LabelFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = ExpressiveFeatures,
    ),
)

enum class AppFontPreset {
    GOOGLE_SANS_FLEX,
    INTER,
    PLUS_JAKARTA_SANS,
    OUTFIT,
    QUICKSAND,
    SPACE_GROTESK,
    LORA,
    MERRIWEATHER,
    PLAYFAIR_DISPLAY,
    BITTER,
    CAVEAT,
    JETBRAINS_MONO,
}

private fun variableFontFamily(resId: Int, maxWeight: Int = 800): FontFamily = FontFamily(
    Font(
        resId = resId,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = resId,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = resId,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
    Font(
        resId = resId,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700)),
    ),
    Font(
        resId = resId,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(minOf(800, maxWeight))),
    ),
)

private fun TextStyle.applyAppFont(
    family: FontFamily,
    sizeScale: Float,
    featureSettings: String? = null,
): TextStyle = copy(
    fontFamily = family,
    fontSize = if (sizeScale == 1f) fontSize else fontSize * sizeScale,
    lineHeight = if (sizeScale == 1f) lineHeight else lineHeight * sizeScale,
    fontFeatureSettings = featureSettings,
)

private fun buildAppTypography(family: FontFamily, sizeScale: Float): Typography = Typography(
    displayLarge = JournalTypography.displayLarge.applyAppFont(family, sizeScale),
    displayMedium = JournalTypography.displayMedium.applyAppFont(family, sizeScale),
    displaySmall = JournalTypography.displaySmall.applyAppFont(family, sizeScale),
    headlineLarge = JournalTypography.headlineLarge.applyAppFont(family, sizeScale),
    headlineMedium = JournalTypography.headlineMedium.applyAppFont(family, sizeScale),
    headlineSmall = JournalTypography.headlineSmall.applyAppFont(family, sizeScale),
    titleLarge = JournalTypography.titleLarge.applyAppFont(family, sizeScale),
    titleMedium = JournalTypography.titleMedium.applyAppFont(family, sizeScale),
    titleSmall = JournalTypography.titleSmall.applyAppFont(family, sizeScale),
    bodyLarge = JournalTypography.bodyLarge.applyAppFont(family, sizeScale),
    bodyMedium = JournalTypography.bodyMedium.applyAppFont(family, sizeScale),
    bodySmall = JournalTypography.bodySmall.applyAppFont(family, sizeScale),
    labelLarge = JournalTypography.labelLarge.applyAppFont(family, sizeScale),
    labelMedium = JournalTypography.labelMedium.applyAppFont(family, sizeScale),
    labelSmall = JournalTypography.labelSmall.applyAppFont(family, sizeScale),
)

private fun buildAppJournalFonts(family: FontFamily, sizeScale: Float): JournalFonts = JournalFonts(
    topBarBrand = DefaultJournalFonts.topBarBrand.applyAppFont(family, sizeScale),
    heroMetric = DefaultJournalFonts.heroMetric.applyAppFont(family, sizeScale, featureSettings = "tnum"),
    entryTitle = DefaultJournalFonts.entryTitle.applyAppFont(family, sizeScale),
    entryBody = DefaultJournalFonts.entryBody.applyAppFont(family, sizeScale),
    entryBodyBold = DefaultJournalFonts.entryBodyBold.applyAppFont(family, sizeScale),
    editorialDate = DefaultJournalFonts.editorialDate.applyAppFont(family, sizeScale),
    chipLabel = DefaultJournalFonts.chipLabel.applyAppFont(family, sizeScale),
)

private fun AppFontPreset.sizeScale(): Float = when (this) {
    AppFontPreset.CAVEAT -> 1.12f
    AppFontPreset.JETBRAINS_MONO -> 0.93f
    else -> 1f
}

private val appFontFamilies: Map<AppFontPreset, FontFamily> by lazy {
    mapOf(
        AppFontPreset.GOOGLE_SANS_FLEX to TopBarBrandFamily,
        AppFontPreset.INTER to variableFontFamily(R.font.inter_variable),
        AppFontPreset.PLUS_JAKARTA_SANS to variableFontFamily(R.font.plus_jakarta_sans_variable),
        AppFontPreset.OUTFIT to variableFontFamily(R.font.outfit_variable),
        AppFontPreset.QUICKSAND to variableFontFamily(R.font.quicksand_variable, maxWeight = 700),
        AppFontPreset.SPACE_GROTESK to variableFontFamily(R.font.space_grotesk_variable, maxWeight = 700),
        AppFontPreset.LORA to variableFontFamily(R.font.lora_variable, maxWeight = 700),
        AppFontPreset.MERRIWEATHER to variableFontFamily(R.font.merriweather_variable),
        AppFontPreset.PLAYFAIR_DISPLAY to variableFontFamily(R.font.playfair_display_variable),
        AppFontPreset.BITTER to variableFontFamily(R.font.bitter_variable),
        AppFontPreset.CAVEAT to variableFontFamily(R.font.caveat_variable, maxWeight = 700),
        AppFontPreset.JETBRAINS_MONO to variableFontFamily(R.font.jetbrains_mono_variable),
    )
}

private val appTypographies: Map<AppFontPreset, Typography> by lazy {
    AppFontPreset.entries.associateWith { preset ->
        if (preset == AppFontPreset.GOOGLE_SANS_FLEX) {
            JournalTypography
        } else {
            buildAppTypography(
                family = appFontFamilies.getValue(preset),
                sizeScale = preset.sizeScale(),
            )
        }
    }
}

private val appJournalFontsMap: Map<AppFontPreset, JournalFonts> by lazy {
    AppFontPreset.entries.associateWith { preset ->
        if (preset == AppFontPreset.GOOGLE_SANS_FLEX) {
            DefaultJournalFonts
        } else {
            buildAppJournalFonts(
                family = appFontFamilies.getValue(preset),
                sizeScale = preset.sizeScale(),
            )
        }
    }
}

fun resolveAppTypography(preset: AppFontPreset): Typography =
    appTypographies.getValue(preset)

fun resolveAppJournalFonts(preset: AppFontPreset): JournalFonts =
    appJournalFontsMap.getValue(preset)

fun resolveAppPreviewFontFamily(preset: AppFontPreset): FontFamily =
    appFontFamilies.getValue(preset)
