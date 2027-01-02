package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.i18n.JournalTextProvider
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitDailyItem
import com.chjulian.journal.domain.model.HabitDayStatus
import com.chjulian.journal.domain.model.HabitDetailData
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitJournalSummary
import com.chjulian.journal.domain.model.HabitLog
import com.chjulian.journal.domain.model.HabitMoodCorrelation
import com.chjulian.journal.domain.model.HabitReminderSchedule
import com.chjulian.journal.domain.model.HabitReminderTime
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.HabitsOverview
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.repository.HabitRepository
import com.chjulian.journal.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject

class ObserveHabitsOverviewUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    operator fun invoke(selectedEpochDay: Long): Flow<HabitsOverview> = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeAllLogs(),
    ) { habits, logs ->
        HabitStreakCalculator.buildOverview(
            habits = habits,
            logs = logs,
            selectedEpochDay = selectedEpochDay,
        )
    }
}

class ObserveArchivedHabitsUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    operator fun invoke(): Flow<List<Habit>> = habitRepository.observeArchivedHabits()
}

class ObserveHabitDetailUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    operator fun invoke(
        habitId: String,
        todayEpochDay: Long,
    ): Flow<HabitDetailData?> = combine(
        habitRepository.observeHabitById(habitId),
        habitRepository.observeLogsForHabit(habitId),
    ) { habit, logs ->
        habit?.let {
            HabitStreakCalculator.buildHabitDetail(
                habit = it,
                logs = logs,
                todayEpochDay = todayEpochDay,
            )
        }
    }
}

class SaveHabitActionPlanUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    suspend operator fun invoke(
        habitId: String,
        actionPlan: HabitActionPlan,
    ): Try<Unit> {
        if (habitId.isBlank()) {
            return Try.Failure(AppError.Validation("Hábito no válido."))
        }
        val normalized = HabitActionPlan(
            identityStatement = actionPlan.identityStatement.trim().take(MAX_IDENTITY_LENGTH),
            cuePlan = actionPlan.cuePlan.trim().take(MAX_FIELD_LENGTH),
            motivationPlan = actionPlan.motivationPlan.trim().take(MAX_FIELD_LENGTH),
            frictionPlan = actionPlan.frictionPlan.trim().take(MAX_FIELD_LENGTH),
            rewardPlan = actionPlan.rewardPlan.trim().take(MAX_FIELD_LENGTH),
        )
        return habitRepository.saveHabitActionPlan(habitId, normalized)
    }

    companion object {
        const val MAX_IDENTITY_LENGTH = 100
        const val MAX_FIELD_LENGTH = 220
    }
}

class SaveHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(habit: Habit): Try<Unit> {
        val cleanName = habit.name.trim().take(MAX_NAME_LENGTH)
        if (cleanName.isBlank()) {
            return Try.Failure(AppError.Validation("El nombre del hábito es obligatorio."))
        }
        val safeDays = habit.scheduledDays.filter { it in 1..7 }.toSet()
        if (safeDays.isEmpty()) {
            return Try.Failure(AppError.Validation("Selecciona al menos un día a la semana."))
        }
        val safeTarget = if (habit.type == HabitType.BINARY) 1 else habit.targetCount.coerceAtLeast(1)
        val cleanUnit = if (habit.type == HabitType.BINARY) "" else habit.unit.trim().take(MAX_UNIT_LENGTH)
        val normalizedDefaultTime = HabitReminderTime(
            hour = habit.reminderSchedule.defaultTime.normalizedHour,
            minute = habit.reminderSchedule.defaultTime.normalizedMinute,
        )
        val normalizedCustomTimes = if (habit.reminderSchedule.perDayCustomized) {
            habit.reminderSchedule.customTimesByDay
                .filterKeys { it in 1..7 && it in safeDays }
                .mapValues { (_, time) ->
                    time?.let { HabitReminderTime(it.normalizedHour, it.normalizedMinute) }
                }
        } else {
            emptyMap()
        }
        val normalizedReminder = HabitReminderSchedule(
            enabled = habit.reminderSchedule.enabled,
            defaultTime = normalizedDefaultTime,
            perDayCustomized = habit.reminderSchedule.perDayCustomized,
            customTimesByDay = normalizedCustomTimes,
        )
        val now = clock.nowEpochMillis()
        val normalized = habit.copy(
            name = cleanName,
            description = habit.description.trim().take(MAX_DESCRIPTION_LENGTH),
            targetCount = safeTarget,
            unit = cleanUnit,
            scheduledDays = safeDays,
            reminderSchedule = normalizedReminder,
            createdAtEpochMs = if (habit.createdAtEpochMs <= 0L) now else habit.createdAtEpochMs,
            updatedAtEpochMs = now,
        )
        return habitRepository.saveHabit(normalized)
    }

    companion object {
        const val MAX_NAME_LENGTH = 40
        const val MAX_DESCRIPTION_LENGTH = 120
        const val MAX_UNIT_LENGTH = 16
    }
}

class ToggleOrIncrementHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val clock: Clock,
) {
    suspend fun setValue(
        habit: Habit,
        epochDay: Long,
        newValue: Int,
    ): Try<Unit> {
        val safeValue = newValue.coerceAtLeast(0)
        val target = habit.targetCount.coerceAtLeast(1)
        val completed = when {
            habit.type == HabitType.BINARY -> safeValue >= 1
            habit.direction == HabitDirection.QUIT -> safeValue <= target
            else -> safeValue >= target
        }
        val log = HabitLog(
            habitId = habit.id,
            epochDay = epochDay,
            completedValue = if (habit.type == HabitType.BINARY) {
                if (completed) 1 else 0
            } else {
                safeValue
            },
            isCompleted = completed,
            updatedAtEpochMs = clock.nowEpochMillis(),
        )
        return habitRepository.upsertHabitLog(log)
    }

    suspend fun toggleBinary(
        habit: Habit,
        epochDay: Long,
        currentlyCompleted: Boolean,
    ): Try<Unit> = if (currentlyCompleted) {
        habitRepository.deleteHabitLog(habit.id, epochDay)
    } else {
        setValue(habit = habit, epochDay = epochDay, newValue = 1)
    }

    suspend fun toggleQuantitativeComplete(
        habit: Habit,
        epochDay: Long,
        currentlyCompleted: Boolean,
        currentValue: Int,
    ): Try<Unit> {
        val target = habit.targetCount.coerceAtLeast(1)
        return if (habit.direction == HabitDirection.QUIT) {
            if (currentlyCompleted) {
                habitRepository.deleteHabitLog(habit.id, epochDay)
            } else {
                val safeCurrent = currentValue.coerceAtLeast(0)
                setValue(
                    habit = habit,
                    epochDay = epochDay,
                    newValue = if (safeCurrent <= target) safeCurrent else 0,
                )
            }
        } else {
            val nextValue = if (currentlyCompleted) 0 else target
            setValue(habit = habit, epochDay = epochDay, newValue = nextValue)
        }
    }
}

class DeleteOrArchiveHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
) {
    suspend fun archive(habitId: String): Try<Unit> = habitRepository.archiveHabit(habitId)
    suspend fun unarchive(habitId: String): Try<Unit> = habitRepository.unarchiveHabit(habitId)
    suspend fun delete(habitId: String): Try<Unit> = habitRepository.deleteHabit(habitId)
}

/**
 * Localized copy for journal reflection prompts generated inside [BuildHabitReflectionForJournalUseCase].
 */
