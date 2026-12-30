package com.chjulian.journal.feature.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.chjulian.journal.domain.model.ProgressPeriod
import com.chjulian.journal.domain.model.ReflectionContext
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import com.chjulian.journal.domain.usecase.GetReflectionPromptsUseCase
import com.chjulian.journal.domain.usecase.ObserveProgressUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class JournalWidgetSyncNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val observeProgressUseCase: Provider<ObserveProgressUseCase>,
    private val getReflectionPromptsUseCase: GetReflectionPromptsUseCase,
    private val observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
) : WidgetSyncNotifier {

    override suspend fun notifyEntriesChanged() {
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val currentMonth = YearMonth.from(today)
        val hourOfDay = LocalTime.now(zoneId).hour

        val progress = observeProgressUseCase.get()(
            period = ProgressPeriod.MONTH,
            displayedMonth = currentMonth,
            today = today,
            zoneId = zoneId,
        ).first()
        val preferences = observeUserPreferencesUseCase().first()

        val streakDays = progress.currentStreakDays
        val entriesToday = progress.calendarDays
            .firstOrNull { it.epochDay == today.toEpochDay() }
            ?.entryCount ?: 0

        val reflectionContext = ReflectionContext(
            hourOfDay = hourOfDay,
            selectedGoals = preferences.selectedGoals,
            recentAverageMood = progress.averageMoodLevel,
            currentStreakDays = streakDays,
        )
        val promptText = getReflectionPromptsUseCase.suggestPrompts(reflectionContext)
            .firstOrNull()?.text
            ?: JournalGlanceWidget.DEFAULT_PROMPT

        val widget = JournalGlanceWidget()
        val glanceIds = GlanceAppWidgetManager(context)
            .getGlanceIds(JournalGlanceWidget::class.java)

        for (glanceId in glanceIds) {
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[JournalGlanceWidget.KEY_STREAK_DAYS] = streakDays
                prefs[JournalGlanceWidget.KEY_ENTRIES_TODAY] = entriesToday
                prefs[JournalGlanceWidget.KEY_PROMPT_TEXT] = promptText
            }
            widget.update(context, glanceId)
        }
    }
}
