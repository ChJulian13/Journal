package com.chjulian.journal.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

fun buildSeededColorScheme(
    seedColor: Color,
    darkTheme: Boolean,
): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seedColor.toArgb(), hsl)
    val baseHue = hsl[0]
    val baseSat = hsl[1].coerceIn(0.32f, 0.72f)
    val secondaryHue = (baseHue + 12f) % 360f
    val tertiaryHue = (baseHue + 52f) % 360f

    return if (darkTheme) {
        buildSeededDarkScheme(baseHue, secondaryHue, tertiaryHue, baseSat)
    } else {
        buildSeededLightScheme(baseHue, secondaryHue, tertiaryHue, baseSat)
    }
}

fun ColorScheme.toPureBlackOled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0E0E0E),
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = Color(0xFF1C1C1C),
    surfaceContainerHighest = Color(0xFF242424),
    surfaceBright = Color(0xFF2B2B2B),
)

private fun buildSeededLightScheme(
    h: Float,
    h2: Float,
    h3: Float,
    s: Float,
): ColorScheme {
    val primary = hslColor(h, (s * 0.80f).coerceIn(0.30f, 0.56f), 0.34f)
    val onPrimary = accessibleOnColor(primary, Color.White, hslColor(h, 0.45f, 0.12f))
    val primaryContainer = hslColor(h, (s * 0.78f).coerceIn(0.30f, 0.68f), 0.88f)
    val onPrimaryContainer = hslColor(h, (s * 0.62f).coerceIn(0.24f, 0.50f), 0.14f)

    val secondary = hslColor(h2, (s * 0.44f).coerceIn(0.18f, 0.38f), 0.38f)
    val onSecondary = accessibleOnColor(secondary, Color.White, hslColor(h2, 0.35f, 0.12f))
    val secondaryContainer = hslColor(h2, (s * 0.55f).coerceIn(0.22f, 0.48f), 0.89f)
    val onSecondaryContainer = hslColor(h2, (s * 0.42f).coerceIn(0.18f, 0.36f), 0.16f)

    val tertiary = hslColor(h3, (s * 0.58f).coerceIn(0.24f, 0.46f), 0.36f)
    val onTertiary = accessibleOnColor(tertiary, Color.White, hslColor(h3, 0.40f, 0.12f))
    val tertiaryContainer = hslColor(h3, (s * 0.68f).coerceIn(0.26f, 0.56f), 0.88f)
    val onTertiaryContainer = hslColor(h3, (s * 0.55f).coerceIn(0.22f, 0.42f), 0.15f)

    val surfaceTint = (s * 0.36f).coerceAtMost(0.30f)
    val surface = hslColor(h, surfaceTint, 0.968f)
    val onSurface = hslColor(h, (s * 0.22f).coerceAtMost(0.16f), 0.12f)
    val onSurfaceVariant = hslColor(h, (s * 0.18f).coerceAtMost(0.14f), 0.31f)
    val outline = hslColor(h, (s * 0.14f).coerceAtMost(0.12f), 0.48f)
    val outlineVariant = hslColor(h, (s * 0.22f).coerceAtMost(0.18f), 0.78f)
    val inverseSurface = hslColor(h, (s * 0.18f).coerceAtMost(0.14f), 0.20f)
    val inverseOnSurface = hslColor(h, surfaceTint, 0.94f)
    val inversePrimary = hslColor(h, (s * 0.72f).coerceIn(0.32f, 0.65f), 0.80f)

    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        error = ErrorLight,
        onError = OnErrorLight,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
        background = surface,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = hslColor(h, (s * 0.28f).coerceAtMost(0.24f), 0.89f),
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = ScrimColor,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        inversePrimary = inversePrimary,
        surfaceDim = hslColor(h, (s * 0.26f).coerceAtMost(0.22f), 0.87f),
        surfaceBright = hslColor(h, surfaceTint, 0.985f),
        surfaceContainerLowest = hslColor(h, (s * 0.18f).coerceAtMost(0.14f), 0.996f),
        surfaceContainerLow = hslColor(h, (s * 0.32f).coerceAtMost(0.26f), 0.945f),
        surfaceContainer = hslColor(h, (s * 0.30f).coerceAtMost(0.24f), 0.920f),
        surfaceContainerHigh = hslColor(h, (s * 0.28f).coerceAtMost(0.23f), 0.894f),
        surfaceContainerHighest = hslColor(h, (s * 0.26f).coerceAtMost(0.22f), 0.868f),
    )
}

