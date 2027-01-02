package com.chjulian.journal.feature.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.HabitsOverview
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class HabitsWidgetItem(
    val id: String,
    val name: String,
    val isQuantitative: Boolean = false,
    val isQuit: Boolean = false,
    val completedValue: Int = 0,
    val targetCount: Int = 1,
    val unit: String = "",
    val isCompleted: Boolean = false,
    val isLimitExceeded: Boolean = false,
    val currentStreakDays: Int = 0,
    val reminderMinutesOfDay: Int? = null,
)

@Serializable
data class HabitsWidgetSnapshot(
    val epochDay: Long = 0L,
    val completedCount: Int = 0,
    val scheduledCount: Int = 0,
    val topStreakDays: Int = 0,
    val items: List<HabitsWidgetItem> = emptyList(),
)

enum class HabitsWidgetLayoutMode {
    COMPACT_COOKIE,
    WIDE_SPLIT,
    EXPANDED_CHECKLIST;

    companion object {
        fun resolve(width: Dp, height: Dp): HabitsWidgetLayoutMode = when {
            width < 220.dp && height < 160.dp -> COMPACT_COOKIE
            width >= 220.dp && height < 160.dp -> WIDE_SPLIT
            else -> EXPANDED_CHECKLIST
        }
    }
}

object HabitsWidgetJson {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(snapshot: HabitsWidgetSnapshot): String = json.encodeToString(snapshot)

    fun decodeOrNull(raw: String?): HabitsWidgetSnapshot? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<HabitsWidgetSnapshot>(raw) }.getOrNull()
    }
}

fun HabitsOverview.toWidgetSnapshot(): HabitsWidgetSnapshot {
    val isoDay = LocalDate.ofEpochDay(selectedEpochDay).dayOfWeek.value
    val scheduledItems = items.filter { it.isScheduledForDate }
    val ordered = scheduledItems.sortedWith(
        compareBy<com.chjulian.journal.domain.model.HabitDailyItem> { it.isCompleted }
            .thenBy { it.habit.sortOrder }
            .thenBy { it.habit.createdAtEpochMs },
    )
    val widgetItems = ordered.map { daily ->
        val habit = daily.habit
        HabitsWidgetItem(
            id = habit.id,
            name = habit.name,
            isQuantitative = habit.type == HabitType.QUANTITATIVE,
            isQuit = habit.direction == HabitDirection.QUIT,
            completedValue = daily.completedValue,
            targetCount = habit.targetCount.coerceAtLeast(1),
            unit = habit.unit,
            isCompleted = daily.isCompleted,
            isLimitExceeded = daily.isLimitExceeded,
            currentStreakDays = daily.currentStreakDays,
            reminderMinutesOfDay = habit.reminderSchedule
                .timeForDay(isoDay, habit.scheduledDays)
                ?.toMinutesOfDay(),
        )
    }
    return HabitsWidgetSnapshot(
        epochDay = selectedEpochDay,
        completedCount = completedTodayCount,
        scheduledCount = scheduledTodayCount,
        topStreakDays = widgetItems.maxOfOrNull { it.currentStreakDays } ?: 0,
        items = widgetItems,
    )
}
