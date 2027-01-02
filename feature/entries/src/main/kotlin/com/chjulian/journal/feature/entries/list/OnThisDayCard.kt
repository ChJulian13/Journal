package com.chjulian.journal.feature.entries.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.theme.JournalFonts
import com.chjulian.journal.domain.model.OnThisDayMemory
import com.chjulian.journal.feature.entries.ui.stripMarkdown
import com.chjulian.journal.resources.R as StringsR

private val OnThisDayCardShape = RoundedCornerShape(24.dp)
private val MemoryRowShape = RoundedCornerShape(16.dp)

@Composable
fun OnThisDayCard(
    memories: List<OnThisDayMemory>,
    journalFonts: JournalFonts,
    onMemoryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (memories.isEmpty()) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = OnThisDayCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(StringsR.string.entries_on_this_day_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            memories.forEachIndexed { index, memory ->
                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                }
                OnThisDayMemoryRow(
                    memory = memory,
                    journalFonts = journalFonts,
                    onClick = { onMemoryClick(memory.entry.id) },
                )
            }
        }
    }
}

@Composable
private fun OnThisDayMemoryRow(
    memory: OnThisDayMemory,
    journalFonts: JournalFonts,
    onClick: () -> Unit,
) {
    val fallbackPreview = stringResource(StringsR.string.entries_on_this_day_fallback_preview)
    val previewText = remember(memory.entry.title, memory.entry.bodyMarkdown, fallbackPreview) {
        memory.entry.title.ifBlank { stripMarkdown(memory.entry.bodyMarkdown) }
            .ifBlank { fallbackPreview }
    }
    val localizedLabel = when (memory.label) {
        "Hace 1 mes" -> stringResource(StringsR.string.entries_on_this_day_1_month)
        "Hace 6 meses" -> stringResource(StringsR.string.entries_on_this_day_6_months)
        "Hace 1 año" -> stringResource(StringsR.string.entries_on_this_day_1_year)
        else -> memory.label
    }
    val moodEmoji = memory.entry.mood?.emoji

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MemoryRowShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SuggestionChip(
                    onClick = onClick,
                    label = {
                        Text(
                            text = localizedLabel,
                            style = journalFonts.chipLabel,
                            maxLines = 1,
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    border = null,
                )
                if (moodEmoji != null) {
                    Text(
                        text = moodEmoji,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Text(
                text = previewText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(StringsR.string.entries_on_this_day_open_cd),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
