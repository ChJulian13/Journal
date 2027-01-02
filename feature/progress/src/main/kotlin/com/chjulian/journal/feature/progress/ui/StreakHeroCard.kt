package com.chjulian.journal.feature.progress.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.ActivityHourBucket
import com.chjulian.journal.domain.model.ProgressSnapshot
import com.chjulian.journal.resources.R as StringsR
import java.text.NumberFormat
import java.util.Locale

private val HeroCardShape = RoundedCornerShape(32.dp)
private val HeroBadgeShape = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 10.dp,
    bottomEnd = 18.dp,
    bottomStart = 10.dp,
)
private val MetricsStripShape = RoundedCornerShape(22.dp)
private val BestStreakShape = RoundedCornerShape(16.dp)

@Composable
fun StreakHeroCard(
    snapshot: ProgressSnapshot,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        configuration.locales.get(0) ?: Locale.getDefault()
    }
    val formattedWords = remember(snapshot.totalWords, locale) {
        NumberFormat.getIntegerInstance(locale).format(snapshot.totalWords)
    }
    val mostActiveLabel = snapshot.mostActiveBucket?.let { stringResource(it.labelRes()) } ?: "—"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = HeroCardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            StreakHeroHeader(
                currentStreakDays = snapshot.currentStreakDays,
                longestStreakDays = snapshot.longestStreakDays,
            )
            StreakMetricsStrip(
                totalEntries = snapshot.totalEntries,
                formattedWords = formattedWords,
                mostActiveLabel = mostActiveLabel,
            )
        }
    }
}

@Composable
private fun StreakHeroHeader(
    currentStreakDays: Int,
    longestStreakDays: Int,
) {
    val journalFonts = LocalJournalFonts.current
    val dayWord = pluralStringResource(StringsR.plurals.progress_day_word, currentStreakDays)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(HeroBadgeShape)
                    .background(MaterialTheme.colorScheme.primary),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column {
                Text(
                    text = stringResource(StringsR.string.progress_streak_current_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = currentStreakDays.toString(),
                        style = journalFonts.heroMetric,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = dayWord,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }

        LongestStreakBadge(longestStreakDays = longestStreakDays)
    }
}

@Composable
private fun LongestStreakBadge(longestStreakDays: Int) {
    Surface(
        shape = BestStreakShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(StringsR.string.progress_streak_best_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = pluralStringResource(
                    StringsR.plurals.progress_days_count,
                    longestStreakDays,
                    longestStreakDays,
                ),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun StreakMetricsStrip(
    totalEntries: Int,
    formattedWords: String,
    mostActiveLabel: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MetricsStripShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.58f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CompactMetricItem(
                label = stringResource(StringsR.string.progress_metric_entries),
                value = totalEntries.toString(),
                modifier = Modifier.weight(1f),
            )
            CompactMetricItem(
                label = stringResource(StringsR.string.progress_metric_words),
                value = formattedWords,
                modifier = Modifier.weight(1f),
            )
            CompactMetricItem(
                label = stringResource(StringsR.string.progress_metric_most_active),
                value = mostActiveLabel,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CompactMetricItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun ActivityHourBucket.labelRes(): Int = when (this) {
    ActivityHourBucket.MORNING -> StringsR.string.progress_bucket_morning
    ActivityHourBucket.AFTERNOON -> StringsR.string.progress_bucket_afternoon
    ActivityHourBucket.EVENING -> StringsR.string.progress_bucket_evening
    ActivityHourBucket.NIGHT -> StringsR.string.progress_bucket_night
}
