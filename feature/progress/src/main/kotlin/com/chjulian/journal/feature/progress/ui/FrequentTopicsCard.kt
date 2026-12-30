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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chjulian.journal.designsystem.component.ExpressiveSectionCard
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.FrequentTopic
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.TagMoodCorrelation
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
        title = "Temas y contexto",
        subtitle = "Palabras clave, etiquetas y promedios de salud",
        icon = Icons.Rounded.Tag,
    ) {
        if (topics.isEmpty() && correlations.isEmpty() && !hasHealth) {
            Text(
                text = "Escribe un poco más o añade etiquetas y datos de salud para descubrir patrones.",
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
            text = "Palabras frecuentes",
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
    val spanishLocale = remember { Locale.forLanguageTag("es") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Correlación etiqueta y ánimo",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        correlations.forEach { correlation ->
            val mood = Mood.fromLevel(correlation.averageMood.roundToInt().coerceIn(1, 5))
            val scoreText = String.format(spanishLocale, "%.1f", correlation.averageMood)
            val entryWord = if (correlation.entryCount == 1) "entrada" else "entradas"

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
                            text = "${correlation.entryCount} $entryWord",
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
                                    text = "$scoreText/5",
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
    val spanishLocale = remember { Locale.forLanguageTag("es") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Promedios de salud",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (averageSteps != null) {
                val formatted = remember(averageSteps, spanishLocale) {
                    NumberFormat.getIntegerInstance(spanishLocale).format(averageSteps)
                }
                HealthAveragePill(
                    icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    label = "$formatted pasos",
                )
            }
            if (averageSleepMinutes != null) {
                HealthAveragePill(
                    icon = Icons.Rounded.Bedtime,
                    label = formatSleepDuration(averageSleepMinutes),
                )
            }
            if (averageActiveMinutes != null) {
                HealthAveragePill(
                    icon = Icons.Rounded.Bolt,
                    label = "$averageActiveMinutes min activos",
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

private fun formatSleepDuration(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
