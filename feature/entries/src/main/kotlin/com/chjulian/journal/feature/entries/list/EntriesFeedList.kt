package com.chjulian.journal.feature.entries.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SwipeActionSpec
import com.chjulian.journal.designsystem.component.SwipeActionsContainer
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EntriesFeedList(
    uiState: EntriesUiState,
    filesDirPath: String,
    listState: LazyListState,
    staggeredGridState: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    onToggleFavorites: () -> Unit,
    onToggleWithAttachments: () -> Unit,
    onToggleDrafts: () -> Unit,
    onToggleMood: (Mood) -> Unit,
    onToggleTag: (String) -> Unit,
    onClearDayFilter: () -> Unit,
    onClearFilters: () -> Unit,
    onEntryClick: (String) -> Unit,
    onEditEntry: (String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onToggleEntryFavorite: (String, Boolean) -> Unit,
    onCreateEntry: () -> Unit,
    modifier: Modifier = Modifier,
    selectedEntryId: String? = null,
    activeRadialEntryId: String? = null,
    onMasonryCardLongPress: (JournalEntry, IntRect) -> Unit = { _, _ -> },
) {
    val journalFonts = LocalJournalFonts.current
    val layoutDirection = LocalLayoutDirection.current
    val editContainerColor = MaterialTheme.colorScheme.primaryContainer
    val editContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val deleteContainerColor = MaterialTheme.colorScheme.errorContainer
    val deleteContentColor = MaterialTheme.colorScheme.onErrorContainer
    val editLabel = stringResource(StringsR.string.entries_action_edit)
    val deleteLabel = stringResource(StringsR.string.common_delete)
    var revealedEntryId by remember { mutableStateOf<String?>(null) }
    val resolvedPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
        top = contentPadding.calculateTopPadding() + 8.dp,
        end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
        bottom = contentPadding.calculateBottomPadding() + 96.dp,
    )

    LaunchedEffect(listState.isScrollInProgress, uiState.entriesLayoutMode) {
        if ((listState.isScrollInProgress || uiState.entriesLayoutMode == EntriesLayoutMode.MASONRY) &&
            revealedEntryId != null
        ) {
            revealedEntryId = null
        }
    }

    if (uiState.entriesLayoutMode == EntriesLayoutMode.MASONRY) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(minSize = 160.dp),
            state = staggeredGridState,
            modifier = modifier
                .fillMaxSize()
                .consumeWindowInsets(contentPadding),
            contentPadding = resolvedPadding,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp,
        ) {
            item(
                key = "filter_chips_bar",
                contentType = "filter_chips_bar",
                span = StaggeredGridItemSpan.FullLine,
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
                    onClearFilters = onClearFilters,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            if (!uiState.isLoading && !uiState.filter.hasActiveFilters && uiState.onThisDayMemories.isNotEmpty()) {
                item(
                    key = "on_this_day",
                    contentType = "on_this_day",
                    span = StaggeredGridItemSpan.FullLine,
                ) {
                    OnThisDayCard(
                        memories = uiState.onThisDayMemories,
                        journalFonts = journalFonts,
                        onMemoryClick = onEntryClick,
                    )
                }
            }

            when {
                uiState.isLoading -> {
                    item(
                        key = "loading_state",
                        contentType = "loading_state",
                        span = StaggeredGridItemSpan.FullLine,
                    ) {
                        ExpressiveLoadingState(
                            message = stringResource(StringsR.string.entries_feed_loading),
                            contained = true,
                            modifier = Modifier.padding(top = 48.dp),
                        )
                    }
                }

                uiState.entries.isEmpty() -> {
                    item(
                        key = "empty_state",
                        contentType = "empty_state",
                        span = StaggeredGridItemSpan.FullLine,
                    ) {
                        EntriesEmptyItem(
                            hasActiveFilters = uiState.filter.hasActiveFilters,
                            onClearFilters = onClearFilters,
                            onCreateEntry = onCreateEntry,
                        )
                    }
                }

                else -> {
                    items(
                        items = uiState.entries,
                        key = { it.id },
                        contentType = { "entry_masonry_card" },
                    ) { entry ->
                        JournalEntryMasonryCard(
                            entry = entry,
                            filesDirPath = filesDirPath,
                            isSelected = selectedEntryId != null && entry.id == selectedEntryId,
                            isRadialActive = activeRadialEntryId == entry.id,
                            journalFonts = journalFonts,
                            onClick = {
                                if (entry.isDraft) {
                                    onEditEntry(entry.id)
                                } else {
                                    onEntryClick(entry.id)
                                }
                            },
                            onLongPress = { bounds -> onMasonryCardLongPress(entry, bounds) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
        return
    }

    val isListMode = uiState.entriesLayoutMode == EntriesLayoutMode.LIST
    val verticalSpacing = if (isListMode) SegmentedListDefaults.ItemSpacing else 14.dp
    val headerBottomSpacing = if (isListMode) 12.dp else 0.dp

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(contentPadding),
        contentPadding = resolvedPadding,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
        item(key = "filter_chips_bar", contentType = "filter_chips_bar") {
            EntriesFilterChipsRow(
                filter = uiState.filter,
                availableTags = uiState.availableTags,
                onToggleFavorites = onToggleFavorites,
                onToggleWithAttachments = onToggleWithAttachments,
                onToggleDrafts = onToggleDrafts,
                onToggleMood = onToggleMood,
                onToggleTag = onToggleTag,
                onClearDayFilter = onClearDayFilter,
                onClearFilters = onClearFilters,
                modifier = Modifier.padding(bottom = if (isListMode) 12.dp else 4.dp),
            )
        }

        if (!uiState.isLoading && !uiState.filter.hasActiveFilters && uiState.onThisDayMemories.isNotEmpty()) {
            item(key = "on_this_day", contentType = "on_this_day") {
                OnThisDayCard(
                    memories = uiState.onThisDayMemories,
                    journalFonts = journalFonts,
                    onMemoryClick = onEntryClick,
                    modifier = if (headerBottomSpacing > 0.dp) {
                        Modifier.padding(bottom = headerBottomSpacing)
                    } else {
                        Modifier
                    },
                )
            }
        }

        when {
            uiState.isLoading -> {
                item(key = "loading_state", contentType = "loading_state") {
                    ExpressiveLoadingState(
                        message = stringResource(StringsR.string.entries_feed_loading),
                        contained = true,
                        modifier = Modifier.padding(top = 48.dp),
                    )
                }
            }

            uiState.entries.isEmpty() -> {
                item(key = "empty_state", contentType = "empty_state") {
                    EntriesEmptyItem(
                        hasActiveFilters = uiState.filter.hasActiveFilters,
                        onClearFilters = onClearFilters,
                        onCreateEntry = onCreateEntry,
                    )
                }
            }

            isListMode -> {
                val totalCount = uiState.entries.size
                itemsIndexed(
                    items = uiState.entries,
                    key = { _, entry -> entry.id },
                    contentType = { _, _ -> "entry_list_row" },
                ) { index, entry ->
                    val rowShape = SegmentedListDefaults.itemShapes(index = index, count = totalCount).shape
                    SwipeActionsContainer(
                        startAction = SwipeActionSpec(
                            label = editLabel,
                            icon = Icons.Rounded.Edit,
                            containerColor = editContainerColor,
                            contentColor = editContentColor,
                            onClick = { onEditEntry(entry.id) },
                        ),
                        endAction = SwipeActionSpec(
                            label = deleteLabel,
                            icon = Icons.Rounded.DeleteOutline,
                            containerColor = deleteContainerColor,
                            contentColor = deleteContentColor,
                            onClick = { onDeleteEntry(entry.id) },
                        ),
                        isRevealed = revealedEntryId == entry.id,
                        onRevealStateChange = { revealed ->
                            if (revealed) {
                                revealedEntryId = entry.id
                            } else if (revealedEntryId == entry.id) {
                                revealedEntryId = null
                            }
                        },
                        actionWidth = 76.dp,
                        actionShape = rowShape,
                        modifier = Modifier.animateItem(),
                    ) { isRevealed, closeSwipe ->
                        JournalEntryListRow(
                            entry = entry,
                            index = index,
                            count = totalCount,
                            filesDirPath = filesDirPath,
                            isSelected = selectedEntryId != null && entry.id == selectedEntryId,
                            journalFonts = journalFonts,
                            onClick = {
                                if (isRevealed) {
                                    closeSwipe()
                                } else if (entry.isDraft) {
                                    onEditEntry(entry.id)
                                } else {
                                    onEntryClick(entry.id)
                                }
                            },
                            onToggleFavorite = {
                                onToggleEntryFavorite(entry.id, entry.isFavorite)
                            },
                        )
                    }
                }
            }

            else -> {
                items(
                    items = uiState.entries,
                    key = { it.id },
                    contentType = { "entry_card" },
                ) { entry ->
                    SwipeActionsContainer(
                        startAction = SwipeActionSpec(
                            label = editLabel,
                            icon = Icons.Rounded.Edit,
                            containerColor = editContainerColor,
                            contentColor = editContentColor,
                            onClick = { onEditEntry(entry.id) },
                        ),
                        endAction = SwipeActionSpec(
                            label = deleteLabel,
                            icon = Icons.Rounded.DeleteOutline,
                            containerColor = deleteContainerColor,
                            contentColor = deleteContentColor,
                            onClick = { onDeleteEntry(entry.id) },
                        ),
                        isRevealed = revealedEntryId == entry.id,
                        onRevealStateChange = { revealed ->
                            if (revealed) {
                                revealedEntryId = entry.id
                            } else if (revealedEntryId == entry.id) {
                                revealedEntryId = null
                            }
                        },
                        modifier = Modifier.animateItem(),
                    ) { isRevealed, closeSwipe ->
                        JournalEntryCard(
                            entry = entry,
                            filesDirPath = filesDirPath,
                            mediaLayoutMode = uiState.mediaLayoutMode,
                            isSelected = selectedEntryId != null && entry.id == selectedEntryId,
                            journalFonts = journalFonts,
                            onClick = {
                                if (isRevealed) {
                                    closeSwipe()
                                } else if (entry.isDraft) {
                                    onEditEntry(entry.id)
                                } else {
                                    onEntryClick(entry.id)
                                }
                            },
                            onToggleFavorite = {
                                onToggleEntryFavorite(entry.id, entry.isFavorite)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EntriesEmptyItem(
    hasActiveFilters: Boolean,
    onClearFilters: () -> Unit,
    onCreateEntry: () -> Unit,
) {
    if (hasActiveFilters) {
        ExpressiveEmptyState(
            icon = Icons.Rounded.SearchOff,
            title = stringResource(StringsR.string.entries_empty_filtered_title),
            body = stringResource(StringsR.string.entries_empty_filtered_body),
            actionLabel = stringResource(StringsR.string.entries_action_clear_filters),
            onAction = onClearFilters,
            modifier = Modifier.padding(top = 24.dp),
        )
    } else {
        ExpressiveEmptyState(
            icon = Icons.Rounded.AutoStories,
            title = stringResource(StringsR.string.entries_empty_initial_title),
            body = stringResource(StringsR.string.entries_empty_initial_body),
            actionLabel = stringResource(StringsR.string.entries_empty_initial_action),
            onAction = onCreateEntry,
            modifier = Modifier.padding(top = 24.dp),
        )
    }
}
