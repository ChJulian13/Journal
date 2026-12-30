package com.chjulian.journal.domain.repository

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.HealthConnectAvailability
import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.domain.model.LocationSnapshot
import com.chjulian.journal.domain.model.ReflectionContext
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.WritingPrompt
import kotlinx.coroutines.flow.Flow

interface ReflectionAssistant {
    fun suggestPrompts(context: ReflectionContext): List<WritingPrompt>
    fun getTemplates(): List<WritingPrompt>
}

interface LocationRepository {
    suspend fun getCurrentLocation(): Try<LocationSnapshot>
}

interface HealthRepository {
    suspend fun checkAvailability(): HealthConnectAvailability
    suspend fun readDailyHealth(epochDayStartMs: Long, epochDayEndMs: Long): Try<HealthSnapshot?>
}

interface ReminderRepository {
    fun observeReminderConfig(): Flow<ReminderConfig>
    suspend fun saveReminderConfig(config: ReminderConfig): Try<Unit>
    suspend fun rescheduleAll(): Try<Unit>
}
