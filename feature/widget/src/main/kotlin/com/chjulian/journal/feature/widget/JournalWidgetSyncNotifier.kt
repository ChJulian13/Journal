package com.chjulian.journal.feature.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.ProgressPeriod
import com.chjulian.journal.domain.model.ReflectionContext
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import com.chjulian.journal.domain.usecase.GetReflectionPromptsUseCase
import com.chjulian.journal.domain.usecase.ObserveHabitsOverviewUseCase
import com.chjulian.journal.domain.usecase.ObserveProgressUseCase
import com.chjulian.journal.domain.usecase.ObserveUserPreferencesUseCase
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Instant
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
    private val observeHabitsOverviewUseCase: Provider<ObserveHabitsOverviewUseCase>,
    private val getReflectionPromptsUseCase: GetReflectionPromptsUseCase,
    private val observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
    private val clock: Clock,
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
        val localizedContext = WidgetLocaleHelper.wrap(context)
        val promptText = getReflectionPromptsUseCase.suggestPrompts(reflectionContext)
            .firstOrNull()?.text
            ?: localizedContext.getString(StringsR.string.widget_default_prompt)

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

        runCatching { notifyHabitsChanged() }
    }

    override suspend fun notifyHabitsChanged() {
        val zoneId = ZoneId.systemDefault()
        val todayEpochDay = Instant.ofEpochMilli(clock.nowEpochMillis())
            .atZone(zoneId)
            .toLocalDate()
            .toEpochDay()
        val snapshot = observeHabitsOverviewUseCase.get()(todayEpochDay).first().toWidgetSnapshot()
        val encoded = HabitsWidgetJson.encode(snapshot)

        val widget = HabitsTodayGlanceWidget()
        val glanceIds = GlanceAppWidgetManager(context)
            .getGlanceIds(HabitsTodayGlanceWidget::class.java)

        for (glanceId in glanceIds) {
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[HabitsTodayGlanceWidget.KEY_SNAPSHOT_JSON] = encoded
                prefs[HabitsTodayGlanceWidget.KEY_REVISION] =
                    (prefs[HabitsTodayGlanceWidget.KEY_REVISION] ?: 0) + 1
            }
            widget.update(context, glanceId)
        }
    }
}
