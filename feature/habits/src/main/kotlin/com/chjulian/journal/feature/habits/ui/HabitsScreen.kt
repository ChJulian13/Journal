package com.chjulian.journal.feature.habits.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveConfirmDialog
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitDailyItem
import com.chjulian.journal.feature.habits.HabitsUiState
import com.chjulian.journal.feature.habits.HabitsViewModel
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HabitsScreen(
    onOpenHabitDetail: (habitId: String) -> Unit,
    onCreateHabit: () -> Unit,
    onEditHabit: (habitId: String) -> Unit,
    onCreateJournalSummary: (title: String, bodyMarkdown: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    var habitPendingDeletion by remember { mutableStateOf<Habit?>(null) }

    val resolvedStatusMessage = state.statusMessageRes?.let { stringResource(it) } ?: state.statusMessage
    LaunchedEffect(resolvedStatusMessage) {
        val message = resolvedStatusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            HabitsTopBar(
                archivedCount = state.archivedHabits.size,
                onOpenArchived = viewModel::openArchivedSheet,
            )
        },
        floatingActionButton = {
            MediumFloatingActionButton(
                onClick = onCreateHabit,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(StringsR.string.habits_action_new),
                    modifier = Modifier.size(FloatingActionButtonDefaults.MediumIconSize),
                )
            }
        },
    ) { innerPadding ->
        val listState = rememberLazyListState()
        val topBlurZone = innerPadding.calculateTopPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            HabitsContent(
                state = state,
                todayEpochDay = viewModel.todayEpochDay,
                isDark = isDark,
                listState = listState,
                contentPadding = innerPadding,
                onCompletionHaptic = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onSelectDate = viewModel::selectDate,
                onSummarizeClick = {
                    val summary = viewModel.buildJournalSummary()
                    onCreateJournalSummary(summary.title, summary.bodyMarkdown)
                },
                onCreateFirstHabit = onCreateHabit,
                onOpenHabitDetail = onOpenHabitDetail,
                onToggleBinary = viewModel::toggleBinaryHabit,
                onToggleQuantitativeComplete = viewModel::toggleCompleteQuantitativeHabit,
                onIncrement = viewModel::incrementQuantitativeHabit,
                onDecrement = viewModel::decrementQuantitativeHabit,
                onEditHabit = { habit -> onEditHabit(habit.id) },
                onArchiveHabit = { habit -> viewModel.archiveHabit(habit.id) },
                onRequestDeleteHabit = { habit -> habitPendingDeletion = habit },
                modifier = Modifier.progressiveTopBlur(
                    blurZoneHeight = topBlurZone,
                    scrollProgress = { listState.topScrollProgress() },
                ),
            )

            ProgressiveTopBarScrim(
                scrimHeight = topBlurZone,
                scrollProgress = { listState.topScrollProgress() },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }

    if (state.showArchivedSheet) {
        ArchivedHabitsSheet(
            archivedHabits = state.archivedHabits,
            isDark = isDark,
            onRestore = { habit -> viewModel.restoreHabit(habit.id) },
            onRequestDelete = { habit -> habitPendingDeletion = habit },
            onDismiss = viewModel::dismissArchivedSheet,
        )
    }

    val pendingDelete = habitPendingDeletion
    if (pendingDelete != null) {
        ExpressiveConfirmDialog(
            title = stringResource(StringsR.string.habits_delete_dialog_title),
            message = stringResource(StringsR.string.habits_delete_dialog_message, pendingDelete.name),
            confirmLabel = stringResource(StringsR.string.common_delete),
            isDestructive = true,
            onConfirm = {
                habitPendingDeletion = null
                viewModel.deleteHabit(pendingDelete.id)
            },
            onDismiss = { habitPendingDeletion = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitsTopBar(
    archivedCount: Int,
    onOpenArchived: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(StringsR.string.habits_title),
                style = LocalJournalFonts.current.topBarBrand,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        actions = {
            IconButton(
                onClick = onOpenArchived,
                modifier = Modifier.padding(end = 4.dp),
            ) {
                BadgedBox(
                    badge = {
                        if (archivedCount > 0) {
                            Badge {
                                Text(text = archivedCount.coerceAtMost(99).toString())
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Archive,
                        contentDescription = stringResource(StringsR.string.habits_action_archived),
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ),
    )
}

@Composable
private fun HabitsContent(
    state: HabitsUiState,
    todayEpochDay: Long,
    isDark: Boolean,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onCompletionHaptic: () -> Unit,
    onSelectDate: (Long) -> Unit,
    onSummarizeClick: () -> Unit,
    onCreateFirstHabit: () -> Unit,
    onOpenHabitDetail: (String) -> Unit,
    onToggleBinary: (HabitDailyItem) -> Unit,
    onToggleQuantitativeComplete: (HabitDailyItem) -> Unit,
    onIncrement: (HabitDailyItem) -> Unit,
    onDecrement: (HabitDailyItem) -> Unit,
    onEditHabit: (Habit) -> Unit,
    onArchiveHabit: (Habit) -> Unit,
    onRequestDeleteHabit: (Habit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val resolvedPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
        top = contentPadding.calculateTopPadding() + 8.dp,
        end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
        bottom = contentPadding.calculateBottomPadding() + 104.dp,
    )

    val scheduledItems = remember(state.overview.items) {
        state.overview.items.filter { it.isScheduledForDate }
    }
    val otherDayItems = remember(state.overview.items) {
        state.overview.items.filter { !it.isScheduledForDate }
    }
    var showOtherDays by remember { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(contentPadding),
        contentPadding = resolvedPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            state.isLoading -> {
                item(key = "habits_loading", contentType = "loading_state") {
                    ExpressiveLoadingState(
                        message = stringResource(StringsR.string.habits_loading),
                        contained = true,
                        modifier = Modifier.padding(top = 64.dp),
                    )
                }
            }

            state.overview.items.isEmpty() -> {
                item(key = "habits_empty", contentType = "empty_state") {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.SelfImprovement,
                        title = stringResource(StringsR.string.habits_empty_title),
                        body = stringResource(StringsR.string.habits_empty_body),
                        actionLabel = stringResource(StringsR.string.habits_empty_action),
                        onAction = onCreateFirstHabit,
                        modifier = Modifier.padding(top = 48.dp),
                    )
                }
            }

            else -> {
                item(key = "habits_week_strip", contentType = "week_strip_card") {
                    HabitsWeekStripCard(
                        selectedEpochDay = state.overview.selectedEpochDay,
                        todayEpochDay = todayEpochDay,
                        completedCount = state.overview.completedTodayCount,
                        scheduledCount = state.overview.scheduledTodayCount,
                        weeklyCompletionByDay = state.overview.weeklyCompletionByDay,
                        onSelectDate = onSelectDate,
                        onSummarizeClick = onSummarizeClick,
                    )
                }

                item(key = "scheduled_header", contentType = "section_header") {
                    SectionHeaderRow(
                        title = stringResource(
                            if (state.overview.selectedEpochDay == todayEpochDay) {
                                StringsR.string.habits_section_scheduled_today
                            } else {
                                StringsR.string.habits_section_scheduled_day
                            },
                        ),
                        count = scheduledItems.size,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                if (scheduledItems.isEmpty()) {
                    item(key = "no_scheduled_note", contentType = "info_note") {
                        Text(
                            text = stringResource(StringsR.string.habits_no_scheduled_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    items(
                        items = scheduledItems,
                        key = { "scheduled_${it.habit.id}" },
                        contentType = { "habit_checkin_card" },
                    ) { item ->
                        HabitCheckInCard(
                            item = item,
                            selectedEpochDay = state.overview.selectedEpochDay,
                            isDark = isDark,
                            onOpenDetail = { onOpenHabitDetail(item.habit.id) },
                            onCompletionHaptic = onCompletionHaptic,
                            onToggleBinary = { onToggleBinary(item) },
                            onToggleQuantitativeComplete = { onToggleQuantitativeComplete(item) },
                            onIncrement = { onIncrement(item) },
                            onDecrement = { onDecrement(item) },
                            onEdit = { onEditHabit(item.habit) },
                            onArchive = { onArchiveHabit(item.habit) },
                            onDeleteRequest = { onRequestDeleteHabit(item.habit) },
                        )
                    }
                }

                if (otherDayItems.isNotEmpty()) {
                    item(key = "other_days_header", contentType = "collapsible_header") {
                        CollapsibleSectionHeader(
                            title = stringResource(StringsR.string.habits_section_other_days),
                            count = otherDayItems.size,
                            expanded = showOtherDays,
                            onToggle = { showOtherDays = !showOtherDays },
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    if (showOtherDays) {
                        items(
                            items = otherDayItems,
                            key = { "other_${it.habit.id}" },
                            contentType = { "habit_checkin_card" },
                        ) { item ->
                            HabitCheckInCard(
                                item = item,
                                selectedEpochDay = state.overview.selectedEpochDay,
                                isDark = isDark,
                                onOpenDetail = { onOpenHabitDetail(item.habit.id) },
                                onCompletionHaptic = onCompletionHaptic,
                                onToggleBinary = { onToggleBinary(item) },
                                onToggleQuantitativeComplete = { onToggleQuantitativeComplete(item) },
                                onIncrement = { onIncrement(item) },
                                onDecrement = { onDecrement(item) },
                                onEdit = { onEditHabit(item.habit) },
                                onArchive = { onArchiveHabit(item.habit) },
                                onDeleteRequest = { onRequestDeleteHabit(item.habit) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CollapsibleSectionHeader(
    title: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(StringsR.string.habits_section_other_days_count, title, count),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = stringResource(
                if (expanded) StringsR.string.habits_cd_collapse_section else StringsR.string.habits_cd_expand_section,
                title,
            ),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
