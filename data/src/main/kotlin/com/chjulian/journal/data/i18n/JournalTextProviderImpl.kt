package com.chjulian.journal.data.i18n

import android.content.Context
import com.chjulian.journal.domain.i18n.JournalTextProvider
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JournalTextProviderImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : JournalTextProvider {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override fun activeLocale(): Locale = LocalizedContextHelper.activeLocale(context)

    override fun habitSummaryTitle(formattedDate: String): String =
        localized().getString(StringsR.string.habit_summary_title, formattedDate)

    override fun habitSummaryHeading(completedCount: Int, scheduledCount: Int): String =
        localized().getString(StringsR.string.habit_summary_heading, completedCount, scheduledCount)

    override fun habitSummaryEmpty(): String =
        localized().getString(StringsR.string.habit_summary_empty)

    override fun habitSummaryLimitExceeded(): String =
        localized().getString(StringsR.string.habit_summary_limit_exceeded)

    override fun habitSummaryMaxPrefix(targetCount: Int): String =
        localized().getString(StringsR.string.habit_summary_max_prefix, targetCount)

    override fun habitSummaryReflectionHeading(): String =
        localized().getString(StringsR.string.habit_summary_reflection_heading)

    override fun habitReflectionTitle(habitName: String): String =
        localized().getString(StringsR.string.habit_reflection_title, habitName)

    override fun habitReflectionStatusHeading(): String =
        localized().getString(StringsR.string.habit_reflection_status_heading)

    override fun habitReflectionFocus(directionLabel: String): String =
        localized().getString(StringsR.string.habit_reflection_focus, directionLabel)

    override fun habitDirectionLabel(isQuit: Boolean): String =
        localized().getString(
            if (isQuit) StringsR.string.habit_reflection_direction_quit
            else StringsR.string.habit_reflection_direction_build,
        )

    override fun habitReflectionStreak(streakText: String, bestStreakDays: Int): String =
        localized().getString(StringsR.string.habit_reflection_streak, streakText, bestStreakDays)

    override fun habitReflectionIdentity(statement: String): String =
        localized().getString(StringsR.string.habit_reflection_identity, statement)

    override fun formatDays(days: Int): String =
        localized().resources.getQuantityString(StringsR.plurals.common_days, days, days)
}
