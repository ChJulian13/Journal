package com.chjulian.journal.feature.progress.ui

import android.content.res.Resources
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.component.ExpressiveSectionCard
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.FrequentTopic
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.TagMoodCorrelation
import com.chjulian.journal.resources.R as StringsR
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val CorrelationRowShape = RoundedCornerShape(16.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FrequentTopicsCard(
    topics: List<FrequentTopic>,
    correlations: List<TagMoodCorrelation>,
    averageSteps: Int?,
    averageSleepMinutes: Int?,
    averageActiveMinutes: Int?,
    modifier: Modifier = Modifier,
) {
    val hasHealth = averageSteps != null || averageSleepMinutes != null || averageActiveMinutes != null

    ExpressiveSectionCard(
        modifier = modifier,
        title = stringResource(StringsR.string.progress_topics_title),
        subtitle = stringResource(StringsR.string.progress_topics_subtitle),
        icon = Icons.Rounded.Tag,
    ) {
        if (topics.isEmpty() && correlations.isEmpty() && !hasHealth) {
            Text(
                text = stringResource(StringsR.string.progress_topics_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@ExpressiveSectionCard
        }

        if (topics.isNotEmpty()) {
            TopicChipsSection(topics = topics)
        }
        if (correlations.isNotEmpty()) {
            TagMoodCorrelationsSection(correlations = correlations)
        }
        if (hasHealth) {
            HealthAveragesSection(
                averageSteps = averageSteps,
                averageSleepMinutes = averageSleepMinutes,
                averageActiveMinutes = averageActiveMinutes,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicChipsSection(topics: List<FrequentTopic>) {
    val chipStyle = LocalJournalFonts.current.chipLabel
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.progress_topics_frequent_words),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            topics.forEach { topic ->
                SuggestionChip(
                    onClick = {},
                    label = {
                        Text(
                            text = "${topic.word} · ${topic.count}",
                            style = chipStyle.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = null,
                )
            }
        }
    }
}

@Composable
private fun TagMoodCorrelationsSection(correlations: List<TagMoodCorrelation>) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        configuration.locales.get(0) ?: Locale.getDefault()
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.progress_topics_tag_mood),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        correlations.forEach { correlation ->
            val mood = Mood.fromLevel(correlation.averageMood.roundToInt().coerceIn(1, 5))
            val scoreText = String.format(locale, "%.1f", correlation.averageMood)
            val entryCountLabel = pluralStringResource(
                StringsR.plurals.progress_entries_count,
                correlation.entryCount,
                correlation.entryCount,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CorrelationRowShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "#${correlation.tagName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = entryCountLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SuggestionChip(
                        onClick = {},
                        label = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(text = mood?.emoji ?: "😐", fontSize = 14.sp)
                                Text(
                                    text = stringResource(
                                        StringsR.string.progress_topics_score_out_of_five,
                                        scoreText,
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        border = null,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HealthAveragesSection(
    averageSteps: Int?,
    averageSleepMinutes: Int?,
    averageActiveMinutes: Int?,
) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        configuration.locales.get(0) ?: Locale.getDefault()
    }
    val resources = LocalContext.current.resources
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(StringsR.string.progress_topics_health_averages),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (averageSteps != null) {
                val formatted = remember(averageSteps, locale) {
                    NumberFormat.getIntegerInstance(locale).format(averageSteps)
                }
                HealthAveragePill(
                    icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    label = pluralStringResource(
                        StringsR.plurals.progress_health_steps,
                        averageSteps,
                        formatted,
                    ),
                )
            }
            if (averageSleepMinutes != null) {
                HealthAveragePill(
                    icon = Icons.Rounded.Bedtime,
                    label = formatSleepDuration(resources, averageSleepMinutes),
                )
            }
            if (averageActiveMinutes != null) {
                HealthAveragePill(
                    icon = Icons.Rounded.Bolt,
                    label = pluralStringResource(
                        StringsR.plurals.progress_health_active_minutes,
                        averageActiveMinutes,
                        averageActiveMinutes,
                    ),
                )
            }
        }
    }
}

@Composable
private fun HealthAveragePill(
    icon: ImageVector,
    label: String,
) {
    AssistChip(
        onClick = {},
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        border = null,
    )
}

private fun formatSleepDuration(resources: Resources, totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) {
        resources.getString(StringsR.string.progress_health_sleep_hm, hours, minutes)
    } else {
        resources.getString(StringsR.string.progress_health_sleep_m, minutes)
    }
}
