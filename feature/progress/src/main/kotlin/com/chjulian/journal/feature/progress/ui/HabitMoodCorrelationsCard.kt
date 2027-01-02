package com.chjulian.journal.feature.progress.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveMilestoneBadge
import com.chjulian.journal.designsystem.component.ExpressiveSectionCard
import com.chjulian.journal.designsystem.component.ExpressiveShapeToken
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitMoodCorrelation
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.resources.R as StringsR
import java.util.Locale
import kotlin.math.abs

private val HabitCorrelationRowShape = RoundedCornerShape(18.dp)
private val DeltaBadgeShape = RoundedCornerShape(12.dp)
private val DarkBadgeContentColor = Color(0xFF1A1C22)

@Composable
fun HabitMoodCorrelationsCard(
    correlations: List<HabitMoodCorrelation>,
    modifier: Modifier = Modifier,
) {
    if (correlations.isEmpty()) return
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        configuration.locales.get(0) ?: Locale.getDefault()
    }

    ExpressiveSectionCard(
        modifier = modifier,
        title = stringResource(StringsR.string.progress_habit_mood_title),
        subtitle = stringResource(StringsR.string.progress_habit_mood_subtitle),
        icon = Icons.AutoMirrored.Rounded.TrendingUp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            correlations.forEach { correlation ->
                HabitMoodCorrelationRow(
                    correlation = correlation,
                    locale = locale,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitMoodCorrelationRow(
    correlation: HabitMoodCorrelation,
    locale: Locale,
) {
    val badgeContainerColor = remember(correlation.colorSeedArgb) {
        Color(correlation.colorSeedArgb)
    }
    val badgeContentColor = remember(badgeContainerColor) {
        if (badgeContainerColor.luminance() > 0.45f) DarkBadgeContentColor else Color.White
    }
    val doneScore = remember(correlation.avgMoodWhenDone, locale) {
        String.format(locale, "%.1f", correlation.avgMoodWhenDone)
    }
    val missedScore = remember(correlation.avgMoodWhenMissed, locale) {
        correlation.avgMoodWhenMissed?.let { String.format(locale, "%.1f", it) }
    }
    val daysLabel = pluralStringResource(
        StringsR.plurals.progress_days_count,
        correlation.completedDaysCount,
        correlation.completedDaysCount,
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = HabitCorrelationRowShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ExpressiveMilestoneBadge(
                shapeToken = correlation.shapeToken.toExpressiveShapeToken(),
                icon = correlation.iconKey.toImageVector(),
                unlocked = true,
                size = 44.dp,
                unlockedContainerColor = badgeContainerColor,
                unlockedContentColor = badgeContentColor,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = correlation.habitName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = daysLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Text(
                        text = stringResource(StringsR.string.progress_habit_mood_with_habit, doneScore),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    if (missedScore != null) {
                        Text(
                            text = stringResource(StringsR.string.progress_habit_mood_without_habit, missedScore),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            correlation.avgMoodWhenMissed?.let { missed ->
                MoodDeltaBadge(
                    delta = correlation.avgMoodWhenDone - missed,
                    locale = locale,
                )
            }
        }
    }
}

@Composable
private fun MoodDeltaBadge(
    delta: Float,
    locale: Locale,
) {
    val isPositive = delta >= 0.05f
    val isNegative = delta <= -0.05f
    val containerColor = when {
        isPositive -> MaterialTheme.colorScheme.primaryContainer
        isNegative -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val contentColor = when {
        isPositive -> MaterialTheme.colorScheme.onPrimaryContainer
        isNegative -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val deltaText = remember(delta, locale) {
        val absValue = String.format(locale, "%.1f", abs(delta))
        when {
            isPositive -> "+$absValue"
            isNegative -> "-$absValue"
            else -> String.format(locale, "%.1f", 0f)
        }
    }

    Surface(
        shape = DeltaBadgeShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (isPositive || isNegative) {
                Icon(
                    imageVector = if (isPositive) {
                        Icons.AutoMirrored.Rounded.TrendingUp
                    } else {
                        Icons.AutoMirrored.Rounded.TrendingDown
                    },
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = deltaText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
            )
        }
    }
}

private fun HabitIconKey.toImageVector(): ImageVector = when (this) {
    HabitIconKey.SELF_IMPROVEMENT -> Icons.Rounded.SelfImprovement
    HabitIconKey.MENU_BOOK -> Icons.Rounded.MenuBook
    HabitIconKey.FITNESS_CENTER -> Icons.Rounded.FitnessCenter
    HabitIconKey.WATER_DROP -> Icons.Rounded.WaterDrop
    HabitIconKey.BEDTIME -> Icons.Rounded.Bedtime
    HabitIconKey.EDIT_NOTE -> Icons.Rounded.EditNote
    HabitIconKey.DIRECTIONS_RUN -> Icons.Rounded.DirectionsRun
    HabitIconKey.MUSIC_NOTE -> Icons.Rounded.MusicNote
    HabitIconKey.PALETTE -> Icons.Rounded.Palette
    HabitIconKey.CHECK_CIRCLE -> Icons.Rounded.CheckCircle
}

private fun ProfileAvatarShape.toExpressiveShapeToken(): ExpressiveShapeToken = when (this) {
    ProfileAvatarShape.COOKIE_9 -> ExpressiveShapeToken.COOKIE_9
    ProfileAvatarShape.CLOVER_4 -> ExpressiveShapeToken.CLOVER_4
    ProfileAvatarShape.SUNNY -> ExpressiveShapeToken.SUNNY
    ProfileAvatarShape.FLOWER -> ExpressiveShapeToken.FLOWER
    ProfileAvatarShape.SOFT_BURST -> ExpressiveShapeToken.SOFT_BURST
    ProfileAvatarShape.ARCH -> ExpressiveShapeToken.ARCH
    ProfileAvatarShape.CIRCLE -> ExpressiveShapeToken.CIRCLE
    ProfileAvatarShape.HEART -> ExpressiveShapeToken.HEART
}
