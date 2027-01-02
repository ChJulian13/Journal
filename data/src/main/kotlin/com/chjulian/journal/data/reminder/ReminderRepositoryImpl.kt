package com.chjulian.journal.data.reminder

import android.content.Context
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.repository.ReminderRepository
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: PreferencesDataStore,
    private val reminderScheduler: ReminderScheduler,
) : ReminderRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override fun observeReminderConfig(): Flow<ReminderConfig> =
        preferencesDataStore.reminderConfigFlow

    override suspend fun saveReminderConfig(config: ReminderConfig): Try<Unit> =
        tryCatching(
            errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_reminder_err_save)) },
        ) {
            preferencesDataStore.saveReminderConfig(config)
            reminderScheduler.rescheduleAll(config)
        }

    override suspend fun rescheduleAll(): Try<Unit> =
        tryCatching(
            errorMapper = { AppError.Unknown(localized().getString(StringsR.string.data_reminder_err_reschedule)) },
        ) {
            val config = preferencesDataStore.reminderConfigFlow.first()
            reminderScheduler.rescheduleAll(config)
        }
}
