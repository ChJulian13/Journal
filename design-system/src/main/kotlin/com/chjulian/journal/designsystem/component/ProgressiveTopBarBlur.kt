package com.chjulian.journal.designsystem.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Applies Compose 1.13+ native progressive vertical blur over the top app bar zone.
 *
 * Reads [scrollProgress] inside the layer block to avoid recompositions while scrolling.
 * On API 33+, renders a spatially-varying blur gradient; on API 29-32 it is safely ignored
 * and paired with [ProgressiveTopBarScrim].
 */
fun Modifier.progressiveTopBlur(
    blurZoneHeight: Dp,
    scrollProgress: () -> Float,
    maxBlurRadius: Dp = 20.dp,
    midBlurRadius: Dp = 10.dp,
    transitionHeight: Dp = 24.dp,
): Modifier = this.blur {
    val progress = scrollProgress().coerceIn(0f, 1f)
    val totalHeight = size.height
    if (progress > 0.001f && totalHeight > 0.dp && blurZoneHeight > 0.dp) {
        val topFraction = (blurZoneHeight / totalHeight).coerceIn(0.02f, 0.45f)
        val fadeEndFraction = ((blurZoneHeight + transitionHeight) / totalHeight)
            .coerceIn(topFraction + 0.02f, 0.55f)
        blurRadiusSpec = BlurRadiusSpec.verticalGradient(
            stops = listOf(
                BlurStop(fraction = 0f, radius = maxBlurRadius * progress),
                BlurStop(fraction = topFraction, radius = midBlurRadius * progress),
                BlurStop(fraction = fadeEndFraction, radius = 0.dp),
                BlurStop(fraction = 1f, radius = 0.dp),
            ),
        )
    }
    edgeTreatment = BlurredEdgeTreatment.Rectangle
}

/**
 * Soft translucent vertical scrim drawn underneath a transparent top app bar as content scrolls.
 * Reads [scrollProgress] in the draw phase to avoid recompositions.
 */
@Composable
fun ProgressiveTopBarScrim(
    scrimHeight: Dp,
    scrollProgress: () -> Float,
    modifier: Modifier = Modifier,
    transitionHeight: Dp = 24.dp,
    color: Color = MaterialTheme.colorScheme.surface,
) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(scrimHeight + transitionHeight)
            .drawBehind {
                val progress = scrollProgress().coerceIn(0f, 1f)
                if (progress <= 0.001f) return@drawBehind
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to color.copy(alpha = 0.86f * progress),
                            0.62f to color.copy(alpha = 0.56f * progress),
                            1.00f to Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height,
                    ),
                )
            },
    )
}

fun LazyListState.topScrollProgress(thresholdPx: Float = 72f): Float {
    if (firstVisibleItemIndex > 0) return 1f
    if (thresholdPx <= 0f) return 0f
    return (firstVisibleItemScrollOffset / thresholdPx).coerceIn(0f, 1f)
}

fun LazyStaggeredGridState.topScrollProgress(thresholdPx: Float = 72f): Float {
    if (firstVisibleItemIndex > 0) return 1f
    if (thresholdPx <= 0f) return 0f
    return (firstVisibleItemScrollOffset / thresholdPx).coerceIn(0f, 1f)
}

fun ScrollState.topScrollProgress(thresholdPx: Float = 72f): Float {
    if (thresholdPx <= 0f) return 0f
    return (value / thresholdPx).coerceIn(0f, 1f)
}
