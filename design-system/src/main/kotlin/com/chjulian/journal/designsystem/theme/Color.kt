package com.chjulian.journal.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Editorial Ink + Sage, Terracotta & Warm Amber palette for Journal
val SagePrimaryLight = Color(0xFF2F6657)
val OnSagePrimaryLight = Color(0xFFFFFFFF)
val SagePrimaryContainerLight = Color(0xFFB3EBD7)
val OnSagePrimaryContainerLight = Color(0xFF002119)

val TerracottaSecondaryLight = Color(0xFF8B4F3B)
val OnTerracottaSecondaryLight = Color(0xFFFFFFFF)
val TerracottaSecondaryContainerLight = Color(0xFFFFDBCF)
val OnTerracottaSecondaryContainerLight = Color(0xFF360F04)

val AmberTertiaryLight = Color(0xFF7D5817)
val OnAmberTertiaryLight = Color(0xFFFFFFFF)
val AmberTertiaryContainerLight = Color(0xFFFFDEA8)
val OnAmberTertiaryContainerLight = Color(0xFF271900)

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)

val SurfacePaperLight = Color(0xFFFBF9F4)
val OnInkLight = Color(0xFF1C1C18)
val OnInkVariantLight = Color(0xFF48473E)
val SurfaceVariantLight = Color(0xFFE6E3D8)
val OutlineLight = Color(0xFF79776D)
val OutlineVariantLight = Color(0xFFCAC7BC)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF5F2EC)
val SurfaceContainerLight = Color(0xFFEFEDE6)
val SurfaceContainerHighLight = Color(0xFFE9E6DF)
val SurfaceContainerHighestLight = Color(0xFFE3E0D9)
val SurfaceDimLight = Color(0xFFDBD9D2)
val SurfaceBrightLight = Color(0xFFFBF9F4)
val InverseSurfaceLight = Color(0xFF31312C)
val InverseOnSurfaceLight = Color(0xFFF2F0EA)
val InversePrimaryLight = Color(0xFF97CFBC)

// Dark tokens
val SagePrimaryDark = Color(0xFF97CFBC)
val OnSagePrimaryDark = Color(0xFF00382B)
val SagePrimaryContainerDark = Color(0xFF144E3F)
val OnSagePrimaryContainerDark = Color(0xFFB3EBD7)

val TerracottaSecondaryDark = Color(0xFFFFB59D)
val OnTerracottaSecondaryDark = Color(0xFF532213)
val TerracottaSecondaryContainerDark = Color(0xFF6F3826)
val OnTerracottaSecondaryContainerDark = Color(0xFFFFDBCF)

val AmberTertiaryDark = Color(0xFFF0C06D)
val OnAmberTertiaryDark = Color(0xFF422C00)
val AmberTertiaryContainerDark = Color(0xFF604100)
val OnAmberTertiaryContainerDark = Color(0xFFFFDEA8)

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val SurfaceInkDark = Color(0xFF131410)
val OnPaperDark = Color(0xFFE5E2DB)
val OnPaperVariantDark = Color(0xFFCAC7BC)
val SurfaceVariantDark = Color(0xFF48473E)
val OutlineDark = Color(0xFF939186)
val OutlineVariantDark = Color(0xFF48473E)
val SurfaceContainerLowestDark = Color(0xFF0E0F0B)
val SurfaceContainerLowDark = Color(0xFF1B1C18)
val SurfaceContainerDark = Color(0xFF1F201C)
val SurfaceContainerHighDark = Color(0xFF2A2B26)
val SurfaceContainerHighestDark = Color(0xFF353630)
val SurfaceDimDark = Color(0xFF131410)
val SurfaceBrightDark = Color(0xFF393A34)
val InverseSurfaceDark = Color(0xFFE5E2DB)
val InverseOnSurfaceDark = Color(0xFF31312C)
val InversePrimaryDark = Color(0xFF2F6657)

val ScrimColor = Color(0xFF000000)

val JournalLightColorScheme = lightColorScheme(
    primary = SagePrimaryLight,
    onPrimary = OnSagePrimaryLight,
    primaryContainer = SagePrimaryContainerLight,
    onPrimaryContainer = OnSagePrimaryContainerLight,
    secondary = TerracottaSecondaryLight,
    onSecondary = OnTerracottaSecondaryLight,
    secondaryContainer = TerracottaSecondaryContainerLight,
    onSecondaryContainer = OnTerracottaSecondaryContainerLight,
    tertiary = AmberTertiaryLight,
    onTertiary = OnAmberTertiaryLight,
    tertiaryContainer = AmberTertiaryContainerLight,
    onTertiaryContainer = OnAmberTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = SurfacePaperLight,
    onBackground = OnInkLight,
    surface = SurfacePaperLight,
    onSurface = OnInkLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnInkVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    scrim = ScrimColor,
    inverseSurface = InverseSurfaceLight,
    inverseOnSurface = InverseOnSurfaceLight,
    inversePrimary = InversePrimaryLight,
    surfaceDim = SurfaceDimLight,
    surfaceBright = SurfaceBrightLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
)

val JournalDarkColorScheme = darkColorScheme(
    primary = SagePrimaryDark,
    onPrimary = OnSagePrimaryDark,
    primaryContainer = SagePrimaryContainerDark,
    onPrimaryContainer = OnSagePrimaryContainerDark,
    secondary = TerracottaSecondaryDark,
    onSecondary = OnTerracottaSecondaryDark,
    secondaryContainer = TerracottaSecondaryContainerDark,
    onSecondaryContainer = OnTerracottaSecondaryContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = OnAmberTertiaryDark,
    tertiaryContainer = AmberTertiaryContainerDark,
    onTertiaryContainer = OnAmberTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = SurfaceInkDark,
    onBackground = OnPaperDark,
    surface = SurfaceInkDark,
    onSurface = OnPaperDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnPaperVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    scrim = ScrimColor,
    inverseSurface = InverseSurfaceDark,
    inverseOnSurface = InverseOnSurfaceDark,
    inversePrimary = InversePrimaryDark,
    surfaceDim = SurfaceDimDark,
    surfaceBright = SurfaceBrightDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
)
