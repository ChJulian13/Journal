package com.chjulian.journal.feature.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId

/**
 * Public zero-argument ActionCallback required by Glance RunCallbackAction and R8.
 */
class ToggleHabitWidgetAction : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val habitId = parameters[KEY_HABIT_ID].orEmpty()
        if (habitId.isBlank()) return

        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            HabitsWidgetEntryPoint::class.java,
        )
        val epochDay = parameters[KEY_EPOCH_DAY] ?: Instant
            .ofEpochMilli(entryPoint.clock().nowEpochMillis())
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toEpochDay()
        val actionType = parameters[KEY_ACTION_TYPE] ?: ACTION_TOGGLE_BINARY

        val overview = entryPoint.observeHabitsOverviewUseCase()(epochDay).first()
        val item = overview.items.firstOrNull { it.habit.id == habitId } ?: return
        val toggleUseCase = entryPoint.toggleOrIncrementHabitUseCase()

        when (actionType) {
            ACTION_INCREMENT_QUANT -> {
                toggleUseCase.setValue(
                    habit = item.habit,
                    epochDay = epochDay,
                    newValue = item.completedValue + 1,
                )
            }
            else -> {
                toggleUseCase.toggleBinary(
                    habit = item.habit,
                    epochDay = epochDay,
                    currentlyCompleted = item.isCompleted,
                )
            }
        }

        runCatching { entryPoint.widgetSyncNotifier().notifyHabitsChanged() }
    }

    companion object {
        val KEY_HABIT_ID = ActionParameters.Key<String>("habit_id")
        val KEY_EPOCH_DAY = ActionParameters.Key<Long>("epoch_day")
        val KEY_ACTION_TYPE = ActionParameters.Key<String>("action_type")

        const val ACTION_TOGGLE_BINARY = "toggle_binary"
        const val ACTION_INCREMENT_QUANT = "increment_quant"
    }
}
