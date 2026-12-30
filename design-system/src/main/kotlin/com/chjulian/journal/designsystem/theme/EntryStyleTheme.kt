@file:OptIn(ExperimentalTextApi::class)

package com.chjulian.journal.designsystem.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.R

enum class EntryFontPreset {
    SANS,
    SERIF,
    ROUNDED,
    CONDENSED,
    MONO,
    CURSIVE,
}

private fun variableBodyFamily(
    roundness: Float,
    width: Float,
    opticalSize: Float = 16f,
): FontFamily = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.width(width),
            FontVariation.Setting("ROND", roundness),
            FontVariation.Setting("opsz", opticalSize),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(450),
            FontVariation.width(width),
            FontVariation.Setting("ROND", roundness),
            FontVariation.Setting("opsz", opticalSize),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.width(width),
            FontVariation.Setting("ROND", roundness),
            FontVariation.Setting("opsz", opticalSize),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.width(width),
            FontVariation.Setting("ROND", roundness),
            FontVariation.Setting("opsz", opticalSize),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Normal,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.width(width),
            FontVariation.Setting("ROND", roundness),
            FontVariation.Setting("opsz", opticalSize),
            FontVariation.Setting("slnt", -10f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Medium,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(450),
            FontVariation.width(width),
            FontVariation.Setting("ROND", roundness),
            FontVariation.Setting("opsz", opticalSize),
            FontVariation.Setting("slnt", -10f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.SemiBold,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.width(width),
            FontVariation.Setting("ROND", roundness),
            FontVariation.Setting("opsz", opticalSize),
            FontVariation.Setting("slnt", -10f),
        ),
    ),
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Bold,
        style = FontStyle.Italic,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.width(width),
            FontVariation.Setting("ROND", roundness),
            FontVariation.Setting("opsz", opticalSize),
            FontVariation.Setting("slnt", -10f),
        ),
    ),
)

private val RoundedEntryBodyFamily: FontFamily = variableBodyFamily(roundness = 100f, width = 102f)
private val RoundedEntryTitleFamily: FontFamily = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(750),
            FontVariation.width(104f),
            FontVariation.Setting("ROND", 100f),
            FontVariation.Setting("opsz", 24f),
        ),
    ),
)

private val CondensedEntryBodyFamily: FontFamily = variableBodyFamily(roundness = 0f, width = 80f)
private val CondensedEntryTitleFamily: FontFamily = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(750),
            FontVariation.width(78f),
            FontVariation.Setting("ROND", 0f),
            FontVariation.Setting("opsz", 24f),
        ),
    ),
)

val SerifJournalFonts: JournalFonts = DefaultJournalFonts.copy(
    entryTitle = DefaultJournalFonts.entryTitle.copy(fontFamily = FontFamily.Serif),
    entryBody = DefaultJournalFonts.entryBody.copy(fontFamily = FontFamily.Serif),
    entryBodyBold = DefaultJournalFonts.entryBodyBold.copy(fontFamily = FontFamily.Serif),
    editorialDate = DefaultJournalFonts.editorialDate.copy(fontFamily = FontFamily.Serif),
)

private val RoundedJournalFonts: JournalFonts = DefaultJournalFonts.copy(
    entryTitle = DefaultJournalFonts.entryTitle.copy(fontFamily = RoundedEntryTitleFamily),
    entryBody = DefaultJournalFonts.entryBody.copy(fontFamily = RoundedEntryBodyFamily),
    entryBodyBold = DefaultJournalFonts.entryBodyBold.copy(fontFamily = RoundedEntryBodyFamily),
    editorialDate = DefaultJournalFonts.editorialDate.copy(fontFamily = RoundedEntryBodyFamily),
)

private val CondensedJournalFonts: JournalFonts = DefaultJournalFonts.copy(
    entryTitle = DefaultJournalFonts.entryTitle.copy(
        fontFamily = CondensedEntryTitleFamily,
        letterSpacing = (-0.2).sp,
    ),
    entryBody = DefaultJournalFonts.entryBody.copy(
        fontFamily = CondensedEntryBodyFamily,
        letterSpacing = 0.sp,
    ),
    entryBodyBold = DefaultJournalFonts.entryBodyBold.copy(
        fontFamily = CondensedEntryBodyFamily,
        letterSpacing = 0.sp,
    ),
    editorialDate = DefaultJournalFonts.editorialDate.copy(
        fontFamily = CondensedEntryBodyFamily,
        letterSpacing = 0.4.sp,
    ),
)

