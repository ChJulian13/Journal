package com.chjulian.journal.domain.i18n

import java.util.Locale

/**
 * Pure JVM abstraction for localized text generated inside :domain use cases
 * (such as journal habit summaries) without depending on Android resource classes.
 */
interface JournalTextProvider {
    fun activeLocale(): Locale
    fun habitSummaryTitle(formattedDate: String): String
    fun habitSummaryHeading(completedCount: Int, scheduledCount: Int): String
    fun habitSummaryEmpty(): String
    fun habitSummaryLimitExceeded(): String
    fun habitSummaryMaxPrefix(targetCount: Int): String
    fun habitSummaryReflectionHeading(): String
    fun habitReflectionTitle(habitName: String): String
    fun habitReflectionStatusHeading(): String
    fun habitReflectionFocus(directionLabel: String): String
    fun habitDirectionLabel(isQuit: Boolean): String
    fun habitReflectionStreak(streakText: String, bestStreakDays: Int): String
    fun habitReflectionIdentity(statement: String): String
    fun formatDays(days: Int): String
}
