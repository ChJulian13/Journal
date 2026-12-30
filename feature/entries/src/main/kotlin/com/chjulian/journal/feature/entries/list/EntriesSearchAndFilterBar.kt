package com.chjulian.journal.feature.entries.list

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.ExpressiveTagChip
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.component.segmentedListItems
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.EntryFilter
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.feature.entries.ui.formatDayNumber
import com.chjulian.journal.feature.entries.ui.formatEpochDayShort
import com.chjulian.journal.feature.entries.ui.formatMonthAndWeekday
import com.chjulian.journal.feature.entries.ui.stripMarkdown

private const val MaxQuickSearchTags = 4
private const val MaxQuickSearchMoods = 2

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntriesFilterChipsRow(
    filter: EntryFilter,
    availableTags: List<Tag>,
    onToggleFavorites: () -> Unit,
    onToggleWithAttachments: () -> Unit,
    onToggleDrafts: () -> Unit,
    onToggleMood: (Mood) -> Unit,
    onToggleTag: (String) -> Unit,
    onClearDayFilter: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
    onClearQuery: (() -> Unit)? = null,
) {
    val chipLabelStyle = LocalJournalFonts.current.chipLabel
    val exactEpochDay = filter.exactEpochDay
    val exactDayLabel = remember(exactEpochDay) {
        exactEpochDay?.let { "Día: ${formatEpochDayShort(it)}" }
    }
    val moodShapes = FilterChipDefaults.shapes()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (filter.query.isNotBlank() && onClearQuery != null) {
            ExpressiveTagChip(
                label = "\"${filter.query}\"",
                selected = true,
                leadingIcon = Icons.Rounded.Search,
                onRemove = onClearQuery,
            )
        }

        if (exactDayLabel != null) {
            ExpressiveTagChip(
                label = exactDayLabel,
                selected = true,
                leadingIcon = Icons.Rounded.CalendarToday,
                onRemove = onClearDayFilter,
            )
        }

        if (filter.hasActiveFilters) {
            AssistChip(
                onClick = onClearFilters,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.FilterAltOff,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize),
                    )
                },
                label = {
                    Text(
                        text = "Limpiar",
                        style = chipLabelStyle,
                        maxLines = 1,
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    labelColor = MaterialTheme.colorScheme.onErrorContainer,
                    leadingIconContentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                border = null,
            )
        }

        ExpressiveTagChip(
            label = "Favoritos",
            selected = filter.favoritesOnly,
            leadingIcon = if (filter.favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            onClick = onToggleFavorites,
        )

        ExpressiveTagChip(
            label = "Con adjuntos",
            selected = filter.withAttachmentsOnly,
            leadingIcon = Icons.Rounded.AttachFile,
            onClick = onToggleWithAttachments,
        )

        ExpressiveTagChip(
            label = "Borradores",
            selected = filter.draftsOnly,
            leadingIcon = Icons.Rounded.EditNote,
            onClick = onToggleDrafts,
        )

        Mood.entries.forEach { mood ->
            val selected = mood in filter.moods
            FilterChip(
                selected = selected,
                onClick = { onToggleMood(mood) },
                shapes = moodShapes,
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
                label = {
                    Text(
                        text = "${mood.emoji} ${mood.label}",
                        style = chipLabelStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
            )
        }

        availableTags.forEach { tag ->
            ExpressiveTagChip(
                label = "#${tag.name}",
                selected = tag.name in filter.tagNames,
                onClick = { onToggleTag(tag.name) },
            )
        }
    }
}

private data class SearchSuggestionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector? = null,
    val emoji: String? = null,
    val onClick: () -> Unit,
)

