package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MilestoneType
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.ProfileMilestone
import com.chjulian.journal.domain.model.ProfileOverview
import com.chjulian.journal.domain.model.StorageBreakdown
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.model.WeeklyGoalRecord
import com.chjulian.journal.domain.repository.JournalRepository
import com.chjulian.journal.domain.repository.PreferencesRepository
import com.chjulian.journal.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

class ObserveUserProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    operator fun invoke(): Flow<UserProfile> = profileRepository.observeProfile()
}

class ObserveProfileOverviewUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val preferencesRepository: PreferencesRepository,
    private val journalRepository: JournalRepository,
) {
    operator fun invoke(
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        historyWeeks: Int = ProfileStatsCalculator.DEFAULT_HISTORY_WEEKS,
    ): Flow<ProfileOverview> = combine(
        profileRepository.observeProfile(),
        preferencesRepository.observePreferences(),
        journalRepository.observeActiveEntries(),
        journalRepository.observeTrashEntries(),
        profileRepository.observeWeeklyGoalHistory(limit = historyWeeks),
    ) { profile: UserProfile,
        prefs: UserPreferences,
        activeEntries: List<JournalEntry>,
        trashEntries: List<JournalEntry>,
        persistedHistory: List<WeeklyGoalRecord>,
        ->
        ProfileStatsCalculator.compute(
            profile = profile,
            selectedGoals = prefs.selectedGoals,
            activeEntries = activeEntries,
            trashCount = trashEntries.size,
            persistedHistory = persistedHistory,
            today = today,
            zoneId = zoneId,
            historyWeeks = historyWeeks,
        )
    }
}

class SyncWeeklyGoalHistoryUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(records: List<WeeklyGoalRecord>): Try<Unit> {
        if (records.isEmpty()) return Try.Success(Unit)
        return profileRepository.recordWeeklyGoalSnapshots(records)
    }
}

class UpdateProfileIdentityUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(
        displayName: String,
        motto: String,
        avatarMode: AvatarMode,
        avatarIconKey: ProfileAvatarIconKey = DEFAULT_ICON_KEY,
        avatarShape: ProfileAvatarShape,
    ): Try<Unit> {
        val cleanName = displayName.trim().take(MAX_DISPLAY_NAME_LENGTH)
        val cleanMotto = motto.trim().take(MAX_MOTTO_LENGTH)
        return profileRepository.updateIdentity(
            displayName = cleanName,
            motto = cleanMotto,
            avatarMode = avatarMode,
            avatarIconKey = avatarIconKey,
            avatarShape = avatarShape,
        )
    }

    companion object {
        const val MAX_DISPLAY_NAME_LENGTH = 40
        const val MAX_MOTTO_LENGTH = 100
        val DEFAULT_ICON_KEY: ProfileAvatarIconKey = ProfileAvatarIconKey.SPA
    }
}

class ImportProfileAvatarUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(sourceUriString: String): Try<String> =
        profileRepository.importAvatarPhoto(sourceUriString)
}

class ClearProfileAvatarUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(): Try<Unit> = profileRepository.clearAvatarPhoto()
}

class UpdateSelectedGoalsUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) {
    suspend operator fun invoke(goals: Set<UserGoal>): Try<Unit> =
        preferencesRepository.updateSelectedGoals(goals)
}

class UpdateWeeklyGoalUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(days: Int): Try<Unit> {
        if (days !in 1..7) {
            return Try.Failure(AppError.Validation("La meta semanal debe estar entre 1 y 7 días."))
        }
        return profileRepository.setWeeklyGoalDays(days)
    }
}

class GetStorageBreakdownUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(): Try<StorageBreakdown> =
        profileRepository.computeStorageBreakdown()
}

object ProfileStatsCalculator {
    const val DEFAULT_HISTORY_WEEKS = 8