private fun buildSeededDarkScheme(
    h: Float,
    h2: Float,
    h3: Float,
    s: Float,
): ColorScheme {
    val primary = hslColor(h, (s * 0.72f).coerceIn(0.32f, 0.68f), 0.80f)
    val onPrimary = hslColor(h, (s * 0.62f).coerceIn(0.24f, 0.50f), 0.17f)
    val primaryContainer = hslColor(h, (s * 0.58f).coerceIn(0.24f, 0.48f), 0.27f)
    val onPrimaryContainer = hslColor(h, (s * 0.74f).coerceIn(0.30f, 0.68f), 0.90f)

    val secondary = hslColor(h2, (s * 0.46f).coerceIn(0.18f, 0.42f), 0.78f)
    val onSecondary = hslColor(h2, (s * 0.42f).coerceIn(0.16f, 0.34f), 0.18f)
    val secondaryContainer = hslColor(h2, (s * 0.38f).coerceIn(0.16f, 0.34f), 0.28f)
    val onSecondaryContainer = hslColor(h2, (s * 0.52f).coerceIn(0.20f, 0.44f), 0.90f)

    val tertiary = hslColor(h3, (s * 0.60f).coerceIn(0.24f, 0.50f), 0.79f)
    val onTertiary = hslColor(h3, (s * 0.52f).coerceIn(0.20f, 0.42f), 0.17f)
    val tertiaryContainer = hslColor(h3, (s * 0.48f).coerceIn(0.20f, 0.40f), 0.28f)
    val onTertiaryContainer = hslColor(h3, (s * 0.62f).coerceIn(0.24f, 0.52f), 0.90f)

    val surfaceTint = (s * 0.22f).coerceAtMost(0.20f)
    val surface = hslColor(h, surfaceTint, 0.085f)
    val onSurface = hslColor(h, (s * 0.16f).coerceAtMost(0.14f), 0.90f)
    val onSurfaceVariant = hslColor(h, (s * 0.14f).coerceAtMost(0.12f), 0.76f)
    val outline = hslColor(h, (s * 0.12f).coerceAtMost(0.11f), 0.56f)
    val outlineVariant = hslColor(h, (s * 0.16f).coerceAtMost(0.14f), 0.28f)
    val inverseSurface = hslColor(h, (s * 0.16f).coerceAtMost(0.14f), 0.90f)
    val inverseOnSurface = hslColor(h, surfaceTint, 0.18f)
    val inversePrimary = hslColor(h, (s * 0.78f).coerceIn(0.30f, 0.56f), 0.36f)

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
        background = surface,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = hslColor(h, (s * 0.16f).coerceAtMost(0.14f), 0.26f),
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = ScrimColor,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        inversePrimary = inversePrimary,
        surfaceDim = surface,
        surfaceBright = hslColor(h, (s * 0.16f).coerceAtMost(0.14f), 0.24f),
        surfaceContainerLowest = hslColor(h, (s * 0.24f).coerceAtMost(0.20f), 0.055f),
        surfaceContainerLow = hslColor(h, (s * 0.20f).coerceAtMost(0.18f), 0.115f),
        surfaceContainer = hslColor(h, (s * 0.19f).coerceAtMost(0.17f), 0.140f),
        surfaceContainerHigh = hslColor(h, (s * 0.18f).coerceAtMost(0.16f), 0.180f),
        surfaceContainerHighest = hslColor(h, (s * 0.17f).coerceAtMost(0.15f), 0.220f),
    )
}

private fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
    val wrappedHue = ((hue % 360f) + 360f) % 360f
    return Color(
        ColorUtils.HSLToColor(
            floatArrayOf(
                wrappedHue,
                saturation.coerceIn(0f, 1f),
                lightness.coerceIn(0f, 1f),
            ),
        ),
    )
}

private fun accessibleOnColor(background: Color, lightOption: Color, darkOption: Color): Color {
    val bgArgb = background.toArgb()
    val lightContrast = ColorUtils.calculateContrast(lightOption.toArgb(), bgArgb)
    val darkContrast = ColorUtils.calculateContrast(darkOption.toArgb(), bgArgb)
    return if (lightContrast >= darkContrast) lightOption else darkOption
}
