package com.chjulian.journal.data.reminder

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val preferencesDataStore: PreferencesDataStore,
    private val reminderScheduler: ReminderScheduler,
) : ReminderRepository {

    override fun observeReminderConfig(): Flow<ReminderConfig> =
        preferencesDataStore.reminderConfigFlow

    override suspend fun saveReminderConfig(config: ReminderConfig): Try<Unit> =
        tryCatching(
            errorMapper = { AppError.Storage("No se pudo guardar la configuración de recordatorios.") },
        ) {
            preferencesDataStore.saveReminderConfig(config)
            reminderScheduler.rescheduleAll(config)
        }

    override suspend fun rescheduleAll(): Try<Unit> =
        tryCatching(
            errorMapper = { AppError.Unknown("No se pudieron reprogramar los recordatorios.") },
        ) {
            val config = preferencesDataStore.reminderConfigFlow.first()
            reminderScheduler.rescheduleAll(config)
        }
}