data class HabitReflectionCopy(
    val questionsHeading: String,
    val quitCueTemplate: String,
    val quitCueEmpty: String,
    val quitFrictionTemplate: String,
    val quitFrictionEmpty: String,
    val quitMotivationTemplate: String,
    val quitRewardTemplate: String,
    val buildCueTemplate: String,
    val buildCueEmpty: String,
    val buildFrictionTemplate: String,
    val buildFrictionEmpty: String,
    val buildMotivationTemplate: String,
    val buildRewardTemplate: String,
    val notesHeading: String,
) {
    companion object {
        // Pure JVM fallback used only when callers omit localized Android resource copy.
        val Default = HabitReflectionCopy(
            questionsHeading = "Preguntas para reflexionar",
            quitCueTemplate = "¿Qué detonó el impulso hoy respecto a «%1\$s»?",
            quitCueEmpty = "¿Qué situaciones o momentos dispararon hoy el impulso?",
            quitFrictionTemplate = "¿Qué tan útil fue tu barrera («%1\$s»)?",
            quitFrictionEmpty = "¿Qué pequeño obstáculo puedes añadir mañana para facilitarte el cambio?",
            quitMotivationTemplate = "¿Qué ganaste hoy al recordar por qué quieres soltarlo («%1\$s»)?",
            quitRewardTemplate = "¿Cómo vas a honrar tu compromiso («%1\$s»)?",
            buildCueTemplate = "¿Funcionó tu señal diaria («%1\$s»)?",
            buildCueEmpty = "¿Qué momento del día hizo más fácil cumplir con este hábito?",
            buildFrictionTemplate = "¿Necesitaste usar tu versión mínima («%1\$s»)?",
            buildFrictionEmpty = "¿Cómo podrías simplificar aún más el primer paso mañana?",
            buildMotivationTemplate = "¿Cómo conectaste con tu propósito («%1\$s»)?",
            buildRewardTemplate = "¿Cómo te sentiste al darte tu recompensa («%1\$s»)?",
            notesHeading = "Mis notas",
        )
    }
}

private object DefaultHabitJournalTextProvider : JournalTextProvider {
    override fun activeLocale(): Locale = Locale.getDefault()
    override fun habitSummaryTitle(formattedDate: String): String = "Hábitos del $formattedDate"
    override fun habitSummaryHeading(completedCount: Int, scheduledCount: Int): String =
        "Resumen de hábitos ($completedCount/$scheduledCount)"
    override fun habitSummaryEmpty(): String = "Sin hábitos programados para hoy"
    override fun habitSummaryLimitExceeded(): String = "límite superado"
    override fun habitSummaryMaxPrefix(targetCount: Int): String = "máx. $targetCount"
    override fun habitSummaryReflectionHeading(): String = "Reflexión del día"
    override fun habitReflectionTitle(habitName: String): String = "Reflexión: $habitName"
    override fun habitReflectionStatusHeading(): String = "Estado actual"
    override fun habitReflectionFocus(directionLabel: String): String = "Enfoque: $directionLabel"
    override fun habitDirectionLabel(isQuit: Boolean): String = if (isQuit) "Dejar o reducir" else "Construir"
    override fun habitReflectionStreak(streakText: String, bestStreakDays: Int): String =
        "Racha actual: $streakText (mejor racha: $bestStreakDays)"
    override fun habitReflectionIdentity(statement: String): String = "Identidad: $statement"
    override fun formatDays(days: Int): String = if (days == 1) "1 día" else "$days días"
}

class BuildHabitSummaryForJournalUseCase @Inject constructor(
    private val textProvider: JournalTextProvider,
) {
    constructor() : this(DefaultHabitJournalTextProvider)

    operator fun invoke(
        overview: HabitsOverview,
        locale: Locale? = null,
    ): HabitJournalSummary {
        val effectiveLocale = locale ?: textProvider.activeLocale()
        val date = LocalDate.ofEpochDay(overview.selectedEpochDay)
        val formattedDate = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(effectiveLocale))
        val title = textProvider.habitSummaryTitle(formattedDate)
        val relevant = overview.items.filter { it.isScheduledForDate || it.completedValue > 0 }

        val body = buildString {
            appendLine("## ${textProvider.habitSummaryHeading(overview.completedTodayCount, overview.scheduledTodayCount)}")
            appendLine()
            if (relevant.isEmpty()) {
                appendLine("- [ ] ${textProvider.habitSummaryEmpty()}")
            } else {
                for (item in relevant) {
                    val mark = if (item.isCompleted) "x" else " "
                    val progressSuffix = if (item.habit.type == HabitType.QUANTITATIVE) {
                        val unitText = if (item.habit.unit.isNotBlank()) " ${item.habit.unit}" else ""
                        if (item.habit.direction == HabitDirection.QUIT) {
                            val exceeded = if (item.isLimitExceeded) " · ${textProvider.habitSummaryLimitExceeded()}" else ""
                            " (${item.completedValue}/${textProvider.habitSummaryMaxPrefix(item.habit.targetCount)}$unitText$exceeded)"
                        } else {
                            " (${item.completedValue}/${item.habit.targetCount}$unitText)"
                        }
                    } else {
                        ""
                    }
                    appendLine("- [$mark] ${item.habit.name}$progressSuffix")
                }
            }
            appendLine()
            appendLine("## ${textProvider.habitSummaryReflectionHeading()}")
            appendLine()
        }.trimEnd()

        return HabitJournalSummary(title = title, bodyMarkdown = body)
    }
}

