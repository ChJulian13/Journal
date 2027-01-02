package com.chjulian.journal.feature.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.ExpressiveLoadingState
import com.chjulian.journal.designsystem.component.ExpressiveTopBarBackButton
import com.chjulian.journal.designsystem.component.ProgressiveTopBarScrim
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListSectionHeader
import com.chjulian.journal.designsystem.component.progressiveTopBlur
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.designsystem.component.topScrollProgress
import com.chjulian.journal.designsystem.theme.LocalJournalFonts
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitDayStatus
import com.chjulian.journal.domain.model.HabitDetailData
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.usecase.HabitReflectionCopy
import com.chjulian.journal.domain.usecase.SaveHabitActionPlanUseCase
import com.chjulian.journal.feature.habits.HabitDetailViewModel
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HabitDetailScreen(
    habitId: String,
    onBack: () -> Unit,
    onEditHabit: (habitId: String) -> Unit,
    onReflectInJournal: (title: String, bodyMarkdown: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HabitDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(habitId) {
        viewModel.bindHabit(habitId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val resolvedStatusMessage = state.statusMessageRes?.let { stringResource(it) } ?: state.statusMessage
    LaunchedEffect(resolvedStatusMessage) {
        val message = resolvedStatusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    val detail = state.detail

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = detail?.habit?.name ?: stringResource(StringsR.string.habits_detail_title_fallback),
                        style = LocalJournalFonts.current.topBarBrand,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    ExpressiveTopBarBackButton(onClick = onBack)
                },
                actions = {
                    if (detail != null) {
                        FilledTonalIconButton(
                            onClick = { onEditHabit(habitId) },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(StringsR.string.habits_detail_cd_edit),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        val topBlurZone = innerPadding.calculateTopPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> {
                    ExpressiveLoadingState(
                        message = stringResource(StringsR.string.habits_detail_loading),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }

                detail == null -> {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.SelfImprovement,
                        title = stringResource(StringsR.string.habits_detail_not_found_title),
                        body = stringResource(StringsR.string.habits_detail_not_found_body),
                        actionLabel = stringResource(StringsR.string.habits_detail_not_found_action),
                        onAction = onBack,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }

                else -> {
                    val seededScheme = remember(detail.habit.colorSeedArgb, isDark) {
                        buildSeededColorScheme(
                            seedColor = Color(detail.habit.colorSeedArgb),
                            darkTheme = isDark,
                        )
                    }
                    val templates = remember(detail.habit.direction) {
                        actionPlanTemplatesFor(detail.habit.direction)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .consumeWindowInsets(innerPadding)
                            .imePadding()
                            .progressiveTopBlur(
                                blurZoneHeight = topBlurZone,
                                scrollProgress = { scrollState.topScrollProgress() },
                            )
                            .verticalScroll(scrollState)
                            .padding(innerPadding)
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        HabitHeroCard(
                            detail = detail,
                            seededScheme = seededScheme,
                            isDark = isDark,
                        )

                        HabitConsistencyCard(
                            detail = detail,
                            seededScheme = seededScheme,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing)) {
                            SegmentedListSectionHeader(
                                title = stringResource(StringsR.string.habits_detail_plan_section_title),
                            )
                            Text(
                                text = stringResource(
                                    if (detail.habit.direction == HabitDirection.QUIT) {
                                        StringsR.string.habits_detail_plan_subtitle_quit
                                    } else {
                                        StringsR.string.habits_detail_plan_subtitle_build
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp, end = 8.dp, bottom = 8.dp),
                            )

                            templates.forEachIndexed { index, template ->
                                val value = state.draftPlan.valueFor(template.field)
                                val maxLength = if (template.field == ActionPlanField.IDENTITY) {
                                    SaveHabitActionPlanUseCase.MAX_IDENTITY_LENGTH
                                } else {
                                    SaveHabitActionPlanUseCase.MAX_FIELD_LENGTH
                                }
                                ActionPlanBlockCard(
                                    index = index,
                                    count = templates.size,
                                    template = template,
                                    value = value,
                                    maxLength = maxLength,
                                    seededScheme = seededScheme,
                                    onValueChange = { next ->
                                        when (template.field) {
                                            ActionPlanField.IDENTITY -> viewModel.updateIdentity(next)
                                            ActionPlanField.CUE -> viewModel.updateCuePlan(next)
                                            ActionPlanField.MOTIVATION -> viewModel.updateMotivationPlan(next)
                                            ActionPlanField.FRICTION -> viewModel.updateFrictionPlan(next)
                                            ActionPlanField.REWARD -> viewModel.updateRewardPlan(next)
                                        }
                                    },
                                    onSuggestionClick = { chip ->
                                        viewModel.applySuggestionChip(template.field, chip)
                                    },
                                )
                            }
                        }

                        Button(
                            onClick = viewModel::saveActionPlan,
                            enabled = state.hasUnsavedChanges && !state.isSaving,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                        ) {
                            if (state.isSaving) {
                                LoadingIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (state.hasUnsavedChanges) {
                                        StringsR.string.habits_detail_plan_save
                                    } else {
                                        StringsR.string.habits_detail_plan_saved
                                    },
                                ),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }

                        val reflectionCopy = rememberHabitReflectionCopy()
                        FilledTonalButton(
                            onClick = {
                                val summary = viewModel.buildReflectionForJournal(reflectionCopy) ?: return@FilledTonalButton
                                onReflectInJournal(summary.title, summary.bodyMarkdown)
                            },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(start = 20.dp, top = 14.dp, end = 20.dp, bottom = 14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(StringsR.string.habits_detail_reflect_action),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
            }

            ProgressiveTopBarScrim(
                scrimHeight = topBlurZone,
                scrollProgress = { scrollState.topScrollProgress() },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun HabitHeroCard(
    detail: HabitDetailData,
    seededScheme: ColorScheme,
    isDark: Boolean,
) {
    val habit = detail.habit
    val context = LocalContext.current
    val resources = context.resources
    val locale = rememberActiveLocale()
    val reminderSummary = remember(habit.reminderSchedule, habit.scheduledDays, context) {
        formatHabitReminderSummary(context, habit)
    }
    val targetLabel = when {
        habit.type == HabitType.BINARY && habit.direction == HabitDirection.QUIT -> {
            stringResource(StringsR.string.habits_detail_hero_goal_quit_binary)
        }
        habit.type == HabitType.BINARY -> {
            stringResource(StringsR.string.habits_detail_hero_goal_binary)
        }
        habit.direction == HabitDirection.QUIT -> {
            val unitSuffix = if (habit.unit.isNotBlank()) " ${habit.unit}" else ""
            stringResource(StringsR.string.habits_editor_goal_max_limit, habit.targetCount, unitSuffix)
        }
        else -> {
            val unitSuffix = if (habit.unit.isNotBlank()) " ${habit.unit}" else ""
            stringResource(StringsR.string.habits_editor_goal_daily, habit.targetCount, unitSuffix)
        }
    }
    val scheduleSummary = remember(habit.scheduledDays, locale, resources) {
        formatScheduledDaysSummary(resources, habit.scheduledDays, locale)
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = seededScheme.primaryContainer.copy(alpha = if (isDark) 0.52f else 0.72f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = habit.shapeToken.toExpressiveShapeToken().toMaterialShape(),
                color = seededScheme.primary,
                contentColor = seededScheme.onPrimary,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = habit.iconKey.toImageVector(),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (habit.direction == HabitDirection.QUIT) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            seededScheme.surface.copy(alpha = 0.72f)
                        },
                        contentColor = if (habit.direction == HabitDirection.QUIT) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            seededScheme.primary
                        },
                    ) {
                        Text(
                            text = stringResource(habit.direction.labelRes()),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = scheduleSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = seededScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = seededScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = targetLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = seededScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
                if (reminderSummary != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = seededScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = reminderSummary,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = seededScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitConsistencyCard(
    detail: HabitDetailData,
    seededScheme: ColorScheme,
) {
    val resources = LocalContext.current.resources
    val locale = rememberActiveLocale()
    val ratePercent = (detail.completionRateLast28Days * 100f).toInt()
    val rows = remember(detail.recentDays) { detail.recentDays.chunked(7) }
    val currentStreakLabel = remember(detail.currentStreakDays, locale, resources) {
        formatStreakLabel(resources, detail.currentStreakDays)
    }
    val bestStreakLabel = remember(detail.bestStreakDays, locale, resources) {
        formatStreakLabel(resources, detail.bestStreakDays)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(StringsR.string.habits_detail_consistency_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricTile(
                    label = stringResource(StringsR.string.habits_detail_metric_current_streak),
                    value = currentStreakLabel,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = stringResource(StringsR.string.habits_detail_metric_best_streak),
                    value = bestStreakLabel,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = stringResource(StringsR.string.habits_detail_metric_rate),
                    value = stringResource(StringsR.string.habits_percent_value, ratePercent),
                    modifier = Modifier.weight(1f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        week.forEach { day ->
                            DayStatusCell(
                                status = day,
                                seededScheme = seededScheme,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(7 - week.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(
                    color = seededScheme.primary,
                    label = stringResource(StringsR.string.habits_detail_legend_completed),
                )
                if (detail.habit.direction == HabitDirection.QUIT &&
                    detail.habit.type == HabitType.QUANTITATIVE
                ) {
                    LegendDot(
                        color = MaterialTheme.colorScheme.error,
                        label = stringResource(StringsR.string.habits_detail_legend_exceeded),
                    )
                }
                LegendDot(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    label = stringResource(StringsR.string.habits_detail_legend_pending),
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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
}

@Composable
private fun DayStatusCell(
    status: HabitDayStatus,
    seededScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    val color = when {
        status.isLimitExceeded -> MaterialTheme.colorScheme.error
        status.isCompleted -> seededScheme.primary
        status.isScheduled -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(color),
    )
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActionPlanBlockCard(
    index: Int,
    count: Int,
    template: ActionPlanFieldTemplate,
    value: String,
    maxLength: Int,
    seededScheme: ColorScheme,
    onValueChange: (String) -> Unit,
    onSuggestionClick: (String) -> Unit,
) {
    val shape = SegmentedListDefaults.itemShapes(index = index, count = count).shape

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = seededScheme.primaryContainer,
                    contentColor = seededScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = template.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(template.titleRes),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(template.subtitleRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(text = stringResource(template.placeholderRes)) },
                minLines = 1,
                maxLines = 3,
                supportingText = {
                    Text(text = "${value.length} / $maxLength")
                },
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                template.suggestionResIds.forEach { chipRes ->
                    val chipText = stringResource(chipRes)
                    SuggestionChip(
                        onClick = { onSuggestionClick(chipText) },
                        label = {
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shape = CircleShape,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberHabitReflectionCopy(): HabitReflectionCopy {
    val resources = LocalContext.current.resources
    val configuration = LocalConfiguration.current
    return remember(resources, configuration) {
        HabitReflectionCopy(
            questionsHeading = resources.getString(StringsR.string.habits_reflection_questions_heading),
            quitCueTemplate = resources.getString(StringsR.string.habits_reflection_quit_cue),
            quitCueEmpty = resources.getString(StringsR.string.habits_reflection_quit_cue_empty),
            quitFrictionTemplate = resources.getString(StringsR.string.habits_reflection_quit_friction),
            quitFrictionEmpty = resources.getString(StringsR.string.habits_reflection_quit_friction_empty),
            quitMotivationTemplate = resources.getString(StringsR.string.habits_reflection_quit_motivation),
            quitRewardTemplate = resources.getString(StringsR.string.habits_reflection_quit_reward),
            buildCueTemplate = resources.getString(StringsR.string.habits_reflection_build_cue),
            buildCueEmpty = resources.getString(StringsR.string.habits_reflection_build_cue_empty),
            buildFrictionTemplate = resources.getString(StringsR.string.habits_reflection_build_friction),
            buildFrictionEmpty = resources.getString(StringsR.string.habits_reflection_build_friction_empty),
            buildMotivationTemplate = resources.getString(StringsR.string.habits_reflection_build_motivation),
            buildRewardTemplate = resources.getString(StringsR.string.habits_reflection_build_reward),
            notesHeading = resources.getString(StringsR.string.habits_reflection_notes_heading),
        )
    }
}

private fun HabitActionPlan.valueFor(field: ActionPlanField): String = when (field) {
    ActionPlanField.IDENTITY -> identityStatement
    ActionPlanField.CUE -> cuePlan
    ActionPlanField.MOTIVATION -> motivationPlan
    ActionPlanField.FRICTION -> frictionPlan
    ActionPlanField.REWARD -> rewardPlan
}
