package com.chjulian.journal.feature.progress.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.domain.model.ProgressPeriod
import com.chjulian.journal.feature.progress.ProgressUiState
import com.chjulian.journal.feature.progress.ProgressViewModel
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    onDaySelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onCreateEntry: () -> Unit = {},
    viewModel: ProgressViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(StringsR.string.progress_title),
                        style = LocalJournalFonts.current.topBarBrand,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
    ) { innerPadding ->
        val listState = rememberLazyListState()
        val topBlurZone = innerPadding.calculateTopPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            ProgressContent(
                state = state,
                listState = listState,
                contentPadding = innerPadding,
                onSelectPeriod = viewModel::selectPeriod,
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onDaySelected = onDaySelected,
                onCreateEntry = onCreateEntry,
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
}

@Composable
private fun ProgressContent(
    state: ProgressUiState,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onSelectPeriod: (ProgressPeriod) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDaySelected: (Long) -> Unit,
    onCreateEntry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val resolvedPadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
        top = contentPadding.calculateTopPadding() + 8.dp,
        end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
        bottom = contentPadding.calculateBottomPadding() + 96.dp,
    )

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(contentPadding),
        contentPadding = resolvedPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when {
            state.isLoading -> {
                item(key = "loading_state", contentType = "loading_state") {
                    ExpressiveLoadingState(
                        message = stringResource(StringsR.string.progress_loading),
                        contained = true,
                        modifier = Modifier.padding(top = 64.dp),
                    )
                }
            }

            state.snapshot.totalEntries == 0 -> {
                item(key = "empty_state", contentType = "empty_state") {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.Insights,
                        title = stringResource(StringsR.string.progress_empty_title),
                        body = stringResource(StringsR.string.progress_empty_body),
                        actionLabel = stringResource(StringsR.string.progress_empty_action),
                        onAction = onCreateEntry,
                        modifier = Modifier.padding(top = 40.dp),
                    )
                }
            }

            else -> {
                item(key = "period_selector", contentType = "period_selector") {
                    PeriodSelectorRow(
                        selectedPeriod = state.period,
                        onSelectPeriod = onSelectPeriod,
                    )
                }
                item(key = "streak_hero_card", contentType = "streak_hero_card") {
                    StreakHeroCard(snapshot = state.snapshot)
                }
                item(key = "emotional_calendar_card", contentType = "emotional_calendar_card") {
                    EmotionalCalendarCard(
                        displayedMonth = state.displayedMonth,
                        calendarDays = state.snapshot.calendarDays,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onDaySelected = onDaySelected,
                    )
                }
                item(key = "mood_trend_chart_card", contentType = "mood_trend_chart_card") {
                    MoodTrendChartCard(
                        moodTrend = state.snapshot.moodTrend,
                        moodDistribution = state.snapshot.moodDistribution,
                        averageMoodLevel = state.snapshot.averageMoodLevel,
                    )
                }
                if (state.habitMoodCorrelations.isNotEmpty()) {
                    item(
                        key = "habit_mood_correlations_card",
                        contentType = "habit_mood_correlations_card",
                    ) {
                        HabitMoodCorrelationsCard(
                            correlations = state.habitMoodCorrelations,
                        )
                    }
                }
                item(key = "frequent_topics_card", contentType = "frequent_topics_card") {
                    FrequentTopicsCard(
                        topics = state.snapshot.frequentTopics,
                        correlations = state.snapshot.tagMoodCorrelations,
                        averageSteps = state.snapshot.averageSteps,
                        averageSleepMinutes = state.snapshot.averageSleepMinutes,
                        averageActiveMinutes = state.snapshot.averageActiveMinutes,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PeriodSelectorRow(
    selectedPeriod: ProgressPeriod,
    onSelectPeriod: (ProgressPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val periods = remember { ProgressPeriod.entries }
    val colors = ToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        periods.forEachIndexed { index, period ->
            val shapes = when {
                periods.size == 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.MinHeight)
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == periods.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = selectedPeriod == period,
                onCheckedChange = { checked -> if (checked) onSelectPeriod(period) },
                shapes = shapes,
                colors = colors,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(period.labelRes()),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun ProgressPeriod.labelRes(): Int = when (this) {
    ProgressPeriod.WEEK -> StringsR.string.progress_period_week
    ProgressPeriod.MONTH -> StringsR.string.progress_period_month
    ProgressPeriod.YEAR -> StringsR.string.progress_period_year
}