class BuildHabitReflectionForJournalUseCase @Inject constructor(
    private val textProvider: JournalTextProvider,
) {
    constructor() : this(DefaultHabitJournalTextProvider)

    operator fun invoke(
        detail: HabitDetailData,
        copy: HabitReflectionCopy = HabitReflectionCopy.Default,
    ): HabitJournalSummary {
        val habit = detail.habit
        val plan = habit.actionPlan
        val isQuit = habit.direction == HabitDirection.QUIT
        val locale = textProvider.activeLocale()
        val streakText = textProvider.formatDays(detail.currentStreakDays)
        val directionLabel = textProvider.habitDirectionLabel(isQuit)
        val title = textProvider.habitReflectionTitle(habit.name)

        val body = buildString {
            appendLine("## ${textProvider.habitReflectionStatusHeading()}")
            appendLine("- ${textProvider.habitReflectionFocus(directionLabel)}")
            appendLine("- ${textProvider.habitReflectionStreak(streakText, detail.bestStreakDays)}")
            if (plan.identityStatement.isNotBlank()) {
                appendLine("- ${textProvider.habitReflectionIdentity(plan.identityStatement)}")
            }
            appendLine()
            appendLine("## ${copy.questionsHeading}")
            if (isQuit) {
                if (plan.cuePlan.isNotBlank()) {
                    appendLine("- ${String.format(locale, copy.quitCueTemplate, plan.cuePlan)}")
                } else {
                    appendLine("- ${copy.quitCueEmpty}")
                }
                if (plan.frictionPlan.isNotBlank()) {
                    appendLine("- ${String.format(locale, copy.quitFrictionTemplate, plan.frictionPlan)}")
                } else {
                    appendLine("- ${copy.quitFrictionEmpty}")
                }
                if (plan.motivationPlan.isNotBlank()) {
                    appendLine("- ${String.format(locale, copy.quitMotivationTemplate, plan.motivationPlan)}")
                }
                if (plan.rewardPlan.isNotBlank()) {
                    appendLine("- ${String.format(locale, copy.quitRewardTemplate, plan.rewardPlan)}")
                }
            } else {
                if (plan.cuePlan.isNotBlank()) {
                    appendLine("- ${String.format(locale, copy.buildCueTemplate, plan.cuePlan)}")
                } else {
                    appendLine("- ${copy.buildCueEmpty}")
                }
                if (plan.frictionPlan.isNotBlank()) {
                    appendLine("- ${String.format(locale, copy.buildFrictionTemplate, plan.frictionPlan)}")
                } else {
                    appendLine("- ${copy.buildFrictionEmpty}")
                }
                if (plan.motivationPlan.isNotBlank()) {
                    appendLine("- ${String.format(locale, copy.buildMotivationTemplate, plan.motivationPlan)}")
                }
                if (plan.rewardPlan.isNotBlank()) {
                    appendLine("- ${String.format(locale, copy.buildRewardTemplate, plan.rewardPlan)}")
                }
            }
            appendLine()
            appendLine("## ${copy.notesHeading}")
            appendLine()
        }.trimEnd()

        return HabitJournalSummary(title = title, bodyMarkdown = body)
    }
}

class ObserveHabitMoodCorrelationsUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val journalRepository: JournalRepository,
) {
    operator fun invoke(
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Flow<List<HabitMoodCorrelation>> = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeAllLogs(),
        journalRepository.observeActiveEntries(),
    ) { habits, logs, entries ->
        HabitStreakCalculator.computeMoodCorrelations(
            habits = habits,
            logs = logs,
            entries = entries,
            zoneId = zoneId,
        )
    }
}

object HabitStreakCalculator {

