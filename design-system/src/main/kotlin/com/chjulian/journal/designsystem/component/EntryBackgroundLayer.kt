package com.chjulian.journal.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class EntryBackgroundPreset {
    NONE,
    SUNSET_ARCHES,
    BOTANICAL,
    STARRY_NIGHT,
    WAVES,
    EXPRESSIVE_SHAPES,
    NOTEBOOK_LINED,
    DOT_GRID,
    MOUNTAINS,
    RAIN,
    SAKURA,
    CLOUDS,
    SUNBURST,
    AURORA,
    GEOMETRIC_GRID,
    PAPER_CORNERS,
    LOVE_HEARTS,
    LOVE_COUPLE_MW,
    LOVE_COUPLE_WW,
    LOVE_COUPLE_MM,
    LOVE_PRIDE,
}

@Composable
fun EntryBackgroundLayer(
    preset: EntryBackgroundPreset,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    preview: Boolean = false,
) {
    if (preset == EntryBackgroundPreset.NONE) return

    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val alphaScale = when {
        preview -> 1.55f
        compact -> 0.8f
        else -> 1f
    }

    Canvas(modifier = modifier.clipToBounds()) {
        when (preset) {
            EntryBackgroundPreset.NONE -> Unit
            EntryBackgroundPreset.SUNSET_ARCHES -> drawSunsetArches(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.BOTANICAL -> drawBotanical(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.STARRY_NIGHT -> drawStarryNight(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.WAVES -> drawWaves(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.EXPRESSIVE_SHAPES -> drawExpressiveShapes(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.NOTEBOOK_LINED -> drawNotebookLines(colorScheme, isDark, alphaScale, preview, compact)
            EntryBackgroundPreset.DOT_GRID -> drawDotGrid(colorScheme, isDark, alphaScale, preview, compact)
            EntryBackgroundPreset.MOUNTAINS -> drawMountains(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.RAIN -> drawRain(colorScheme, isDark, alphaScale, preview)
            EntryBackgroundPreset.SAKURA -> drawSakura(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.CLOUDS -> drawClouds(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.SUNBURST -> drawSunburst(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.AURORA -> drawAurora(colorScheme, isDark, alphaScale)
            EntryBackgroundPreset.GEOMETRIC_GRID -> drawGeometricGrid(colorScheme, isDark, alphaScale, preview, compact)
            EntryBackgroundPreset.PAPER_CORNERS -> drawPaperCorners(colorScheme, isDark, alphaScale, preview, compact)
            EntryBackgroundPreset.LOVE_HEARTS -> drawLoveHearts(colorScheme, isDark, alphaScale, preview)
            EntryBackgroundPreset.LOVE_COUPLE_MW -> drawCoupleScene(
                colors = colorScheme,
                isDark = isDark,
                scale = alphaScale,
                compact = compact,
                preview = preview,
                leftHair = CoupleHairStyle.LONG_WAVY,
                rightHair = CoupleHairStyle.SHORT_CROPPED,
                showRainbowArch = false,
            )
            EntryBackgroundPreset.LOVE_COUPLE_WW -> drawCoupleScene(
                colors = colorScheme,
                isDark = isDark,
                scale = alphaScale,
                compact = compact,
                preview = preview,
                leftHair = CoupleHairStyle.LONG_WAVY,
                rightHair = CoupleHairStyle.BUN,
                showRainbowArch = false,
            )
            EntryBackgroundPreset.LOVE_COUPLE_MM -> drawCoupleScene(
                colors = colorScheme,
                isDark = isDark,
                scale = alphaScale,
                compact = compact,
                preview = preview,
                leftHair = CoupleHairStyle.SHORT_CROPPED,
                rightHair = CoupleHairStyle.SHORT_CURLY,
                showRainbowArch = false,
            )
            EntryBackgroundPreset.LOVE_PRIDE -> drawCoupleScene(
                colors = colorScheme,
                isDark = isDark,
                scale = alphaScale,
                compact = compact,
                preview = preview,
                leftHair = CoupleHairStyle.MEDIUM_WAVE,
                rightHair = CoupleHairStyle.SHORT_CURLY,
                showRainbowArch = true,
            )
        }
    }
}

private fun boosted(base: Float, scale: Float): Float = (base * scale).coerceIn(0.04f, 0.92f)

private fun DrawScope.drawSunsetArches(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val baseAlpha = if (isDark) 0.22f else 0.34f
    val horizonY = h * 0.78f

    drawRect(
        color = colors.secondaryContainer.copy(alpha = boosted(baseAlpha * 0.95f, scale)),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY),
    )

    val center = Offset(w * 0.5f, horizonY)
    val maxRadius = min(w, h) * 0.62f

    drawCircle(
        color = colors.tertiaryContainer.copy(alpha = boosted(baseAlpha * 0.72f, scale)),
        radius = maxRadius,
        center = center,
    )
    drawCircle(
        color = colors.primaryContainer.copy(alpha = boosted(baseAlpha * 0.95f, scale)),
        radius = maxRadius * 0.72f,
        center = center,
    )
    drawCircle(
        color = colors.primary.copy(alpha = boosted(if (isDark) 0.24f else 0.28f, scale)),
        radius = maxRadius * 0.44f,
        center = center,
    )

    drawArc(
        color = colors.primary.copy(alpha = boosted(0.18f, scale)),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - maxRadius * 0.86f, center.y - maxRadius * 0.86f),
        size = Size(maxRadius * 1.72f, maxRadius * 1.72f),
        style = Stroke(width = 1.5.dp.toPx()),
    )
}

private fun DrawScope.drawBotanical(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val leafAlpha = if (isDark) 0.20f else 0.28f
    val stemAlpha = if (isDark) 0.28f else 0.36f
    val stemColor = colors.primary.copy(alpha = boosted(stemAlpha, scale))
    val veinColor = colors.onPrimaryContainer.copy(alpha = boosted(if (isDark) 0.16f else 0.14f, scale))
    val berryPrimary = colors.tertiary.copy(alpha = boosted(if (isDark) 0.34f else 0.42f, scale))
    val berrySecondary = colors.primary.copy(alpha = boosted(if (isDark) 0.28f else 0.34f, scale))
    val stemStroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
    val fineStemStroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)

    // Bottom-right lush main branch
    val mainBranch = Path().apply {
        moveTo(w * 0.68f, h * 1.03f)
        cubicTo(w * 0.78f, h * 0.84f, w * 0.86f, h * 0.68f, w * 0.96f, h * 0.44f)
    }
    drawPath(path = mainBranch, color = stemColor, style = stemStroke)

    drawLeaf(
        origin = Offset(w * 0.73f, h * 0.93f),
        length = unit * 0.22f,
        width = unit * 0.09f,
        angleDegrees = -128f,
        color = colors.secondaryContainer.copy(alpha = boosted(leafAlpha * 1.35f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.77f, h * 0.86f),
        length = unit * 0.21f,
        width = unit * 0.088f,
        angleDegrees = -52f,
        color = colors.primaryContainer.copy(alpha = boosted(leafAlpha * 1.45f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.81f, h * 0.77f),
        length = unit * 0.18f,
        width = unit * 0.076f,
        angleDegrees = 20f,
        color = colors.tertiary.copy(alpha = boosted(leafAlpha * 1.05f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.86f, h * 0.67f),
        length = unit * 0.17f,
        width = unit * 0.07f,
        angleDegrees = -132f,
        color = colors.primary.copy(alpha = boosted(leafAlpha * 0.9f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.90f, h * 0.58f),
        length = unit * 0.16f,
        width = unit * 0.068f,
        angleDegrees = -42f,
        color = colors.secondary.copy(alpha = boosted(leafAlpha * 1.08f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.96f, h * 0.44f),
        length = unit * 0.13f,
        width = unit * 0.056f,
        angleDegrees = -16f,
        color = colors.tertiaryContainer.copy(alpha = boosted(leafAlpha * 1.35f, scale)),
        veinColor = veinColor,
    )

    // Small berries along the main branch
    drawCircle(color = berryPrimary, radius = unit * 0.015f, center = Offset(w * 0.79f, h * 0.72f))
    drawCircle(color = berrySecondary, radius = unit * 0.012f, center = Offset(w * 0.76f, h * 0.70f))
    drawCircle(color = berryPrimary, radius = unit * 0.013f, center = Offset(w * 0.89f, h * 0.53f))
    drawCircle(color = berrySecondary, radius = unit * 0.010f, center = Offset(w * 0.86f, h * 0.51f))

    // Bottom-left secondary sprig
    val leftSprig = Path().apply {
        moveTo(w * 0.18f, h * 1.02f)
        quadraticTo(w * 0.11f, h * 0.86f, w * 0.04f, h * 0.72f)
    }
    drawPath(path = leftSprig, color = stemColor, style = fineStemStroke)

    drawLeaf(
        origin = Offset(w * 0.15f, h * 0.95f),
        length = unit * 0.16f,
        width = unit * 0.068f,
        angleDegrees = -28f,
        color = colors.primaryContainer.copy(alpha = boosted(leafAlpha * 1.35f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.12f, h * 0.88f),
        length = unit * 0.15f,
        width = unit * 0.062f,
        angleDegrees = -142f,
        color = colors.secondary.copy(alpha = boosted(leafAlpha * 0.95f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.08f, h * 0.80f),
        length = unit * 0.13f,
        width = unit * 0.056f,
        angleDegrees = -22f,
        color = colors.tertiaryContainer.copy(alpha = boosted(leafAlpha * 1.25f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.04f, h * 0.72f),
        length = unit * 0.12f,
        width = unit * 0.05f,
        angleDegrees = -108f,
        color = colors.primary.copy(alpha = boosted(leafAlpha * 0.88f, scale)),
        veinColor = veinColor,
    )
    drawCircle(color = berryPrimary, radius = unit * 0.013f, center = Offset(w * 0.14f, h * 0.82f))
    drawCircle(color = berrySecondary, radius = unit * 0.010f, center = Offset(w * 0.17f, h * 0.84f))

    // Top-left draping vine
    val topLeftVine = Path().apply {
        moveTo(w * -0.02f, h * 0.04f)
        quadraticTo(w * 0.10f, h * 0.12f, w * 0.22f, h * 0.18f)
    }
    drawPath(path = topLeftVine, color = stemColor, style = fineStemStroke)

    drawLeaf(
        origin = Offset(w * 0.04f, h * 0.08f),
        length = unit * 0.17f,
        width = unit * 0.072f,
        angleDegrees = 72f,
        color = colors.secondaryContainer.copy(alpha = boosted(leafAlpha * 1.3f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.12f, h * 0.13f),
        length = unit * 0.15f,
        width = unit * 0.064f,
        angleDegrees = 22f,
        color = colors.primaryContainer.copy(alpha = boosted(leafAlpha * 1.2f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.21f, h * 0.18f),
        length = unit * 0.12f,
        width = unit * 0.05f,
        angleDegrees = 58f,
        color = colors.tertiary.copy(alpha = boosted(leafAlpha * 0.9f, scale)),
        veinColor = veinColor,
    )
    drawCircle(color = berrySecondary, radius = unit * 0.011f, center = Offset(w * 0.27f, h * 0.14f))
    drawCircle(color = berryPrimary, radius = unit * 0.009f, center = Offset(w * 0.17f, h * 0.26f))

    // Top-right delicate twig accent
    val topRightTwig = Path().apply {
        moveTo(w * 1.02f, h * 0.08f)
        quadraticTo(w * 0.92f, h * 0.14f, w * 0.84f, h * 0.19f)
    }
    drawPath(path = topRightTwig, color = stemColor, style = fineStemStroke)

    drawLeaf(
        origin = Offset(w * 0.92f, h * 0.13f),
        length = unit * 0.13f,
        width = unit * 0.054f,
        angleDegrees = 112f,
        color = colors.secondaryContainer.copy(alpha = boosted(leafAlpha * 1.15f, scale)),
        veinColor = veinColor,
    )
    drawLeaf(
        origin = Offset(w * 0.84f, h * 0.19f),
        length = unit * 0.11f,
        width = unit * 0.048f,
        angleDegrees = 165f,
        color = colors.primary.copy(alpha = boosted(leafAlpha * 0.82f, scale)),
        veinColor = veinColor,
    )
}

private fun DrawScope.drawLeaf(
    origin: Offset,
    length: Float,
    width: Float,
    angleDegrees: Float,
    color: Color,
    veinColor: Color? = null,
) {
    rotate(degrees = angleDegrees, pivot = origin) {
        val path = Path().apply {
            moveTo(origin.x, origin.y)
            cubicTo(
                origin.x + length * 0.25f,
                origin.y - width,
                origin.x + length * 0.75f,
                origin.y - width * 0.8f,
                origin.x + length,
                origin.y,
            )
            cubicTo(
                origin.x + length * 0.75f,
                origin.y + width * 0.8f,
                origin.x + length * 0.25f,
                origin.y + width,
                origin.x,
                origin.y,
            )
            close()
        }
        drawPath(path = path, color = color)
        if (veinColor != null) {
            drawLine(
                color = veinColor,
                start = Offset(origin.x + length * 0.06f, origin.y),
                end = Offset(origin.x + length * 0.82f, origin.y),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun DrawScope.drawStarryNight(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val starColor = colors.primary.copy(alpha = boosted(if (isDark) 0.36f else 0.32f, scale))
    val softStarColor = colors.secondary.copy(alpha = boosted(if (isDark) 0.28f else 0.24f, scale))
    val lineColor = colors.tertiary.copy(alpha = boosted(if (isDark) 0.20f else 0.18f, scale))
    val outerHaloColor = colors.secondaryContainer.copy(alpha = boosted(if (isDark) 0.18f else 0.24f, scale))
    val innerHaloColor = colors.primaryContainer.copy(alpha = boosted(if (isDark) 0.28f else 0.40f, scale))
    val cloudColor = colors.secondaryContainer.copy(alpha = boosted(if (isDark) 0.14f else 0.22f, scale))
    val cloudColorFront = colors.primaryContainer.copy(alpha = boosted(if (isDark) 0.18f else 0.28f, scale))

    // Soft low night mist / clouds along the bottom edge
    drawOval(
        color = cloudColor,
        topLeft = Offset(w * -0.18f, h * 0.84f),
        size = Size(w * 0.68f, h * 0.28f),
    )
    drawOval(
        color = cloudColor,
        topLeft = Offset(w * 0.46f, h * 0.82f),
        size = Size(w * 0.72f, h * 0.30f),
    )
    drawOval(
        color = cloudColorFront,
        topLeft = Offset(w * 0.14f, h * 0.88f),
        size = Size(w * 0.74f, h * 0.24f),
    )

    // Crescent moon with double lunar halo
    val moonCenter = Offset(w * 0.78f, h * 0.20f)
    val moonRadius = unit * 0.11f
    drawCircle(
        color = outerHaloColor,
        radius = moonRadius * 2.6f,
        center = moonCenter,
    )
    drawCircle(
        color = innerHaloColor,
        radius = moonRadius * 1.7f,
        center = moonCenter,
    )
    drawCircle(
        color = colors.primary.copy(alpha = boosted(if (isDark) 0.34f else 0.30f, scale)),
        radius = moonRadius,
        center = moonCenter,
    )
    drawCircle(
        color = colors.surface,
        radius = moonRadius * 0.86f,
        center = Offset(moonCenter.x - moonRadius * 0.38f, moonCenter.y - moonRadius * 0.18f),
    )

    // Subtle shooting stars with tapered gradient trails
    drawShootingStar(
        head = Offset(w * 0.56f, h * 0.16f),
        tail = Offset(w * 0.38f, h * 0.08f),
        headRadius = unit * 0.020f,
        color = starColor,
    )
    drawShootingStar(
        head = Offset(w * 0.26f, h * 0.58f),
        tail = Offset(w * 0.10f, h * 0.50f),
        headRadius = unit * 0.015f,
        color = softStarColor,
    )

    // Scattered starfield
    val dustStars = listOf(
        Triple(0.08f, 0.10f, 0.006f),
        Triple(0.22f, 0.06f, 0.005f),
        Triple(0.49f, 0.09f, 0.006f),
        Triple(0.64f, 0.07f, 0.005f),
        Triple(0.92f, 0.11f, 0.006f),
        Triple(0.11f, 0.31f, 0.005f),
        Triple(0.36f, 0.36f, 0.006f),
        Triple(0.55f, 0.32f, 0.005f),
        Triple(0.66f, 0.42f, 0.006f),
        Triple(0.91f, 0.38f, 0.005f),
        Triple(0.14f, 0.47f, 0.006f),
        Triple(0.44f, 0.52f, 0.005f),
        Triple(0.84f, 0.54f, 0.006f),
        Triple(0.34f, 0.68f, 0.005f),
        Triple(0.52f, 0.72f, 0.006f),
        Triple(0.92f, 0.67f, 0.005f),
        Triple(0.09f, 0.66f, 0.006f),
        Triple(0.46f, 0.84f, 0.005f),
        Triple(0.76f, 0.86f, 0.005f),
        Triple(0.28f, 0.86f, 0.005f),
    )
    dustStars.forEachIndexed { index, (fx, fy, fr) ->
        drawCircle(
            color = if (index % 2 == 0) starColor else softStarColor,
            radius = unit * fr,
            center = Offset(w * fx, h * fy),
        )
    }

    // Constellation 1: top-left 5-star arc
    val group1 = listOf(
        Offset(w * 0.12f, h * 0.21f),
        Offset(w * 0.23f, h * 0.15f),
        Offset(w * 0.34f, h * 0.22f),
        Offset(w * 0.28f, h * 0.33f),
        Offset(w * 0.17f, h * 0.38f),
    )
    val constellationStroke = 1.dp.toPx()
    for (i in 0 until group1.lastIndex) {
        drawLine(lineColor, group1[i], group1[i + 1], strokeWidth = constellationStroke)
    }

    // Constellation 2: lower-right 5-star cluster
    val group2 = listOf(
        Offset(w * 0.68f, h * 0.60f),
        Offset(w * 0.79f, h * 0.56f),
        Offset(w * 0.88f, h * 0.66f),
        Offset(w * 0.78f, h * 0.76f),
        Offset(w * 0.62f, h * 0.74f),
    )
    drawLine(lineColor, group2[0], group2[1], strokeWidth = constellationStroke)
    drawLine(lineColor, group2[1], group2[2], strokeWidth = constellationStroke)
    drawLine(lineColor, group2[2], group2[3], strokeWidth = constellationStroke)
    drawLine(lineColor, group2[3], group2[4], strokeWidth = constellationStroke)
    drawLine(lineColor, group2[4], group2[0], strokeWidth = constellationStroke)

    // Constellation 3: lower-left 3-star triangle
    val group3 = listOf(
        Offset(w * 0.14f, h * 0.74f),
        Offset(w * 0.26f, h * 0.70f),
        Offset(w * 0.21f, h * 0.82f),
    )
    drawLine(lineColor, group3[0], group3[1], strokeWidth = constellationStroke)
    drawLine(lineColor, group3[1], group3[2], strokeWidth = constellationStroke)
    drawLine(lineColor, group3[2], group3[0], strokeWidth = constellationStroke)

    val allSparkles = group1 + group2 + group3
    allSparkles.forEachIndexed { index, pt ->
        val radius = when (index % 3) {
            0 -> unit * 0.022f
            1 -> unit * 0.015f
            else -> unit * 0.012f
        }
        drawSparkle(
            center = pt,
            radius = radius,
            color = if (index % 4 == 0) starColor else softStarColor,
        )
    }
}

private fun DrawScope.drawShootingStar(
    head: Offset,
    tail: Offset,
    headRadius: Float,
    color: Color,
) {
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(color, Color.Transparent),
            start = head,
            end = tail,
        ),
        start = head,
        end = tail,
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawSparkle(center = head, radius = headRadius, color = color)
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.28f
    val path = Path().apply {
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0) - PI / 2.0
            val r = if (i % 2 == 0) radius else inner
            val x = center.x + (cos(angle) * r).toFloat()
            val y = center.y + (sin(angle) * r).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawWaves(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val base = if (isDark) 0.20f else 0.30f

    drawWaveBand(
        baseY = h * 0.62f,
        amplitude = h * 0.06f,
        phase = 0f,
        color = colors.tertiaryContainer.copy(alpha = boosted(base * 0.72f, scale)),
    )
    drawWaveBand(
        baseY = h * 0.74f,
        amplitude = h * 0.055f,
        phase = 1.4f,
        color = colors.secondaryContainer.copy(alpha = boosted(base * 0.90f, scale)),
    )
    drawWaveBand(
        baseY = h * 0.85f,
        amplitude = h * 0.05f,
        phase = 0.6f,
        color = colors.primaryContainer.copy(alpha = boosted(base * 1.15f, scale)),
    )
    drawRect(
        color = Color.Transparent,
        size = Size(w, 0f),
    )
}

private fun DrawScope.drawWaveBand(
    baseY: Float,
    amplitude: Float,
    phase: Float,
    color: Color,
) {
    val w = size.width
    val h = size.height
    val y1 = baseY + sin(phase) * amplitude
    val y2 = baseY - sin(phase + 0.8f) * amplitude
    val path = Path().apply {
        moveTo(0f, y1)
        cubicTo(
            w * 0.32f,
            y1 - amplitude * 1.35f,
            w * 0.68f,
            y2 + amplitude * 1.35f,
            w,
            y2,
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawExpressiveShapes(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val base = if (isDark) 0.22f else 0.34f

    drawCircle(
        color = colors.primaryContainer.copy(alpha = boosted(base, scale)),
        radius = unit * 0.34f,
        center = Offset(w * 0.90f, h * 0.14f),
    )
    drawCircle(
        color = colors.tertiaryContainer.copy(alpha = boosted(base * 0.95f, scale)),
        radius = unit * 0.28f,
        center = Offset(w * 0.10f, h * 0.88f),
    )
    drawCircle(
        color = colors.secondaryContainer.copy(alpha = boosted(base * 0.85f, scale)),
        radius = unit * 0.17f,
        center = Offset(w * 0.22f, h * 0.74f),
    )

    val ringRect = Rect(
        left = w * 0.62f,
        top = h * 0.70f,
        right = w * 0.62f + unit * 0.44f,
        bottom = h * 0.70f + unit * 0.44f,
    )
    drawArc(
        color = colors.primary.copy(alpha = boosted(if (isDark) 0.22f else 0.20f, scale)),
        startAngle = 140f,
        sweepAngle = 220f,
        useCenter = false,
        topLeft = ringRect.topLeft,
        size = ringRect.size,
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawNotebookLines(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
    preview: Boolean,
    compact: Boolean,
) {
    val spacing = when {
        preview -> 10.dp.toPx()
        compact -> 22.dp.toPx()
        else -> 28.dp.toPx()
    }
    val lineColor = colors.outlineVariant.copy(alpha = boosted(if (isDark) 0.36f else 0.46f, scale))
    val marginColor = colors.primary.copy(alpha = boosted(if (isDark) 0.26f else 0.28f, scale))

    var y = spacing
    while (y < size.height) {
        drawLine(
            color = lineColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
        )
        y += spacing
    }

    val marginX = when {
        preview -> size.width * 0.24f
        compact -> 16.dp.toPx()
        else -> 20.dp.toPx()
    }
    drawLine(
        color = marginColor,
        start = Offset(marginX, 0f),
        end = Offset(marginX, size.height),
        strokeWidth = 1.25.dp.toPx(),
    )
}

private fun DrawScope.drawDotGrid(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
    preview: Boolean,
    compact: Boolean,
) {
    val spacing = when {
        preview -> 9.dp.toPx()
        compact -> 16.dp.toPx()
        else -> 20.dp.toPx()
    }
    val radius = if (preview) 1.25.dp.toPx() else 1.5.dp.toPx()
    val dotColor = colors.primary.copy(alpha = boosted(if (isDark) 0.22f else 0.20f, scale))

    var y = spacing * 0.5f
    while (y < size.height) {
        var x = spacing * 0.5f
        while (x < size.width) {
            drawCircle(
                color = dotColor,
                radius = radius,
                center = Offset(x, y),
            )
            x += spacing
        }
        y += spacing
    }
}

private fun DrawScope.drawMountains(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val base = if (isDark) 0.22f else 0.32f

    // Soft distant sun peeking above the far ridge
    drawCircle(
        color = colors.primary.copy(alpha = boosted(if (isDark) 0.24f else 0.26f, scale)),
        radius = unit * 0.14f,
        center = Offset(w * 0.72f, h * 0.54f),
    )
    drawCircle(
        color = colors.tertiaryContainer.copy(alpha = boosted(base * 0.55f, scale)),
        radius = unit * 0.24f,
        center = Offset(w * 0.72f, h * 0.54f),
    )

    // Back mountain range
    val backRange = Path().apply {
        moveTo(0f, h * 0.74f)
        lineTo(w * 0.24f, h * 0.56f)
        lineTo(w * 0.46f, h * 0.69f)
        lineTo(w * 0.68f, h * 0.59f)
        lineTo(w * 0.88f, h * 0.68f)
        lineTo(w, h * 0.61f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = backRange,
        color = colors.tertiaryContainer.copy(alpha = boosted(base * 0.82f, scale)),
    )

    // Middle mountain range
    val midRange = Path().apply {
        moveTo(0f, h * 0.82f)
        lineTo(w * 0.16f, h * 0.71f)
        lineTo(w * 0.38f, h * 0.79f)
        lineTo(w * 0.61f, h * 0.63f)
        lineTo(w * 0.84f, h * 0.78f)
        lineTo(w, h * 0.70f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = midRange,
        color = colors.secondaryContainer.copy(alpha = boosted(base * 0.96f, scale)),
    )

    // Subtle snow highlight on main peak
    val snowCap = Path().apply {
        moveTo(w * 0.61f, h * 0.63f)
        lineTo(w * 0.545f, h * 0.68f)
        lineTo(w * 0.585f, h * 0.67f)
        lineTo(w * 0.61f, h * 0.688f)
        lineTo(w * 0.638f, h * 0.67f)
        lineTo(w * 0.675f, h * 0.682f)
        close()
    }
    drawPath(
        path = snowCap,
        color = colors.surface.copy(alpha = boosted(if (isDark) 0.30f else 0.52f, scale)),
    )

    // Front ridge
    val frontRange = Path().apply {
        moveTo(0f, h * 0.87f)
        cubicTo(w * 0.25f, h * 0.79f, w * 0.48f, h * 0.90f, w * 0.76f, h * 0.82f)
        quadraticTo(w * 0.89f, h * 0.79f, w, h * 0.85f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = frontRange,
        color = colors.primaryContainer.copy(alpha = boosted(base * 1.15f, scale)),
    )

    // Subtle birds in upper sky
    val birdColor = colors.primary.copy(alpha = boosted(if (isDark) 0.24f else 0.28f, scale))
    val birdStroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    drawBird(Offset(w * 0.26f, h * 0.22f), unit * 0.045f, birdColor, birdStroke)
    drawBird(Offset(w * 0.34f, h * 0.18f), unit * 0.032f, birdColor, birdStroke)
}

private fun DrawScope.drawBird(
    center: Offset,
    wingSpan: Float,
    color: Color,
    stroke: Stroke,
) {
    val path = Path().apply {
        moveTo(center.x - wingSpan, center.y)
        quadraticTo(center.x - wingSpan * 0.45f, center.y - wingSpan * 0.45f, center.x, center.y)
        quadraticTo(center.x + wingSpan * 0.45f, center.y - wingSpan * 0.45f, center.x + wingSpan, center.y)
    }
    drawPath(path = path, color = color, style = stroke)
}

private fun DrawScope.drawRain(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
    preview: Boolean,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val cloudAlpha = if (isDark) 0.18f else 0.26f
    val dropColor = colors.primary.copy(alpha = boosted(if (isDark) 0.28f else 0.30f, scale))
    val softDropColor = colors.secondary.copy(alpha = boosted(if (isDark) 0.22f else 0.24f, scale))
    val rippleColor = colors.primary.copy(alpha = boosted(if (isDark) 0.18f else 0.20f, scale))

    // Soft clouds along the top edge
    drawOval(
        color = colors.secondaryContainer.copy(alpha = boosted(cloudAlpha, scale)),
        topLeft = Offset(w * -0.14f, h * -0.09f),
        size = Size(w * 0.56f, h * 0.22f),
    )
    drawOval(
        color = colors.primaryContainer.copy(alpha = boosted(cloudAlpha * 1.1f, scale)),
        topLeft = Offset(w * 0.28f, h * -0.11f),
        size = Size(w * 0.52f, h * 0.20f),
    )
    drawOval(
        color = colors.secondaryContainer.copy(alpha = boosted(cloudAlpha * 0.9f, scale)),
        topLeft = Offset(w * 0.62f, h * -0.08f),
        size = Size(w * 0.50f, h * 0.21f),
    )

    // Delicate slanted raindrops framing the margins
    val drops = if (preview) {
        listOf(
            Triple(0.18f, 0.22f, 0.16f),
            Triple(0.36f, 0.34f, 0.14f),
            Triple(0.56f, 0.24f, 0.16f),
            Triple(0.76f, 0.32f, 0.15f),
            Triple(0.28f, 0.60f, 0.15f),
            Triple(0.50f, 0.56f, 0.16f),
            Triple(0.72f, 0.62f, 0.14f),
            Triple(0.84f, 0.48f, 0.12f),
        )
    } else {
        listOf(
            Triple(0.08f, 0.15f, 0.08f),
            Triple(0.16f, 0.28f, 0.07f),
            Triple(0.06f, 0.46f, 0.09f),
            Triple(0.14f, 0.64f, 0.07f),
            Triple(0.09f, 0.78f, 0.08f),
            Triple(0.28f, 0.14f, 0.06f),
            Triple(0.46f, 0.11f, 0.07f),
            Triple(0.68f, 0.14f, 0.06f),
            Triple(0.86f, 0.18f, 0.08f),
            Triple(0.93f, 0.34f, 0.07f),
            Triple(0.88f, 0.52f, 0.09f),
            Triple(0.94f, 0.68f, 0.07f),
            Triple(0.84f, 0.80f, 0.08f),
            Triple(0.32f, 0.84f, 0.06f),
            Triple(0.58f, 0.86f, 0.07f),
        )
    }
    val strokeWidth = if (preview) 1.8.dp.toPx() else 1.5.dp.toPx()
    drops.forEachIndexed { index, (fx, fy, len) ->
        val start = Offset(w * fx, h * fy)
        val end = Offset(start.x - unit * len * 0.28f, start.y + unit * len)
        val color = if (index % 2 == 0) dropColor else softDropColor
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, color),
                start = start,
                end = end,
            ),
            start = start,
            end = end,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }

    // Concentric puddle ripples along the bottom
    val rippleStroke = Stroke(width = 1.25.dp.toPx())
    drawOval(
        color = rippleColor,
        topLeft = Offset(w * 0.12f, h * 0.90f),
        size = Size(unit * 0.22f, unit * 0.055f),
        style = rippleStroke,
    )
    drawOval(
        color = rippleColor,
        topLeft = Offset(w * 0.66f, h * 0.88f),
        size = Size(unit * 0.26f, unit * 0.065f),
        style = rippleStroke,
    )
    drawOval(
        color = rippleColor.copy(alpha = rippleColor.alpha * 0.65f),
        topLeft = Offset(w * 0.62f, h * 0.868f),
        size = Size(unit * 0.34f, unit * 0.09f),
        style = rippleStroke,
    )
}

private fun DrawScope.drawSakura(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val petalAlpha = if (isDark) 0.24f else 0.36f
    val branchColor = colors.outline.copy(alpha = boosted(if (isDark) 0.26f else 0.30f, scale))
    val petalPrimary = colors.primaryContainer.copy(alpha = boosted(petalAlpha * 1.15f, scale))
    val petalSecondary = colors.tertiaryContainer.copy(alpha = boosted(petalAlpha * 1.05f, scale))
    val petalAccent = colors.primary.copy(alpha = boosted(petalAlpha * 0.72f, scale))
    val centerDot = colors.tertiary.copy(alpha = boosted(if (isDark) 0.34f else 0.42f, scale))
    val branchStroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)

    // Top-right curved branch
    val topBranch = Path().apply {
        moveTo(w * 1.03f, h * 0.14f)
        cubicTo(w * 0.88f, h * 0.16f, w * 0.76f, h * 0.20f, w * 0.64f, h * 0.13f)
    }
    drawPath(path = topBranch, color = branchColor, style = branchStroke)

    drawBlossom(Offset(w * 0.90f, h * 0.16f), unit * 0.075f, petalPrimary, centerDot, 10f)
    drawBlossom(Offset(w * 0.76f, h * 0.18f), unit * 0.062f, petalSecondary, centerDot, 36f)
    drawBlossom(Offset(w * 0.64f, h * 0.13f), unit * 0.050f, petalPrimary, centerDot, -18f)

    // Bottom-left curved branch
    val bottomBranch = Path().apply {
        moveTo(w * -0.03f, h * 0.86f)
        cubicTo(w * 0.12f, h * 0.83f, w * 0.22f, h * 0.78f, w * 0.33f, h * 0.84f)
    }
    drawPath(path = bottomBranch, color = branchColor, style = branchStroke)

    drawBlossom(Offset(w * 0.11f, h * 0.83f), unit * 0.072f, petalSecondary, centerDot, 22f)
    drawBlossom(Offset(w * 0.24f, h * 0.80f), unit * 0.058f, petalPrimary, centerDot, -14f)
    drawBlossom(Offset(w * 0.33f, h * 0.84f), unit * 0.044f, petalAccent, centerDot, 42f)

    // Drifting floating petals around margins
    val floating = listOf(
        Triple(0.16f, 0.16f, 28f),
        Triple(0.32f, 0.10f, -24f),
        Triple(0.84f, 0.36f, 52f),
        Triple(0.90f, 0.54f, -38f),
        Triple(0.12f, 0.52f, 18f),
        Triple(0.76f, 0.78f, -18f),
        Triple(0.58f, 0.88f, 40f),
        Triple(0.86f, 0.88f, 14f),
    )
    floating.forEachIndexed { index, (fx, fy, angle) ->
        drawFloatingPetal(
            center = Offset(w * fx, h * fy),
            length = unit * if (index % 2 == 0) 0.058f else 0.044f,
            width = unit * if (index % 2 == 0) 0.028f else 0.021f,
            angleDegrees = angle,
            color = if (index % 3 == 0) petalAccent else if (index % 2 == 0) petalPrimary else petalSecondary,
        )
    }
}

private fun DrawScope.drawBlossom(
    center: Offset,
    radius: Float,
    petalColor: Color,
    centerColor: Color,
    rotationOffset: Float,
) {
    for (i in 0 until 5) {
        val angle = rotationOffset + i * 72f
        rotate(degrees = angle, pivot = center) {
            drawOval(
                color = petalColor,
                topLeft = Offset(center.x - radius * 0.34f, center.y - radius),
                size = Size(radius * 0.68f, radius * 0.88f),
            )
        }
    }
    drawCircle(
        color = centerColor,
        radius = radius * 0.22f,
        center = center,
    )
}

private fun DrawScope.drawFloatingPetal(
    center: Offset,
    length: Float,
    width: Float,
    angleDegrees: Float,
    color: Color,
) {
    rotate(degrees = angleDegrees, pivot = center) {
        val path = Path().apply {
            moveTo(center.x - length * 0.5f, center.y)
            cubicTo(
                center.x - length * 0.1f,
                center.y - width,
                center.x + length * 0.4f,
                center.y - width * 0.8f,
                center.x + length * 0.5f,
                center.y,
            )
            cubicTo(
                center.x + length * 0.4f,
                center.y + width * 0.8f,
                center.x - length * 0.1f,
                center.y + width,
                center.x - length * 0.5f,
                center.y,
            )
            close()
        }
        drawPath(path = path, color = color)
    }
}

private fun DrawScope.drawClouds(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val base = if (isDark) 0.18f else 0.28f
    val backCloud = colors.tertiaryContainer.copy(alpha = boosted(base * 0.80f, scale))
    val midCloud = colors.secondaryContainer.copy(alpha = boosted(base * 0.96f, scale))
    val frontCloud = colors.primaryContainer.copy(alpha = boosted(base * 1.12f, scale))

    // Upper-left airy cloud
    drawCloudCluster(
        center = Offset(w * 0.16f, h * 0.14f),
        width = w * 0.42f,
        height = h * 0.13f,
        color = backCloud,
    )
    // Upper-right airy cloud
    drawCloudCluster(
        center = Offset(w * 0.82f, h * 0.22f),
        width = w * 0.46f,
        height = h * 0.14f,
        color = midCloud,
    )
    // Soft bottom cloud bank
    drawCloudCluster(
        center = Offset(w * 0.24f, h * 0.90f),
        width = w * 0.62f,
        height = h * 0.18f,
        color = midCloud,
    )
    drawCloudCluster(
        center = Offset(w * 0.78f, h * 0.88f),
        width = w * 0.58f,
        height = h * 0.19f,
        color = backCloud,
    )
    drawCloudCluster(
        center = Offset(w * 0.50f, h * 0.95f),
        width = w * 0.68f,
        height = h * 0.18f,
        color = frontCloud,
    )
}

private fun DrawScope.drawCloudCluster(
    center: Offset,
    width: Float,
    height: Float,
    color: Color,
) {
    drawOval(
        color = color,
        topLeft = Offset(center.x - width * 0.5f, center.y - height * 0.28f),
        size = Size(width, height * 0.72f),
    )
    drawOval(
        color = color,
        topLeft = Offset(center.x - width * 0.34f, center.y - height * 0.62f),
        size = Size(width * 0.44f, height * 0.78f),
    )
    drawOval(
        color = color,
        topLeft = Offset(center.x - width * 0.04f, center.y - height * 0.72f),
        size = Size(width * 0.42f, height * 0.86f),
    )
}

private fun DrawScope.drawSunburst(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val origin = Offset(w * 0.92f, h * 0.08f)
    val maxRay = maxOf(w, h) * 1.15f
    val rayColor = colors.primaryContainer.copy(alpha = boosted(if (isDark) 0.16f else 0.26f, scale))
    val altRayColor = colors.tertiaryContainer.copy(alpha = boosted(if (isDark) 0.12f else 0.18f, scale))

    // Alternating gentle wedge rays fanning from top-right
    val rayCount = 9
    val startAngle = 92.0
    val stepAngle = 9.8
    for (i in 0 until rayCount) {
        val a1 = (startAngle + i * stepAngle) * (PI / 180.0)
        val a2 = (startAngle + i * stepAngle + stepAngle * 0.54) * (PI / 180.0)
        val rayPath = Path().apply {
            moveTo(origin.x, origin.y)
            lineTo(origin.x + (cos(a1) * maxRay).toFloat(), origin.y + (sin(a1) * maxRay).toFloat())
            lineTo(origin.x + (cos(a2) * maxRay).toFloat(), origin.y + (sin(a2) * maxRay).toFloat())
            close()
        }
        drawPath(path = rayPath, color = if (i % 2 == 0) rayColor else altRayColor)
    }

    // Concentric warm solar rings
    drawCircle(
        color = colors.tertiaryContainer.copy(alpha = boosted(if (isDark) 0.20f else 0.30f, scale)),
        radius = unit * 0.42f,
        center = origin,
    )
    drawCircle(
        color = colors.primaryContainer.copy(alpha = boosted(if (isDark) 0.28f else 0.40f, scale)),
        radius = unit * 0.28f,
        center = origin,
    )
    drawCircle(
        color = colors.primary.copy(alpha = boosted(if (isDark) 0.28f else 0.32f, scale)),
        radius = unit * 0.16f,
        center = origin,
    )
}

private fun DrawScope.drawAurora(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val base = if (isDark) 0.26f else 0.30f

    // Flowing aurora ribbon 1
    val ribbon1 = Path().apply {
        moveTo(-w * 0.05f, h * 0.26f)
        cubicTo(w * 0.25f, h * 0.08f, w * 0.55f, h * 0.34f, w * 1.05f, h * 0.14f)
        lineTo(w * 1.05f, h * 0.36f)
        cubicTo(w * 0.55f, h * 0.54f, w * 0.25f, h * 0.26f, -w * 0.05f, h * 0.44f)
        close()
    }
    drawPath(
        path = ribbon1,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                colors.primary.copy(alpha = boosted(base * 0.72f, scale)),
                colors.tertiary.copy(alpha = boosted(base * 0.50f, scale)),
                Color.Transparent,
            ),
            startY = h * 0.05f,
            endY = h * 0.52f,
        ),
    )

    // Flowing aurora ribbon 2
    val ribbon2 = Path().apply {
        moveTo(-w * 0.05f, h * 0.62f)
        cubicTo(w * 0.30f, h * 0.48f, w * 0.64f, h * 0.78f, w * 1.05f, h * 0.56f)
        lineTo(w * 1.05f, h * 0.80f)
        cubicTo(w * 0.64f, h * 0.98f, w * 0.30f, h * 0.68f, -w * 0.05f, h * 0.82f)
        close()
    }
    drawPath(
        path = ribbon2,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                colors.secondaryContainer.copy(alpha = boosted(base * 0.92f, scale)),
                colors.primaryContainer.copy(alpha = boosted(base * 0.82f, scale)),
                Color.Transparent,
            ),
            startY = h * 0.46f,
            endY = h * 0.96f,
        ),
    )

    // Delicate corner sparkles
    val sparkleColor = colors.primary.copy(alpha = boosted(if (isDark) 0.36f else 0.30f, scale))
    val softSparkle = colors.tertiary.copy(alpha = boosted(if (isDark) 0.28f else 0.24f, scale))
    drawSparkle(Offset(w * 0.16f, h * 0.12f), unit * 0.022f, sparkleColor)
    drawSparkle(Offset(w * 0.82f, h * 0.14f), unit * 0.018f, softSparkle)
    drawSparkle(Offset(w * 0.26f, h * 0.26f), unit * 0.013f, softSparkle)
    drawSparkle(Offset(w * 0.74f, h * 0.84f), unit * 0.017f, sparkleColor)
    drawSparkle(Offset(w * 0.18f, h * 0.86f), unit * 0.014f, softSparkle)
}

private fun DrawScope.drawGeometricGrid(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
    preview: Boolean,
    compact: Boolean,
) {
    val spacing = when {
        preview -> 10.dp.toPx()
        compact -> 18.dp.toPx()
        else -> 24.dp.toPx()
    }
    val minorColor = colors.outlineVariant.copy(alpha = boosted(if (isDark) 0.28f else 0.38f, scale))
    val majorColor = colors.primary.copy(alpha = boosted(if (isDark) 0.20f else 0.22f, scale))
    val minorStroke = 0.85.dp.toPx()
    val majorStroke = 1.25.dp.toPx()

    var x = 0f
    var col = 0
    while (x <= size.width) {
        val isMajor = col > 0 && col % 4 == 0
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = if (isMajor) majorStroke else minorStroke,
        )
        x += spacing
        col++
    }

    var y = 0f
    var row = 0
    while (y <= size.height) {
        val isMajor = row > 0 && row % 4 == 0
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = if (isMajor) majorStroke else minorStroke,
        )
        y += spacing
        row++
    }
}

private fun DrawScope.drawPaperCorners(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
    preview: Boolean,
    compact: Boolean,
) {
    val w = size.width
    val h = size.height
    val inset = when {
        preview -> 7.dp.toPx()
        compact -> 10.dp.toPx()
        else -> 14.dp.toPx()
    }
    val cornerLen = when {
        preview -> 11.dp.toPx()
        compact -> 18.dp.toPx()
        else -> 28.dp.toPx()
    }
    val frameColor = colors.outlineVariant.copy(alpha = boosted(if (isDark) 0.34f else 0.44f, scale))
    val accentColor = colors.primary.copy(alpha = boosted(if (isDark) 0.34f else 0.36f, scale))
    val cornerStroke = Stroke(width = if (preview) 1.6.dp.toPx() else 1.8.dp.toPx(), cap = StrokeCap.Round)

    // Delicate inner hairline frame
    drawRect(
        color = frameColor,
        topLeft = Offset(inset, inset),
        size = Size((w - inset * 2f).coerceAtLeast(0f), (h - inset * 2f).coerceAtLeast(0f)),
        style = Stroke(width = 1.dp.toPx()),
    )

    // Accent corner brackets
    val left = inset
    val right = w - inset
    val top = inset
    val bottom = h - inset

    val corners = Path().apply {
        // Top-left
        moveTo(left, top + cornerLen)
        lineTo(left, top)
        lineTo(left + cornerLen, top)
        // Top-right
        moveTo(right - cornerLen, top)
        lineTo(right, top)
        lineTo(right, top + cornerLen)
        // Bottom-left
        moveTo(left, bottom - cornerLen)
        lineTo(left, bottom)
        lineTo(left + cornerLen, bottom)
        // Bottom-right
        moveTo(right - cornerLen, bottom)
        lineTo(right, bottom)
        lineTo(right, bottom - cornerLen)
    }
    drawPath(path = corners, color = accentColor, style = cornerStroke)

    // Centered diamond ornament at top and bottom frame edges
    val diamondSize = if (preview) 3.dp.toPx() else 4.dp.toPx()
    drawDiamond(Offset(w * 0.5f, top), diamondSize, accentColor)
    drawDiamond(Offset(w * 0.5f, bottom), diamondSize, accentColor)
}

private fun DrawScope.drawDiamond(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path = path, color = color)
}

private enum class CoupleHairStyle {
    LONG_WAVY,
    BUN,
    SHORT_CROPPED,
    SHORT_CURLY,
    MEDIUM_WAVE,
}

private fun DrawScope.drawHeart(
    center: Offset,
    heartSize: Float,
    angleDegrees: Float,
    color: Color,
) {
    rotate(degrees = angleDegrees, pivot = center) {
        val half = heartSize * 0.5f
        val path = Path().apply {
            moveTo(center.x, center.y + half * 0.88f)
            cubicTo(
                center.x - half * 1.25f,
                center.y + half * 0.12f,
                center.x - half * 1.15f,
                center.y - half * 0.96f,
                center.x,
                center.y - half * 0.30f,
            )
            cubicTo(
                center.x + half * 1.15f,
                center.y - half * 0.96f,
                center.x + half * 1.25f,
                center.y + half * 0.12f,
                center.x,
                center.y + half * 0.88f,
            )
            close()
        }
        drawPath(path = path, color = color)
    }
}

private fun DrawScope.drawLoveHearts(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
    preview: Boolean,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val base = if (isDark) 0.24f else 0.34f
    val primaryHeart = colors.primary.copy(alpha = boosted(if (isDark) 0.34f else 0.36f, scale))
    val containerHeart = colors.primaryContainer.copy(alpha = boosted(base * 1.18f, scale))
    val tertiaryHeart = colors.tertiaryContainer.copy(alpha = boosted(base * 1.05f, scale))
    val secondaryHeart = colors.secondaryContainer.copy(alpha = boosted(base * 0.96f, scale))
    val ribbonColor = colors.primary.copy(alpha = boosted(if (isDark) 0.18f else 0.22f, scale))

    if (preview) {
        val ribbon = Path().apply {
            moveTo(w * 0.04f, h * 0.72f)
            cubicTo(w * 0.30f, h * 0.44f, w * 0.68f, h * 0.84f, w * 0.96f, h * 0.36f)
        }
        drawPath(
            path = ribbon,
            color = ribbonColor,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
        )
        drawHeart(Offset(w * 0.48f, h * 0.50f), unit * 0.46f, -10f, containerHeart)
        drawHeart(Offset(w * 0.68f, h * 0.36f), unit * 0.24f, 16f, primaryHeart)
        drawHeart(Offset(w * 0.28f, h * 0.68f), unit * 0.22f, -20f, tertiaryHeart)
        drawSparkle(Offset(w * 0.30f, h * 0.26f), unit * 0.055f, primaryHeart)
        drawSparkle(Offset(w * 0.76f, h * 0.68f), unit * 0.045f, primaryHeart)
        return
    }

    // Sweeping delicate ribbon lines framing top-left and bottom-right
    val ribbonBottom = Path().apply {
        moveTo(w * -0.04f, h * 0.86f)
        cubicTo(w * 0.24f, h * 0.76f, w * 0.58f, h * 0.96f, w * 1.04f, h * 0.66f)
    }
    drawPath(
        path = ribbonBottom,
        color = ribbonColor,
        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
    )
    val ribbonTop = Path().apply {
        moveTo(w * 0.56f, h * -0.02f)
        cubicTo(w * 0.68f, h * 0.14f, w * 0.86f, h * 0.08f, w * 1.04f, h * 0.22f)
    }
    drawPath(
        path = ribbonTop,
        color = ribbonColor,
        style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round),
    )

    // Layered hearts tucked along the margins
    drawHeart(Offset(w * 0.84f, h * 0.78f), unit * 0.26f, -12f, containerHeart)
    drawHeart(Offset(w * 0.72f, h * 0.86f), unit * 0.14f, 18f, primaryHeart)
    drawHeart(Offset(w * 0.91f, h * 0.62f), unit * 0.10f, 22f, tertiaryHeart)

    drawHeart(Offset(w * 0.14f, h * 0.16f), unit * 0.20f, -18f, tertiaryHeart)
    drawHeart(Offset(w * 0.25f, h * 0.11f), unit * 0.10f, 14f, primaryHeart)

    drawHeart(Offset(w * 0.84f, h * 0.15f), unit * 0.14f, 15f, secondaryHeart)
    drawHeart(Offset(w * 0.12f, h * 0.82f), unit * 0.16f, -14f, secondaryHeart)
    drawHeart(Offset(w * 0.22f, h * 0.89f), unit * 0.09f, 20f, primaryHeart)

    // Subtle sparkle accents
    drawSparkle(Offset(w * 0.76f, h * 0.24f), unit * 0.018f, primaryHeart)
    drawSparkle(Offset(w * 0.18f, h * 0.28f), unit * 0.015f, primaryHeart)
    drawSparkle(Offset(w * 0.66f, h * 0.72f), unit * 0.016f, primaryHeart)
    drawSparkle(Offset(w * 0.30f, h * 0.80f), unit * 0.013f, primaryHeart)
}

private fun DrawScope.drawCoupleScene(
    colors: ColorScheme,
    isDark: Boolean,
    scale: Float,
    compact: Boolean,
    preview: Boolean,
    leftHair: CoupleHairStyle,
    rightHair: CoupleHairStyle,
    showRainbowArch: Boolean,
) {
    val w = size.width
    val h = size.height
    val unit = min(w, h)
    val isFullScreen = !preview && !compact
    val horizonY = h * 0.79f
    val figureHeight = when {
        preview -> unit * 0.88f
        compact -> unit * 0.74f
        else -> min(unit * 0.58f, h * 0.36f)
    }
    val centerX = when {
        preview -> w * 0.50f
        compact -> w * 0.82f
        else -> w * 0.50f
    }
    val baseY = when {
        preview -> h * 0.98f
        compact -> h * 1.02f
        else -> horizonY + figureHeight * 0.02f
    }

    if (showRainbowArch) {
        drawRainbowArch(
            center = Offset(centerX, baseY),
            outerRadius = if (preview) figureHeight * 0.98f else figureHeight * 1.08f,
            bandWidth = if (preview) figureHeight * 0.072f else figureHeight * 0.076f,
            alpha = boosted(if (isDark) 0.16f else 0.22f, scale),
        )
    }

    val softAlpha = if (isDark) 0.22f else 0.32f
    val accentAlpha = if (isDark) 0.32f else 0.38f

    if (!preview) {
        val marginHeartPrimary = colors.primary.copy(alpha = boosted(if (isDark) 0.24f else 0.28f, scale))
        val marginHeartSoft = colors.tertiaryContainer.copy(alpha = boosted(softAlpha * 1.05f, scale))
        val marginHeartAlt = colors.primaryContainer.copy(alpha = boosted(softAlpha * 1.15f, scale))

        if (isFullScreen) {
            drawHeart(Offset(w * 0.14f, h * 0.16f), unit * 0.14f, -14f, marginHeartSoft)
            drawHeart(Offset(w * 0.23f, h * 0.12f), unit * 0.075f, 18f, marginHeartPrimary)
            drawHeart(Offset(w * 0.86f, h * 0.17f), unit * 0.12f, 16f, marginHeartAlt)
            drawHeart(Offset(w * 0.12f, h * 0.70f), unit * 0.11f, -16f, marginHeartAlt)
            drawHeart(Offset(w * 0.88f, h * 0.72f), unit * 0.10f, 14f, marginHeartSoft)
            drawSparkle(Offset(w * 0.78f, h * 0.24f), unit * 0.016f, marginHeartPrimary)
            drawSparkle(Offset(w * 0.26f, h * 0.24f), unit * 0.014f, marginHeartPrimary)
            drawSparkle(Offset(w * 0.18f, h * 0.63f), unit * 0.013f, marginHeartPrimary)
        } else {
            // Compact card: keep decorative hearts tucked on the left side away from the couple
            val swirl = Path().apply {
                moveTo(w * -0.02f, h * 0.84f)
                cubicTo(w * 0.18f, h * 0.78f, w * 0.38f, h * 0.92f, w * 0.56f, h * 0.96f)
            }
            drawPath(
                path = swirl,
                color = colors.primary.copy(alpha = boosted(if (isDark) 0.14f else 0.18f, scale)),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )
            drawHeart(Offset(w * 0.12f, h * 0.18f), unit * 0.18f, -14f, marginHeartSoft)
            drawHeart(Offset(w * 0.22f, h * 0.12f), unit * 0.10f, 18f, marginHeartPrimary)
            drawHeart(Offset(w * 0.14f, h * 0.84f), unit * 0.16f, -16f, marginHeartAlt)
            drawSparkle(Offset(w * 0.28f, h * 0.26f), unit * 0.022f, marginHeartPrimary)
        }
    }

    val partnerOffset = figureHeight * 0.21f
    val leftBodyColor = colors.secondaryContainer.copy(alpha = boosted(softAlpha * 1.25f, scale))
    val leftHairColor = colors.primary.copy(alpha = boosted(accentAlpha * 0.92f, scale))
    val rightBodyColor = colors.tertiaryContainer.copy(alpha = boosted(softAlpha * 1.25f, scale))
    val rightHairColor = colors.tertiary.copy(alpha = boosted(accentAlpha * 0.88f, scale))
    val skinHighlightColor = colors.primaryContainer.copy(alpha = boosted(softAlpha * 1.15f, scale))

    // Left partner (slightly tilted inward to the right)
    drawPersonSilhouette(
        anchorX = centerX - partnerOffset,
        baseY = baseY,
        figureHeight = figureHeight,
        facingRight = true,
        hairStyle = leftHair,
        bodyColor = leftBodyColor,
        headColor = skinHighlightColor,
        hairColor = leftHairColor,
    )

    // Right partner (slightly tilted inward to the left)
    drawPersonSilhouette(
        anchorX = centerX + partnerOffset,
        baseY = baseY,
        figureHeight = figureHeight,
        facingRight = false,
        hairStyle = rightHair,
        bodyColor = rightBodyColor,
        headColor = skinHighlightColor,
        hairColor = rightHairColor,
    )

    // Soft curved horizon in full-screen views to ground the silhouettes above the toolbar
    if (isFullScreen) {
        val edgeY = horizonY + h * 0.045f
        val peakY = baseY - figureHeight * 0.06f
        val controlY = 2f * peakY - edgeY
        val horizonPath = Path().apply {
            moveTo(0f, edgeY)
            quadraticTo(w * 0.50f, controlY, w, edgeY)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = horizonPath, color = colors.surface)
        drawPath(
            path = horizonPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    colors.secondaryContainer.copy(alpha = boosted(softAlpha * 0.58f, scale)),
                    colors.primaryContainer.copy(alpha = boosted(softAlpha * 0.32f, scale)),
                    colors.primaryContainer.copy(alpha = boosted(softAlpha * 0.14f, scale)),
                ),
                startY = peakY,
                endY = h,
            ),
        )
    }

    // Floating heart above and between the couple
    val heartColor = colors.primary.copy(alpha = boosted(if (isDark) 0.42f else 0.48f, scale))
    val miniHeartColor = colors.tertiary.copy(alpha = boosted(if (isDark) 0.34f else 0.40f, scale))
    drawHeart(
        center = Offset(centerX, baseY - figureHeight * 0.86f),
        heartSize = figureHeight * 0.16f,
        angleDegrees = -6f,
        color = heartColor,
    )
    drawHeart(
        center = Offset(centerX + figureHeight * 0.13f, baseY - figureHeight * 0.94f),
        heartSize = figureHeight * 0.085f,
        angleDegrees = 14f,
        color = miniHeartColor,
    )
}

private fun DrawScope.drawRainbowArch(
    center: Offset,
    outerRadius: Float,
    bandWidth: Float,
    alpha: Float,
) {
    val rainbowColors = listOf(
        Color(0xFFE57373),
        Color(0xFFFFB74D),
        Color(0xFFFFF176),
        Color(0xFF81C784),
        Color(0xFF64B5F6),
        Color(0xFFBA68C8),
    )
    val gap = bandWidth * 0.12f
    val stroke = Stroke(width = bandWidth, cap = StrokeCap.Round)
    rainbowColors.forEachIndexed { index, tint ->
        val radius = outerRadius - index * (bandWidth + gap)
        if (radius > 0f) {
            drawArc(
                color = tint.copy(alpha = alpha),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = stroke,
            )
        }
    }
}

private fun DrawScope.drawPersonSilhouette(
    anchorX: Float,
    baseY: Float,
    figureHeight: Float,
    facingRight: Boolean,
    hairStyle: CoupleHairStyle,
    bodyColor: Color,
    headColor: Color,
    hairColor: Color,
) {
    val dir = if (facingRight) 1f else -1f
    val back = -dir
    val headRadius = figureHeight * 0.142f
    val shoulderHalf = figureHeight * 0.195f
    val shoulderTopY = baseY - figureHeight * 0.43f
    val headCenter = Offset(anchorX + dir * figureHeight * 0.025f, baseY - figureHeight * 0.61f)

    // Back hair layer for long styles so it sits naturally behind shoulders
    when (hairStyle) {
        CoupleHairStyle.LONG_WAVY -> {
            val longHair = Path().apply {
                moveTo(headCenter.x + dir * headRadius * 0.15f, headCenter.y - headRadius * 1.05f)
                cubicTo(
                    headCenter.x + back * headRadius * 1.15f,
                    headCenter.y - headRadius * 1.12f,
                    headCenter.x + back * headRadius * 1.48f,
                    headCenter.y + headRadius * 0.50f,
                    headCenter.x + back * headRadius * 1.56f,
                    baseY - figureHeight * 0.25f,
                )
                cubicTo(
                    headCenter.x + back * headRadius * 1.12f,
                    baseY - figureHeight * 0.16f,
                    headCenter.x + back * headRadius * 0.42f,
                    baseY - figureHeight * 0.22f,
                    headCenter.x + back * headRadius * 0.15f,
                    headCenter.y + headRadius * 0.45f,
                )
                close()
            }
            drawPath(path = longHair, color = hairColor)
        }

        CoupleHairStyle.MEDIUM_WAVE -> {
            val mediumHair = Path().apply {
                moveTo(headCenter.x + dir * headRadius * 0.25f, headCenter.y - headRadius * 1.04f)
                cubicTo(
                    headCenter.x + back * headRadius * 1.18f,
                    headCenter.y - headRadius * 1.08f,
                    headCenter.x + back * headRadius * 1.42f,
                    headCenter.y + headRadius * 0.18f,
                    headCenter.x + back * headRadius * 1.24f,
                    headCenter.y + headRadius * 1.18f,
                )
                quadraticTo(
                    headCenter.x + back * headRadius * 0.40f,
                    headCenter.y + headRadius * 1.32f,
                    headCenter.x + dir * headRadius * 0.12f,
                    headCenter.y + headRadius * 0.72f,
                )
                close()
            }
            drawPath(path = mediumHair, color = hairColor)
        }

        CoupleHairStyle.BUN -> {
            drawCircle(
                color = hairColor,
                radius = headRadius * 0.48f,
                center = Offset(
                    headCenter.x + back * headRadius * 1.02f,
                    headCenter.y - headRadius * 0.46f,
                ),
            )
        }

        CoupleHairStyle.SHORT_CROPPED, CoupleHairStyle.SHORT_CURLY -> Unit
    }

    // Shoulders & torso
    val torso = Path().apply {
        moveTo(anchorX - shoulderHalf, baseY + figureHeight * 0.04f)
        cubicTo(
            anchorX - shoulderHalf * 1.06f,
            shoulderTopY + figureHeight * 0.10f,
            anchorX - shoulderHalf * 0.70f,
            shoulderTopY,
            anchorX,
            shoulderTopY,
        )
        cubicTo(
            anchorX + shoulderHalf * 0.70f,
            shoulderTopY,
            anchorX + shoulderHalf * 1.06f,
            shoulderTopY + figureHeight * 0.10f,
            anchorX + shoulderHalf,
            baseY + figureHeight * 0.04f,
        )
        close()
    }
    drawPath(path = torso, color = bodyColor)

    // Subtle neck connection
    drawOval(
        color = headColor,
        topLeft = Offset(headCenter.x - headRadius * 0.34f, headCenter.y + headRadius * 0.55f),
        size = Size(headRadius * 0.68f, figureHeight * 0.16f),
    )

    // Head
    drawCircle(
        color = headColor,
        radius = headRadius,
        center = headCenter,
    )

    // Crown / foreground hair contour for distinct silhouette
    when (hairStyle) {
        CoupleHairStyle.LONG_WAVY -> {
            val crown = Path().apply {
                moveTo(headCenter.x + back * headRadius * 0.96f, headCenter.y + headRadius * 0.12f)
                cubicTo(
                    headCenter.x + back * headRadius * 1.12f,
                    headCenter.y - headRadius * 1.24f,
                    headCenter.x + dir * headRadius * 0.58f,
                    headCenter.y - headRadius * 1.32f,
                    headCenter.x + dir * headRadius * 0.94f,
                    headCenter.y - headRadius * 0.24f,
                )
                quadraticTo(
                    headCenter.x + dir * headRadius * 0.28f,
                    headCenter.y - headRadius * 0.74f,
                    headCenter.x + back * headRadius * 0.44f,
                    headCenter.y + headRadius * 0.12f,
                )
                close()
            }
            drawPath(path = crown, color = hairColor)
        }

        CoupleHairStyle.BUN -> {
            val sleekCrown = Path().apply {
                moveTo(headCenter.x + back * headRadius * 0.98f, headCenter.y + headRadius * 0.20f)
                cubicTo(
                    headCenter.x + back * headRadius * 1.14f,
                    headCenter.y - headRadius * 1.16f,
                    headCenter.x + dir * headRadius * 0.62f,
                    headCenter.y - headRadius * 1.22f,
                    headCenter.x + dir * headRadius * 0.88f,
                    headCenter.y - headRadius * 0.36f,
                )
                quadraticTo(
                    headCenter.x + dir * headRadius * 0.24f,
                    headCenter.y - headRadius * 0.82f,
                    headCenter.x + back * headRadius * 0.46f,
                    headCenter.y + headRadius * 0.10f,
                )
                close()
            }
            drawPath(path = sleekCrown, color = hairColor)
        }

        CoupleHairStyle.SHORT_CROPPED -> {
            val shortCap = Path().apply {
                moveTo(headCenter.x + back * headRadius * 0.95f, headCenter.y + headRadius * 0.12f)
                cubicTo(
                    headCenter.x + back * headRadius * 1.12f,
                    headCenter.y - headRadius * 1.10f,
                    headCenter.x + dir * headRadius * 0.38f,
                    headCenter.y - headRadius * 1.40f,
                    headCenter.x + dir * headRadius * 0.96f,
                    headCenter.y - headRadius * 0.56f,
                )
                quadraticTo(
                    headCenter.x + dir * headRadius * 0.32f,
                    headCenter.y - headRadius * 0.78f,
                    headCenter.x + back * headRadius * 0.54f,
                    headCenter.y + headRadius * 0.12f,
                )
                close()
            }
            drawPath(path = shortCap, color = hairColor)
        }

        CoupleHairStyle.SHORT_CURLY -> {
            val puffs = listOf(
                Triple(back * 0.86f, -0.18f, 0.42f),
                Triple(back * 0.72f, -0.74f, 0.46f),
                Triple(back * 0.16f, -0.96f, 0.48f),
                Triple(dir * 0.40f, -0.86f, 0.44f),
                Triple(dir * 0.76f, -0.46f, 0.34f),
            )
            puffs.forEach { (ox, oy, rr) ->
                drawCircle(
                    color = hairColor,
                    radius = headRadius * rr,
                    center = Offset(headCenter.x + headRadius * ox, headCenter.y + headRadius * oy),
                )
            }
        }

        CoupleHairStyle.MEDIUM_WAVE -> {
            val waveCrown = Path().apply {
                moveTo(headCenter.x + back * headRadius * 1.04f, headCenter.y + headRadius * 0.34f)
                cubicTo(
                    headCenter.x + back * headRadius * 1.24f,
                    headCenter.y - headRadius * 1.18f,
                    headCenter.x + dir * headRadius * 0.66f,
                    headCenter.y - headRadius * 1.26f,
                    headCenter.x + dir * headRadius * 0.94f,
                    headCenter.y - headRadius * 0.26f,
                )
                quadraticTo(
                    headCenter.x + dir * headRadius * 0.20f,
                    headCenter.y - headRadius * 0.72f,
                    headCenter.x + back * headRadius * 0.52f,
                    headCenter.y + headRadius * 0.22f,
                )
                close()
            }
            drawPath(path = waveCrown, color = hairColor)
        }
    }
}
