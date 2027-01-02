package com.chjulian.journal.feature.progress.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.component.ExpressiveSectionCard
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.MoodTrendPoint
import com.chjulian.journal.resources.R as StringsR
import java.util.Locale

private val BarShape = RoundedCornerShape(8.dp)

@Composable
fun MoodTrendChartCard(
    moodTrend: List<MoodTrendPoint>,
    moodDistribution: Map<Mood, Int>,
    averageMoodLevel: Float?,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        configuration.locales.get(0) ?: Locale.getDefault()
    }
    val subtitle = if (averageMoodLevel != null) {
        val formatted = remember(averageMoodLevel, locale) {
            String.format(locale, "%.1f", averageMoodLevel)
        }
        stringResource(StringsR.string.progress_mood_trend_avg_subtitle, formatted)
    } else {
        stringResource(StringsR.string.progress_mood_trend_default_subtitle)
    }

    ExpressiveSectionCard(
        modifier = modifier,
        title = stringResource(StringsR.string.progress_mood_trend_title),
        subtitle = subtitle,
        icon = Icons.AutoMirrored.Rounded.ShowChart,
    ) {
        if (moodTrend.isEmpty()) {
            Text(
                text = stringResource(StringsR.string.progress_mood_trend_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            MoodTrendLineChart(
                points = moodTrend,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (moodDistribution.isNotEmpty()) {
            MoodDistributionSection(
                distribution = moodDistribution,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MoodTrendLineChart(
    points: List<MoodTrendPoint>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val dotHaloColor = MaterialTheme.colorScheme.surfaceContainerLow
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = Mood.GREAT.emoji, fontSize = 13.sp)
                Text(text = Mood.NEUTRAL.emoji, fontSize = 13.sp)
                Text(text = Mood.VERY_BAD.emoji, fontSize = 13.sp)
            }

            Spacer(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .drawWithCache {
                        val hPad = 10.dp.toPx()
                        val vPad = 12.dp.toPx()
                        val chartW = (size.width - hPad * 2f).coerceAtLeast(1f)
                        val chartH = (size.height - vPad * 2f).coerceAtLeast(1f)
                        val coords = points.mapIndexed { index, point ->
                            val x = if (points.size == 1) {
                                hPad + chartW / 2f
                            } else {
                                hPad + (index.toFloat() / (points.size - 1)) * chartW
                            }
                            val normalized = ((point.averageMood.coerceIn(1f, 5f) - 1f) / 4f)
                            val y = vPad + chartH * (1f - normalized)
                            Offset(x, y)
                        }
                        val linePath = buildSmoothPath(coords)
                        val fillPath = Path().apply {
                            if (coords.size > 1) {
                                addPath(linePath)
                                lineTo(coords.last().x, vPad + chartH)
                                lineTo(coords.first().x, vPad + chartH)
                                close()
                            }
                        }
                        val fillBrush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                            startY = vPad,
                            endY = vPad + chartH,
                        )
                        val strokeStyle = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        )
                        val dotRadius = 4.5.dp.toPx()
                        val haloRadius = 7.dp.toPx()
                        val gridStroke = 1.dp.toPx()

                        onDrawBehind {
                            for (level in 0..4) {
                                val y = vPad + chartH * (level / 4f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = gridStroke,
                                )
                            }
                            if (coords.size > 1) {
                                drawPath(path = fillPath, brush = fillBrush)
                                drawPath(path = linePath, color = lineColor, style = strokeStyle)
                            }
                            coords.forEach { pt ->
                                drawCircle(color = dotHaloColor, radius = haloRadius, center = pt)
                                drawCircle(color = lineColor, radius = dotRadius, center = pt)
                            }
                        }
                    },
            )
        }

        ChartAxisLabels(points = points)
    }
}

@Composable
private fun ChartAxisLabels(points: List<MoodTrendPoint>) {
    val first = points.firstOrNull()?.label.orEmpty()
    val middle = if (points.size >= 3) points[points.size / 2].label else ""
    val last = if (points.size >= 2) points.last().label else ""

    Row(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.width(24.dp))
        Text(
            text = first,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = middle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = last,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MoodDistributionSection(
    distribution: Map<Mood, Int>,
    modifier: Modifier = Modifier,
) {
    val orderedMoods = remember { Mood.entries.reversed() }
    val maxCount = remember(distribution) {
        (distribution.values.maxOrNull() ?: 1).coerceAtLeast(1)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(StringsR.string.progress_mood_distribution_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        orderedMoods.forEach { mood ->
            val count = distribution[mood] ?: 0
            val fraction = (count.toFloat() / maxCount).coerceIn(0f, 1f)
            MoodDistributionBarRow(
                mood = mood,
                count = count,
                fraction = fraction,
            )
        }
    }
}

@Composable
private fun MoodDistributionBarRow(
    mood: Mood,
    count: Int,
    fraction: Float,
) {
    val barColor = when (mood) {
        Mood.GREAT, Mood.GOOD -> MaterialTheme.colorScheme.primary
        Mood.NEUTRAL -> MaterialTheme.colorScheme.outline
        Mood.BAD -> MaterialTheme.colorScheme.tertiary
        Mood.VERY_BAD -> MaterialTheme.colorScheme.secondary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = mood.emoji, fontSize = 16.sp)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(BarShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(BarShape)
                        .background(barColor),
                )
            }
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(24.dp),
        )
    }
}

private fun buildSmoothPath(coords: List<Offset>): Path {
    val path = Path()
    if (coords.isEmpty()) return path
    path.moveTo(coords.first().x, coords.first().y)
    for (i in 0 until coords.lastIndex) {
        val current = coords[i]
        val next = coords[i + 1]
        val midX = (current.x + next.x) / 2f
        path.cubicTo(
            x1 = midX,
            y1 = current.y,
            x2 = midX,
            y2 = next.y,
            x3 = next.x,
            y3 = next.y,
        )
    }
    return path
}