    fun buildOverview(
        habits: List<Habit>,
        logs: List<HabitLog>,
        selectedEpochDay: Long,
    ): HabitsOverview {
        val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
        val selectedDayOfWeek = selectedDate.dayOfWeek.value
        val logsByHabit = logs.groupBy { it.habitId }

        val activeHabits = habits.filter { !it.isArchived }
            .sortedWith(compareBy<Habit> { it.sortOrder }.thenBy { it.createdAtEpochMs })

        val items = activeHabits.map { habit ->
            val habitLogs = logsByHabit[habit.id].orEmpty()
            val selectedLog = habitLogs.firstOrNull { it.epochDay == selectedEpochDay }
            val completedDays = habitLogs.filter { it.isCompleted }.mapTo(hashSetOf()) { it.epochDay }
            val (currentStreak, bestStreak) = computeHabitStreaks(
                completedEpochDays = completedDays,
                scheduledDaysForDay = { habit.scheduledDaysForEpochDay(it) },
                anchorEpochDay = selectedEpochDay,
            )
            HabitDailyItem(
                habit = habit,
                completedValue = selectedLog?.completedValue ?: 0,
                isCompleted = selectedLog?.isCompleted ?: false,
                isScheduledForDate = selectedDayOfWeek in habit.scheduledDaysForEpochDay(selectedEpochDay),
                currentStreakDays = currentStreak,
                bestStreakDays = bestStreak,
                hasLoggedForDate = selectedLog != null,
                isLimitExceeded = habit.direction == HabitDirection.QUIT &&
                    habit.type == HabitType.QUANTITATIVE &&
                    selectedLog != null &&
                    selectedLog.completedValue > habit.targetCount.coerceAtLeast(1),
            )
        }

        val scheduledItems = items.filter { it.isScheduledForDate }
        val completedCount = scheduledItems.count { it.isCompleted }

        val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weeklyCompletionByDay = (0..6L).associate { offset ->
            val day = weekStart.plusDays(offset)
            val epochDay = day.toEpochDay()
            val dow = day.dayOfWeek.value
            val scheduledForDay = activeHabits.filter { dow in it.scheduledDaysForEpochDay(epochDay) }
            val ratio = if (scheduledForDay.isEmpty()) {
                0f
            } else {
                val doneCount = scheduledForDay.count { habit ->
                    logsByHabit[habit.id].orEmpty().any { it.epochDay == epochDay && it.isCompleted }
                }
                (doneCount.toFloat() / scheduledForDay.size.toFloat()).coerceIn(0f, 1f)
            }
            epochDay to ratio
        }

        return HabitsOverview(
            selectedEpochDay = selectedEpochDay,
            items = items,
            completedTodayCount = completedCount,
            scheduledTodayCount = scheduledItems.size,
            weeklyCompletionByDay = weeklyCompletionByDay,
        )
    }

    fun buildHabitDetail(
        habit: Habit,
        logs: List<HabitLog>,
        todayEpochDay: Long,
    ): HabitDetailData {
        val logsByDay = logs.associateBy { it.epochDay }
        val completedDays = logs.filter { it.isCompleted }.mapTo(hashSetOf()) { it.epochDay }
        val (currentStreak, bestStreak) = computeHabitStreaks(
            completedEpochDays = completedDays,
            scheduledDaysForDay = { habit.scheduledDaysForEpochDay(it) },
            anchorEpochDay = todayEpochDay,
        )
        val target = habit.targetCount.coerceAtLeast(1)
        val recentDays = (todayEpochDay - 27L..todayEpochDay).map { day ->
            val dow = LocalDate.ofEpochDay(day).dayOfWeek.value
            val log = logsByDay[day]
            val exceeded = habit.direction == HabitDirection.QUIT &&
                habit.type == HabitType.QUANTITATIVE &&
                log != null &&
                log.completedValue > target
            HabitDayStatus(
                epochDay = day,
                isScheduled = dow in habit.scheduledDaysForEpochDay(day),
                isLogged = log != null,
                isCompleted = log?.isCompleted ?: false,
                isLimitExceeded = exceeded,
                completedValue = log?.completedValue ?: 0,
            )
        }
        val scheduledInWindow = recentDays.filter { it.isScheduled }
        val completionRate = if (scheduledInWindow.isEmpty()) {
            0f
        } else {
            (scheduledInWindow.count { it.isCompleted }.toFloat() / scheduledInWindow.size.toFloat())
                .coerceIn(0f, 1f)
        }
        return HabitDetailData(
            habit = habit,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            totalCompletedDays = completedDays.size,
            completionRateLast28Days = completionRate,
            recentDays = recentDays,
        )
    }

