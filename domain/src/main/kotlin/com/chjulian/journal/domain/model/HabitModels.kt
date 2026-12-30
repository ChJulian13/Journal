package com.chjulian.journal.domain.model

enum class HabitType(val label: String) {
    BINARY("Sí / No"),
    QUANTITATIVE("Cantidad"),
}

enum class HabitDirection(val label: String) {
    BUILD("Construir"),
    QUIT("Dejar / Reducir"),
}

data class HabitActionPlan(
    val identityStatement: String = "",
    val cuePlan: String = "",
    val motivationPlan: String = "",
    val frictionPlan: String = "",
    val rewardPlan: String = "",
) {
    val hasAnyContent: Boolean
        get() = identityStatement.isNotBlank() ||
            cuePlan.isNotBlank() ||
            motivationPlan.isNotBlank() ||
            frictionPlan.isNotBlank() ||
            rewardPlan.isNotBlank()

    fun cardReminderHint(direction: HabitDirection): String? {
        val candidate = when (direction) {
            HabitDirection.BUILD -> cuePlan.ifBlank { frictionPlan }
            HabitDirection.QUIT -> frictionPlan.ifBlank { cuePlan }
        }
        return candidate.trim().takeIf { it.isNotEmpty() }
    }
}

enum class HabitIconKey(val label: String) {
    SELF_IMPROVEMENT("Meditar"),
    MENU_BOOK("Leer"),
    FITNESS_CENTER("Ejercicio"),
    WATER_DROP("Agua"),
    BEDTIME("Dormir"),
    EDIT_NOTE("Escribir"),
    DIRECTIONS_RUN("Correr"),
    MUSIC_NOTE("Música"),
    PALETTE("Arte"),
    CHECK_CIRCLE("Hábito"),
}

// Not annotated @Immutable / @Stable because scheduledDays is a Set.
data class HabitSchedulePeriod(
    val effectiveFromEpochDay: Long,
    val scheduledDays: Set<Int>,
)

// Not annotated @Immutable / @Stable because scheduledDays is a Set and scheduleHistory is a List.
data class Habit(
    val id: String,
    val name: String,
    val description: String = "",
    val direction: HabitDirection = HabitDirection.BUILD,
    val type: HabitType = HabitType.BINARY,
    val targetCount: Int = 1,
    val unit: String = "",
    val scheduledDays: Set<Int> = ALL_WEEK_DAYS,
    val scheduleHistory: List<HabitSchedulePeriod> = emptyList(),
    val shapeToken: ProfileAvatarShape = ProfileAvatarShape.CLOVER_4,
    val colorSeedArgb: Long = 0xFF82D5C7L,
    val iconKey: HabitIconKey = HabitIconKey.CHECK_CIRCLE,
    val actionPlan: HabitActionPlan = HabitActionPlan(),
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
) {
    fun scheduledDaysForEpochDay(epochDay: Long): Set<Int> {
        if (scheduleHistory.isEmpty()) return scheduledDays
        val sorted = scheduleHistory.sortedBy { it.effectiveFromEpochDay }
        val active = sorted.lastOrNull { it.effectiveFromEpochDay <= epochDay }
        return active?.scheduledDays ?: sorted.first().scheduledDays
    }

    companion object {
        val ALL_WEEK_DAYS: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)
    }
}

data class HabitLog(
    val habitId: String,
    val epochDay: Long,
    val completedValue: Int,
    val isCompleted: Boolean,
    val updatedAtEpochMs: Long,
)

data class HabitDailyItem(
    val habit: Habit,
    val completedValue: Int,
    val isCompleted: Boolean,
    val isScheduledForDate: Boolean,
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val hasLoggedForDate: Boolean = false,
    val isLimitExceeded: Boolean = false,
)

data class HabitDayStatus(
    val epochDay: Long,
    val isScheduled: Boolean,
    val isLogged: Boolean,
    val isCompleted: Boolean,
    val isLimitExceeded: Boolean,
    val completedValue: Int,
)

// Not annotated @Immutable / @Stable because recentDays is a List.
data class HabitDetailData(
    val habit: Habit,
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val totalCompletedDays: Int,
    val completionRateLast28Days: Float,
    val recentDays: List<HabitDayStatus>,
)

data class HabitMoodCorrelation(
    val habitId: String,
    val habitName: String,
    val iconKey: HabitIconKey,
    val shapeToken: ProfileAvatarShape,
    val colorSeedArgb: Long,
    val avgMoodWhenDone: Float,
    val avgMoodWhenMissed: Float?,
    val completedDaysCount: Int,
)

// Not annotated @Immutable / @Stable because it holds collections.
data class HabitsOverview(
    val selectedEpochDay: Long,
    val items: List<HabitDailyItem> = emptyList(),
    val completedTodayCount: Int = 0,
    val scheduledTodayCount: Int = 0,
    val weeklyCompletionByDay: Map<Long, Float> = emptyMap(),
)

data class HabitJournalSummary(
    val title: String,
    val bodyMarkdown: String,
)