private val MonoJournalFonts: JournalFonts = DefaultJournalFonts.copy(
    entryTitle = DefaultJournalFonts.entryTitle.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = 22.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.4).sp,
    ),
    entryBody = DefaultJournalFonts.entryBody.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = 15.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    entryBodyBold = DefaultJournalFonts.entryBodyBold.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = 15.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    editorialDate = DefaultJournalFonts.editorialDate.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
    ),
)

private val CursiveJournalFonts: JournalFonts = DefaultJournalFonts.copy(
    entryTitle = DefaultJournalFonts.entryTitle.copy(
        fontFamily = FontFamily.Cursive,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp,
    ),
    entryBody = DefaultJournalFonts.entryBody.copy(
        fontFamily = FontFamily.Cursive,
        fontSize = 18.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.2.sp,
    ),
    entryBodyBold = DefaultJournalFonts.entryBodyBold.copy(
        fontFamily = FontFamily.Cursive,
        fontSize = 18.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.2.sp,
    ),
    editorialDate = DefaultJournalFonts.editorialDate.copy(
        fontFamily = FontFamily.Cursive,
        fontSize = 15.sp,
    ),
)

fun resolveEntryJournalFonts(preset: EntryFontPreset): JournalFonts = when (preset) {
    EntryFontPreset.SANS -> DefaultJournalFonts
    EntryFontPreset.SERIF -> SerifJournalFonts
    EntryFontPreset.ROUNDED -> RoundedJournalFonts
    EntryFontPreset.CONDENSED -> CondensedJournalFonts
    EntryFontPreset.MONO -> MonoJournalFonts
    EntryFontPreset.CURSIVE -> CursiveJournalFonts
}

fun resolveEntryPreviewFontFamily(preset: EntryFontPreset): FontFamily = when (preset) {
    EntryFontPreset.SANS -> DefaultJournalFonts.entryTitle.fontFamily ?: FontFamily.SansSerif
    EntryFontPreset.SERIF -> FontFamily.Serif
    EntryFontPreset.ROUNDED -> RoundedEntryTitleFamily
    EntryFontPreset.CONDENSED -> CondensedEntryTitleFamily
    EntryFontPreset.MONO -> FontFamily.Monospace
    EntryFontPreset.CURSIVE -> FontFamily.Cursive
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntryStyleSurfaceProvider(
    fontPreset: EntryFontPreset,
    colorSeedArgb: Long?,
    content: @Composable () -> Unit,
) {
    val baseColorScheme = MaterialTheme.colorScheme
    val baseTypography = MaterialTheme.typography
    val isDark = baseColorScheme.surface.luminance() < 0.5f

    val resolvedColorScheme = if (colorSeedArgb != null) {
        remember(colorSeedArgb, isDark) {
            buildSeededColorScheme(seedColor = Color(colorSeedArgb), darkTheme = isDark)
        }
    } else {
        baseColorScheme
    }

    val resolvedFonts = if (fontPreset == EntryFontPreset.SANS) {
        LocalJournalFonts.current
    } else {
        resolveEntryJournalFonts(fontPreset)
    }

    val resolvedTypography = if (fontPreset == EntryFontPreset.SANS) {
        baseTypography
    } else {
        remember(baseTypography, fontPreset) {
            val headingFamily = resolveEntryPreviewFontFamily(fontPreset)
            val bodyFamily = resolvedFonts.entryBody.fontFamily ?: headingFamily
            baseTypography.copy(
                headlineLarge = baseTypography.headlineLarge.copy(fontFamily = headingFamily),
                headlineMedium = baseTypography.headlineMedium.copy(fontFamily = headingFamily),
                headlineSmall = baseTypography.headlineSmall.copy(fontFamily = headingFamily),
                titleLarge = baseTypography.titleLarge.copy(fontFamily = headingFamily),
                bodyLarge = baseTypography.bodyLarge.copy(fontFamily = bodyFamily),
                bodyMedium = baseTypography.bodyMedium.copy(fontFamily = bodyFamily),
            )
        }
    }

    CompositionLocalProvider(LocalJournalFonts provides resolvedFonts) {
        MaterialExpressiveTheme(
            colorScheme = resolvedColorScheme,
            typography = resolvedTypography,
            shapes = MaterialTheme.shapes,
            motionScheme = MaterialTheme.motionScheme,
            content = content,
        )
    }
}