    /**
     * Computes (currentStreak, bestStreak) honoring [scheduledDays] so rest days
     * do not break a streak.
     */
    fun computeHabitStreaks(
        completedEpochDays: Set<Long>,
        scheduledDays: Set<Int>,
        anchorEpochDay: Long,
    ): Pair<Int, Int> {
        if (scheduledDays.isEmpty()) return 0 to 0
        return computeHabitStreaks(
            completedEpochDays = completedEpochDays,
            scheduledDaysForDay = { scheduledDays },
            anchorEpochDay = anchorEpochDay,
        )
    }

    /**
     * Computes (currentStreak, bestStreak) using the effective schedule for each epoch day
     * so editing a habit's scheduled days does not retroactively break past streaks.
     */
    fun computeHabitStreaks(
        completedEpochDays: Set<Long>,
        scheduledDaysForDay: (Long) -> Set<Int>,
        anchorEpochDay: Long,
    ): Pair<Int, Int> {
        if (completedEpochDays.isEmpty()) return 0 to 0

        val minDay = completedEpochDays.minOrNull() ?: return 0 to 0
        val maxDay = maxOf(completedEpochDays.maxOrNull() ?: minDay, anchorEpochDay)

        var best = 0
        var run = 0
        for (day in minDay..maxDay) {
            val dow = LocalDate.ofEpochDay(day).dayOfWeek.value
            if (day in completedEpochDays) {
                run++
                if (run > best) best = run
            } else if (dow in scheduledDaysForDay(day)) {
                run = 0
            }
        }

        var current = 0
        var cursor = anchorEpochDay
        var skippedAnchorIfPending = false
        while (cursor >= minDay) {
            val dow = LocalDate.ofEpochDay(cursor).dayOfWeek.value
            if (cursor in completedEpochDays) {
                current++
                cursor--
            } else if (dow in scheduledDaysForDay(cursor)) {
                if (cursor == anchorEpochDay && !skippedAnchorIfPending) {
                    skippedAnchorIfPending = true
                    cursor--
                } else {
                    break
                }
            } else {
                cursor--
            }
        }

        return current to best
    }

    fun computeMoodCorrelations(
        habits: List<Habit>,
        logs: List<HabitLog>,
        entries: List<JournalEntry>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<HabitMoodCorrelation> {
        val moodByDay = entries
            .asSequence()
            .filter { !it.isDraft && it.deletedAtEpochMs == null && it.mood != null }
            .groupBy { entry ->
                Instant.ofEpochMilli(entry.createdAtEpochMs)
                    .atZone(zoneId)
                    .toLocalDate()
                    .toEpochDay()
            }
            .mapValues { (_, dayEntries) ->
                dayEntries.mapNotNull { it.mood?.level }.average().toFloat()
            }

        if (moodByDay.isEmpty()) return emptyList()

        val logsByHabit = logs.groupBy { it.habitId }
        return habits
            .filter { !it.isArchived }
            .mapNotNull { habit ->
                val completedDays = logsByHabit[habit.id]
                    .orEmpty()
                    .filter { it.isCompleted }
                    .mapTo(hashSetOf()) { it.epochDay }

                val doneMoods = moodByDay.entries
                    .filter { (day, _) -> day in completedDays }
                    .map { it.value }
                if (doneMoods.isEmpty()) return@mapNotNull null

                val missedMoods = moodByDay.entries
                    .filter { (day, _) -> day !in completedDays }
                    .map { it.value }

                HabitMoodCorrelation(
                    habitId = habit.id,
                    habitName = habit.name,
                    iconKey = habit.iconKey,
                    shapeToken = habit.shapeToken,
                    colorSeedArgb = habit.colorSeedArgb,
                    avgMoodWhenDone = doneMoods.average().toFloat(),
                    avgMoodWhenMissed = missedMoods.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
                    completedDaysCount = doneMoods.size,
                )
            }
            .sortedByDescending { it.avgMoodWhenDone - (it.avgMoodWhenMissed ?: 0f) }
    }
}