@Composable
fun EntriesExpandedSearchContent(
    uiState: EntriesUiState,
    onToggleFavorites: () -> Unit,
    onToggleWithAttachments: () -> Unit,
    onToggleDrafts: () -> Unit,
    onToggleMood: (Mood) -> Unit,
    onToggleTag: (String) -> Unit,
    onClearDayFilter: () -> Unit,
    onClearFilters: () -> Unit,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onEditEntry: ((String) -> Unit)? = null,
    onClearQuery: (() -> Unit)? = null,
) {
    val chipLabelStyle = LocalJournalFonts.current.chipLabel
    val rowColors = SegmentedListDefaults.itemColors(
        containerColor = MaterialTheme.colorScheme.surface,
    )
    val suggestions = remember(
        uiState.availableTags,
        onToggleTag,
        onToggleMood,
        onToggleFavorites,
    ) {
        buildList {
            uiState.availableTags.take(MaxQuickSearchTags).forEach { tag ->
                add(
                    SearchSuggestionItem(
                        id = "tag_${tag.id}",
                        title = "#${tag.name}",
                        subtitle = "Filtrar por etiqueta",
                        icon = Icons.Rounded.Tag,
                        onClick = { onToggleTag(tag.name) },
                    ),
                )
            }
            Mood.entries.take(MaxQuickSearchMoods).forEach { mood ->
                add(
                    SearchSuggestionItem(
                        id = "mood_${mood.name}",
                        title = "${mood.emoji} ${mood.label}",
                        subtitle = "Filtrar por estado de ánimo",
                        emoji = mood.emoji,
                        onClick = { onToggleMood(mood) },
                    ),
                )
            }
            add(
                SearchSuggestionItem(
                    id = "quick_favorites",
                    title = "Entradas favoritas",
                    subtitle = "Ver solo tus favoritas",
                    icon = Icons.Rounded.Favorite,
                    onClick = onToggleFavorites,
                ),
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing),
    ) {
        item(
            key = "search_filter_chips",
            contentType = "search_filter_chips",
        ) {
            EntriesFilterChipsRow(
                filter = uiState.filter,
                availableTags = uiState.availableTags,
                onToggleFavorites = onToggleFavorites,
                onToggleWithAttachments = onToggleWithAttachments,
                onToggleDrafts = onToggleDrafts,
                onToggleMood = onToggleMood,
                onToggleTag = onToggleTag,
                onClearDayFilter = onClearDayFilter,
                onClearQuery = onClearQuery,
                onClearFilters = onClearFilters,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }

        if (!uiState.filter.hasActiveFilters) {
            segmentedListItems(
                items = suggestions,
                key = { _, item -> "suggestion_${item.id}" },
                contentType = { _, _ -> "search_suggestion_item" },
                sectionTitle = "Sugerencias",
                sectionKey = "header_suggestions",
            ) { index, count, item ->
                SegmentedListRow(
                    index = index,
                    count = count,
                    title = item.title,
                    subtitle = item.subtitle,
                    onClick = item.onClick,
                    leadingIcon = if (item.emoji == null) item.icon else null,
                    leadingContent = item.emoji?.let { emoji ->
                        {
                            Text(
                                text = emoji,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.Rounded.NorthWest,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    colors = rowColors,
                )
            }

            item(
                key = "suggestions_spacer",
                contentType = "spacer",
            ) {
                Spacer(modifier = Modifier.height(SegmentedListDefaults.SectionSpacing))
            }
        }

        if (uiState.entries.isEmpty() && uiState.filter.hasActiveFilters) {
            item(
                key = "search_empty",
                contentType = "search_empty",
            ) {
                ExpressiveEmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = "Sin coincidencias",
                    body = "No encontramos entradas que coincidan con tu búsqueda o filtros actuales.",
                    actionLabel = "Limpiar filtros",
                    onAction = onClearFilters,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        } else {
            segmentedListItems(
                items = uiState.entries,
                key = { _, entry -> "result_${entry.id}" },
                contentType = { _, _ -> "search_result_item" },
                sectionTitle = if (uiState.filter.hasActiveFilters) {
                    "Resultados (${uiState.entries.size})"
                } else {
                    "Entradas recientes"
                },
                sectionKey = "header_results",
            ) { index, count, entry ->
                val title = entry.title.ifBlank {
                    if (entry.isDraft) "Borrador sin título" else "Entrada sin título"
                }
                val excerpt = remember(entry.bodyMarkdown) { stripMarkdown(entry.bodyMarkdown) }
                val subtitle = if (entry.isDraft) {
                    if (excerpt.isBlank()) "Borrador pendiente" else "Borrador · $excerpt"
                } else {
                    excerpt.ifBlank { null }
                }
                val dayNumber = remember(entry.createdAtEpochMs) { formatDayNumber(entry.createdAtEpochMs) }
                val monthWeekday = remember(entry.createdAtEpochMs) { formatMonthAndWeekday(entry.createdAtEpochMs) }
                val moodEmoji = entry.mood?.emoji

                SegmentedListRow(
                    index = index,
                    count = count,
                    title = title,
                    subtitle = subtitle,
                    onClick = {
                        if (entry.isDraft) {
                            onEditEntry?.invoke(entry.id) ?: onEntryClick(entry.id)
                        } else {
                            onEntryClick(entry.id)
                        }
                    },
                    leadingContent = {
                        if (moodEmoji != null) {
                            Text(
                                text = moodEmoji,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        } else {
                            Icon(
                                imageVector = if (entry.isDraft) Icons.Rounded.EditNote else Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = if (entry.isDraft) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    },
                    trailingContent = {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = dayNumber,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                            Text(
                                text = monthWeekday,
                                style = chipLabelStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    },
                    colors = rowColors,
                )
            }
        }
    }
}
