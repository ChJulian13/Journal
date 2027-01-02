package com.chjulian.journal.feature.habits.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chjulian.journal.designsystem.component.ExpressiveEmptyState
import com.chjulian.journal.designsystem.component.SegmentedListDefaults
import com.chjulian.journal.designsystem.component.SegmentedListRow
import com.chjulian.journal.designsystem.component.segmentedListItems
import com.chjulian.journal.designsystem.component.toMaterialShape
import com.chjulian.journal.designsystem.theme.buildSeededColorScheme
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.resources.R as StringsR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ArchivedHabitsSheet(
    archivedHabits: List<Habit>,
    isDark: Boolean,
    onRestore: (Habit) -> Unit,
    onRequestDelete: (Habit) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(StringsR.string.habits_archived_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(StringsR.string.habits_archived_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (archivedHabits.isEmpty()) {
                ExpressiveEmptyState(
                    icon = Icons.Rounded.Archive,
                    title = stringResource(StringsR.string.habits_archived_empty_title),
                    body = stringResource(StringsR.string.habits_archived_empty_body),
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.ItemSpacing),
                ) {
                    segmentedListItems(
                        items = archivedHabits,
                        key = { _, habit -> habit.id },
                    ) { index, count, habit ->
                        ArchivedHabitRow(
                            index = index,
                            count = count,
                            habit = habit,
                            isDark = isDark,
                            onRestore = { onRestore(habit) },
                            onRequestDelete = { onRequestDelete(habit) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivedHabitRow(
    index: Int,
    count: Int,
    habit: Habit,
    isDark: Boolean,
    onRestore: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val seededScheme = remember(habit.colorSeedArgb, isDark) {
        buildSeededColorScheme(seedColor = Color(habit.colorSeedArgb), darkTheme = isDark)
    }
    val shape = habit.shapeToken.toExpressiveShapeToken().toMaterialShape()
    val resources = LocalContext.current.resources
    val locale = rememberActiveLocale()
    val subtitle = remember(habit.scheduledDays, habit.type, habit.targetCount, habit.unit, locale, resources) {
        val daysText = formatScheduledDaysSummary(resources, habit.scheduledDays, locale)
        if (habit.type == HabitType.QUANTITATIVE) {
            val unitSuffix = if (habit.unit.isNotBlank()) " ${habit.unit}" else ""
            resources.getString(
                StringsR.string.habits_archived_goal_summary,
                daysText,
                habit.targetCount,
                unitSuffix,
            )
        } else {
            daysText
        }
    }

    SegmentedListRow(
        index = index,
        count = count,
        title = habit.name,
        subtitle = subtitle,
        onClick = onRestore,
        leadingContent = {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = shape,
                color = seededScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = habit.iconKey.toImageVector(),
                        contentDescription = null,
                        tint = seededScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(onClick = onRestore) {
                    Icon(
                        imageVector = Icons.Rounded.Unarchive,
                        contentDescription = stringResource(StringsR.string.habits_cd_restore),
                    )
                }
                IconButton(onClick = onRequestDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(StringsR.string.habits_cd_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
    )
}