    fun weekStartFor(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun compute(
        profile: UserProfile,
        selectedGoals: Set<UserGoal>,
        activeEntries: List<JournalEntry>,
        trashCount: Int,
        persistedHistory: List<WeeklyGoalRecord>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        historyWeeks: Int = DEFAULT_HISTORY_WEEKS,
        storage: StorageBreakdown = StorageBreakdown(),
    ): ProfileOverview {
        val nonDeleted = activeEntries.filter { it.deletedAtEpochMs == null }
        val drafts = nonDeleted.filter { it.isDraft }
        val published = nonDeleted.filter { !it.isDraft }

        val publishedDates = published.map { entry ->
            Instant.ofEpochMilli(entry.createdAtEpochMs)
                .atZone(zoneId)
                .toLocalDate()
        }
        val uniqueDays = publishedDates.toSortedSet()
        val (currentStreak, longestStreak) = ProgressCalculator.computeStreaks(uniqueDays, today)

        val currentWeekStart = weekStartFor(today)
        val currentWeekEnd = currentWeekStart.plusDays(6)
        val writtenWeekdays = uniqueDays
            .filter { !it.isBefore(currentWeekStart) && !it.isAfter(currentWeekEnd) }
            .map { it.dayOfWeek.value }
            .toSet()
        val daysWrittenThisWeek = writtenWeekdays.size

        val safeTargetDays = profile.weeklyGoalDays.coerceIn(1, 7)
        val weeklyHistory = buildWeeklyHistory(
            uniqueDays = uniqueDays,
            currentWeekStart = currentWeekStart,
            currentTargetDays = safeTargetDays,
            persistedHistory = persistedHistory,
            historyWeeks = historyWeeks.coerceAtLeast(1),
        )

        val totalWords = published.sumOf { it.wordCount }
        val mediaCount = published.sumOf { it.attachments.size }
        val drawingsCount = published.sumOf { it.drawings.size }
        val memberSince = published.minOfOrNull { it.createdAtEpochMs }
            ?: nonDeleted.minOfOrNull { it.createdAtEpochMs }

        val anyWeekMet = weeklyHistory.any { it.metGoal } ||
            persistedHistory.any { it.metGoal } ||
            daysWrittenThisWeek >= safeTargetDays

        val milestones = buildMilestones(
            totalEntries = published.size,
            longestStreak = longestStreak,
            drawingsCount = drawingsCount,
            mediaCount = mediaCount,
            totalWords = totalWords,
            daysWrittenThisWeek = daysWrittenThisWeek,
            weeklyGoalDays = safeTargetDays,
            anyWeekMet = anyWeekMet,
        )

        return ProfileOverview(
            profile = profile,
            selectedGoals = selectedGoals,
            totalEntries = published.size,
            favoritesCount = published.count { it.isFavorite },
            draftsCount = drafts.size,
            trashCount = trashCount.coerceAtLeast(0),
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            mediaMemoriesCount = mediaCount + drawingsCount,
            totalWords = totalWords,
            daysWrittenThisWeek = daysWrittenThisWeek,
            writtenWeekdays = writtenWeekdays,
            memberSinceEpochMs = memberSince,
            weeklyHistory = weeklyHistory,
            milestones = milestones,
            storage = storage,
        )
    }

    private fun buildWeeklyHistory(
        uniqueDays: Set<LocalDate>,
        currentWeekStart: LocalDate,
        currentTargetDays: Int,
        persistedHistory: List<WeeklyGoalRecord>,
        historyWeeks: Int,
    ): List<WeeklyGoalRecord> {
        val persistedByStart = persistedHistory.associateBy { it.weekStartEpochDay }
        val daysByWeekStart = uniqueDays.groupBy { weekStartFor(it).toEpochDay() }

        return (historyWeeks - 1 downTo 0).map { weeksAgo ->
            val start = currentWeekStart.minusWeeks(weeksAgo.toLong())
            val startEpochDay = start.toEpochDay()
            val computedDays = daysByWeekStart[startEpochDay]?.size ?: 0
            val saved = persistedByStart[startEpochDay]
            val target = if (weeksAgo == 0) {
                currentTargetDays
            } else {
                saved?.targetDays?.coerceIn(1, 7) ?: currentTargetDays
            }
            val completed = if (weeksAgo == 0) {
                computedDays
            } else {
                maxOf(computedDays, saved?.completedDays ?: 0)
            }
            WeeklyGoalRecord(
                weekStartEpochDay = startEpochDay,
                targetDays = target,
                completedDays = completed,
                metGoal = completed >= target,
            )
        }
    }

    private fun buildMilestones(
        totalEntries: Int,
        longestStreak: Int,
        drawingsCount: Int,
        mediaCount: Int,
        totalWords: Int,
        daysWrittenThisWeek: Int,
        weeklyGoalDays: Int,
        anyWeekMet: Boolean,
    ): List<ProfileMilestone> = listOf(
        ProfileMilestone(
            type = MilestoneType.FIRST_ENTRY,
            title = "Primera página",
            description = "Publica tu primera entrada en Journal",
            unlocked = totalEntries >= 1,
            progressCurrent = totalEntries.coerceAtMost(1),
            progressTarget = 1,
        ),
        ProfileMilestone(
            type = MilestoneType.WEEKLY_GOAL_MET,
            title = "Semana cumplida",
            description = "Alcanza tu meta semanal de escritura",
            unlocked = anyWeekMet,
            progressCurrent = if (anyWeekMet) weeklyGoalDays else daysWrittenThisWeek.coerceAtMost(weeklyGoalDays),
            progressTarget = weeklyGoalDays,
        ),
        ProfileMilestone(
            type = MilestoneType.STREAK_7,
            title = "Constancia 7",
            description = "Mantén una racha de 7 días seguidos",
            unlocked = longestStreak >= 7,
            progressCurrent = longestStreak.coerceAtMost(7),
            progressTarget = 7,
        ),
        ProfileMilestone(
            type = MilestoneType.ENTRIES_10,
            title = "10 recuerdos",
            description = "Escribe 10 entradas publicadas",
            unlocked = totalEntries >= 10,
            progressCurrent = totalEntries.coerceAtMost(10),
            progressTarget = 10,
        ),
        ProfileMilestone(
            type = MilestoneType.FIRST_DRAWING,
            title = "Trazo creativo",
            description = "Añade tu primer dibujo a mano alzada",
            unlocked = drawingsCount >= 1,
            progressCurrent = drawingsCount.coerceAtMost(1),
            progressTarget = 1,
        ),
        ProfileMilestone(
            type = MilestoneType.MEDIA_10,
            title = "Álbum vivo",
            description = "Guarda 10 fotos, videos o audios",
            unlocked = mediaCount >= 10,
            progressCurrent = mediaCount.coerceAtMost(10),
            progressTarget = 10,
        ),
        ProfileMilestone(
            type = MilestoneType.ENTRIES_50,
            title = "50 historias",
            description = "Alcanza 50 entradas en tu diario",
            unlocked = totalEntries >= 50,
            progressCurrent = totalEntries.coerceAtMost(50),
            progressTarget = 50,
        ),
        ProfileMilestone(
            type = MilestoneType.WORDS_5000,
            title = "Pluma constante",
            description = "Escribe 5,000 palabras en total",
            unlocked = totalWords >= 5_000,
            progressCurrent = totalWords.coerceAtMost(5_000),
            progressTarget = 5_000,
        ),
    )
}
